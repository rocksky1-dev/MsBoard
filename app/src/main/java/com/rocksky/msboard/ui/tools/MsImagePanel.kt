package com.rocksky.msboard.ui.tools

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.rocksky.msboard.ai.VisualSearchEngine
import com.rocksky.msboard.audio.SoundEffects
import com.rocksky.msboard.ui.theme.MsColors
import kotlinx.coroutines.launch
import java.net.URLEncoder
import kotlin.math.abs

private class MsPanelImageBridge(
    private val onImagePicked: (String) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onImageTapped(src: String?) {
        val clean = src?.trim().orEmpty()
        if (clean.isNotEmpty()) {
            mainHandler.post { onImagePicked(clean) }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
fun MsImageSidePanel(
    query: String,
    onQueryChange: (String) -> Unit,
    isLoading: Boolean,
    dockH: Dp,
    onClose: () -> Unit,
    onImportBitmap: (Bitmap) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var panelPickedSrc by remember { mutableStateOf<String?>(null) }
    var panelImporting by remember { mutableStateOf(false) }
    var panelImportErr by remember { mutableStateOf(false) }
    var panelWebView by remember { mutableStateOf<WebView?>(null) }
    var panelLoadedKey by remember { mutableStateOf("") }
    var msImageMode by remember { mutableStateOf("udm=2") } // "", "udm=2", "udm=50", "tbm=shop", "tbm=lcl"

    fun buildGoogleSearchUrl(q: String, mode: String): String {
        val enc = URLEncoder.encode(q.trim(), "UTF-8")
        return if (mode.isNotEmpty()) "https://www.google.com/search?$mode&q=$enc" else "https://www.google.com/search?q=$enc"
    }

    val googleImgEnhanceJs = """
        (function(){
          try {
            if (!window.__msBoardStyled) {
              window.__msBoardStyled = true;
              var st = document.createElement('style');
              st.innerHTML = 'header, #searchform, form[role="search"], .sfbg { max-height: 0px !important; overflow: hidden !important; opacity: 0 !important; pointer-events: none !important; }';
              (document.head || document.documentElement).appendChild(st);
              setTimeout(function(){ try { if (window.scrollY < 40) window.scrollTo(0, 72); } catch(e){} }, 180);
            }
            if (window.__msBoardPanelImgHooked) return;
            window.__msBoardPanelImgHooked = true;
            var __msDownX = 0, __msDownY = 0, __msScrolled = false;
            document.addEventListener('touchstart', function(e) {
              if (e.touches && e.touches.length > 0) {
                __msDownX = e.touches[0].clientX;
                __msDownY = e.touches[0].clientY;
                __msScrolled = false;
              }
            }, true);
            document.addEventListener('touchmove', function(e) {
              if (e.touches && e.touches.length > 0) {
                if (Math.abs(e.touches[0].clientX - __msDownX) > 14 || Math.abs(e.touches[0].clientY - __msDownY) > 14) {
                  __msScrolled = true;
                }
              }
            }, true);
            document.addEventListener('click', function(e) {
              if (__msScrolled) return;
              try {
                var el = e.target;
                var img = null;
                if (el && el.tagName === 'IMG') {
                  img = el;
                } else if (el && el.closest) {
                  var container = el.closest('a, figure, g-img, div[data-ri], div[data-ved]');
                  if (container) {
                    var found = container.querySelector('img');
                    if (found) img = found;
                  }
                }
                if (img) {
                  var rect = img.getBoundingClientRect();
                  var alt = (img.getAttribute('alt') || '').toLowerCase();
                  if (alt === 'google' || img.id === 'hplogo') return;
                  if (rect.width >= 40 && rect.height >= 40) {
                    var src = img.currentSrc || img.src || img.getAttribute('data-src') || img.getAttribute('data-iurl');
                    var link = img.closest ? img.closest('a[href*="imgres"]') : null;
                    if (link && link.href && link.href.indexOf('imgurl=') !== -1) {
                      if (!src || src.indexOf('data:image') === 0) src = link.href;
                    }
                    if (src && window.MsBoardPanelBridge) {
                      window.MsBoardPanelBridge.onImageTapped(src);
                    }
                  }
                }
              } catch(err){}
            }, true);
          } catch(e){}
        })();
    """.trimIndent()

    Column(
        modifier = modifier
            .padding(end = 14.dp, top = 16.dp, bottom = dockH + 22.dp)
            .width(390.dp)
            .fillMaxHeight()
            .shadow(26.dp, RoundedCornerShape(26.dp), ambientColor = Color(0x660EA5E9), spotColor = Color(0x660284C7))
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFCFFFFFF), Color(0xF5EDF5FF), Color(0xF0E0EEFF))))
            .border(1.8.dp, Brush.verticalGradient(listOf(Color.White, Color(0xBB38BDF8))), RoundedCornerShape(26.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header: 3D Photo Icon + "Ms Image" + Circular Close Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Canvas(modifier = Modifier.size(30.dp)) {
                    val w = size.width
                    val h = size.height
                    drawRoundRect(
                        brush = Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFF1D4ED8))),
                        cornerRadius = CornerRadius(w * 0.25f, w * 0.25f)
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.45f),
                        topLeft = Offset(w * 0.08f, h * 0.08f),
                        size = Size(w * 0.84f, h * 0.36f),
                        cornerRadius = CornerRadius(w * 0.18f, w * 0.18f)
                    )
                    drawCircle(Color(0xFFFDE047), radius = w * 0.11f, center = Offset(w * 0.30f, h * 0.34f))
                    val mtn = Path().apply {
                        moveTo(w * 0.14f, h * 0.80f)
                        lineTo(w * 0.44f, h * 0.48f)
                        lineTo(w * 0.62f, h * 0.66f)
                        lineTo(w * 0.76f, h * 0.52f)
                        lineTo(w * 0.88f, h * 0.80f)
                        close()
                    }
                    drawPath(mtn, Color.White)
                }
                Text(
                    text = "Ms Image",
                    color = Color(0xFF0F172A),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp
                )
            }
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .shadow(6.dp, CircleShape, ambientColor = Color(0x330EA5E9))
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFE2E8F0))))
                    .border(1.dp, Color.White, CircleShape)
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center
            ) {
                Text("✕", color = Color(0xFF1E293B), fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }

        // 3D Glass Search Pill + Glowing Blue "Go" Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .shadow(6.dp, RoundedCornerShape(22.dp), ambientColor = Color(0x330EA5E9))
                .clip(RoundedCornerShape(22.dp))
                .background(Color.White)
                .border(1.2.dp, Color(0xFFCBD5E1), RoundedCornerShape(22.dp))
                .padding(start = 14.dp, end = 5.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isBlank()) {
                    Text(
                        text = "Search images...",
                        color = Color(0xFF94A3B8),
                        fontSize = 13.5.sp
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = Color(0xFF0F172A),
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            val q = query.trim()
                            if (q.isNotEmpty()) {
                                panelPickedSrc = null
                                panelImportErr = false
                                panelLoadedKey = "$q|$msImageMode"
                                panelWebView?.loadUrl(buildGoogleSearchUrl(q, msImageMode))
                            }
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Box(
                modifier = Modifier
                    .height(34.dp)
                    .shadow(8.dp, RoundedCornerShape(17.dp), ambientColor = Color(0x660284C7))
                    .clip(RoundedCornerShape(17.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF38BDF8), Color(0xFF2563EB))))
                    .clickable {
                        val q = query.trim()
                        if (q.isNotEmpty()) {
                            SoundEffects.playClick()
                            panelPickedSrc = null
                            panelImportErr = false
                            panelLoadedKey = "$q|$msImageMode"
                            panelWebView?.loadUrl(buildGoogleSearchUrl(q, msImageMode))
                        }
                    }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("🔍 Go", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Mode Filter Pills Row: All | Images | AI Mode | Shopping | Maps
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val tabs = listOf(
                "" to "☰",
                "udm=2" to "Images",
                "udm=50" to "AI Mode",
                "tbm=shop" to "Shopping",
                "tbm=lcl" to "Maps"
            )
            tabs.forEach { (modeKey, label) ->
                val active = msImageMode == modeKey
                Box(
                    modifier = Modifier
                        .shadow(if (active) 6.dp else 2.dp, RoundedCornerShape(14.dp), ambientColor = Color(0x440EA5E9))
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (active) Brush.horizontalGradient(listOf(Color(0xFFDCEEFF), Color(0xFFBAE6FD)))
                            else Brush.verticalGradient(listOf(Color.White, Color(0xFFF1F5F9)))
                        )
                        .border(
                            width = if (active) 1.4.dp else 1.dp,
                            color = if (active) Color(0xFF0EA5E9) else Color.White,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable {
                            SoundEffects.playClick()
                            msImageMode = modeKey
                            panelPickedSrc = null
                            val q = query.trim()
                            if (q.isNotEmpty()) {
                                panelLoadedKey = "$q|$modeKey"
                                panelWebView?.loadUrl(buildGoogleSearchUrl(q, modeKey))
                            }
                        }
                        .padding(horizontal = if (label == "☰") 9.dp else 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (active) Color(0xFF0369A1) else Color(0xFF1E293B),
                        fontSize = 11.sp,
                        fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }

        // Content Body: Analyzing Spinner or Live Pre-scrolled Google Images WebView
        if (isLoading) {
            Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(color = Color(0xFF0284C7), modifier = Modifier.size(34.dp))
                    Text("Recognizing selection with AI...", color = Color(0xFF475569), fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White)
                    .border(1.2.dp, Color(0xFFBAE6FD), RoundedCornerShape(18.dp))
            ) {
                if (query.isBlank()) {
                    Box(modifier = Modifier.fillMaxSize().padding(18.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = "Type a word above & tap Go, or add your AI key in Settings for auto-recognition.",
                            color = Color(0xFF64748B),
                            fontSize = 12.5.sp
                        )
                    }
                } else {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                setLayerType(View.LAYER_TYPE_HARDWARE, null)
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                CookieManager.getInstance().setAcceptCookie(true)
                                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.loadWithOverviewMode = true
                                settings.useWideViewPort = true
                                settings.userAgentString = "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                                addJavascriptInterface(
                                    MsPanelImageBridge { src ->
                                        panelPickedSrc = src
                                        panelImportErr = false
                                    },
                                    "MsBoardPanelBridge"
                                )
                                var downX = 0f
                                var downY = 0f
                                var isScrolling = false
                                setOnTouchListener { v, event ->
                                    when (event.actionMasked) {
                                        MotionEvent.ACTION_DOWN -> {
                                            downX = event.x
                                            downY = event.y
                                            isScrolling = false
                                        }
                                        MotionEvent.ACTION_MOVE -> {
                                            if (abs(event.x - downX) > 16f || abs(event.y - downY) > 16f) {
                                                isScrolling = true
                                            }
                                        }
                                        MotionEvent.ACTION_UP -> {
                                            if (!isScrolling) {
                                                val hit = (v as? WebView)?.hitTestResult
                                                val t = hit?.type
                                                val ex = hit?.extra
                                                if ((t == WebView.HitTestResult.IMAGE_TYPE ||
                                                        t == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE) &&
                                                    !ex.isNullOrBlank()
                                                ) {
                                                    panelPickedSrc = ex
                                                    panelImportErr = false
                                                }
                                            }
                                        }
                                    }
                                    false
                                }
                                webViewClient = object : WebViewClient() {
                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        view?.evaluateJavascript(googleImgEnhanceJs, null)
                                        view?.postDelayed({ view.evaluateJavascript(googleImgEnhanceJs, null) }, 700L)
                                    }
                                }
                                panelWebView = this
                                val qInit = query.trim()
                                if (qInit.isNotEmpty()) {
                                    panelLoadedKey = "$qInit|$msImageMode"
                                    loadUrl(buildGoogleSearchUrl(qInit, msImageMode))
                                }
                            }
                        },
                        update = { wv ->
                            val qNow = query.trim()
                            val targetKey = "$qNow|$msImageMode"
                            if (qNow.isNotEmpty() && panelLoadedKey.isEmpty()) {
                                panelLoadedKey = targetKey
                                wv.loadUrl(buildGoogleSearchUrl(qNow, msImageMode))
                            }
                        }
                    )
                }

                // Floating Side/Bottom "Import" Button (appears ONLY when an image is tapped, never on scroll)
                if (panelPickedSrc != null) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                            .shadow(18.dp, RoundedCornerShape(20.dp), ambientColor = Color(0x660284C7), spotColor = Color(0x660EA5E9))
                            .clip(RoundedCornerShape(20.dp))
                            .background(Brush.horizontalGradient(listOf(Color(0xFAFFFFFF), Color(0xF5E0F2FE))))
                            .border(1.5.dp, Color(0xFF38BDF8), RoundedCornerShape(20.dp))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (panelImportErr) {
                            Text("Retry", color = MsColors.DangerRed, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.horizontalGradient(listOf(Color(0xFF0EA5E9), Color(0xFF2563EB))))
                                .clickable(enabled = !panelImporting) {
                                    val target = panelPickedSrc ?: return@clickable
                                    SoundEffects.playClick()
                                    panelImporting = true
                                    panelImportErr = false
                                    scope.launch {
                                        val bmp = VisualSearchEngine.downloadOrDecodeBitmap(target)
                                        panelImporting = false
                                        if (bmp != null) {
                                            onImportBitmap(bmp)
                                            panelPickedSrc = null
                                        } else {
                                            panelImportErr = true
                                        }
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (panelImporting) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(14.dp)
                                )
                            } else {
                                Text("Import to Board", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFE2E8F0))
                                .clickable {
                                    panelPickedSrc = null
                                    panelImportErr = false
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("✕", color = Color(0xFF334155), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
