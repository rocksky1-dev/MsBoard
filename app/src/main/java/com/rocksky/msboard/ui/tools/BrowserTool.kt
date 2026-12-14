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
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.rocksky.msboard.ai.VisualSearchEngine
import com.rocksky.msboard.audio.SoundEffects
import com.rocksky.msboard.ui.theme.MsColors
import com.rocksky.msboard.ui.theme.liquidGlass3D
import kotlinx.coroutines.launch
import java.net.URLEncoder
import kotlin.math.roundToInt

private class BrowserImageBridge(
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

@Composable
fun BrowserGlobeBlueIcon(sizeDp: Dp = 28.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width
        val r = w * 0.36f
        val cx = w / 2f
        val cy = size.height / 2f
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFFE0F2FE), Color(0xFFBAE6FD))),
            radius = r,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = MsColors.SelectBlue,
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = w * 0.08f)
        )
        drawOval(
            color = MsColors.SelectBlue,
            topLeft = Offset(cx - r * 0.45f, cy - r),
            size = Size(r * 0.9f, r * 2f),
            style = Stroke(width = w * 0.065f)
        )
        drawLine(
            color = MsColors.SelectBlue,
            start = Offset(cx - r * 0.95f, cy),
            end = Offset(cx + r * 0.95f, cy),
            strokeWidth = w * 0.065f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun ImportPhoto3DIcon(sizeDp: Dp = 26.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            brush = Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFF0284C7))),
            cornerRadius = CornerRadius(w * 0.24f, w * 0.24f)
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.55f),
            topLeft = Offset(w * 0.06f, h * 0.06f),
            size = Size(w * 0.88f, h * 0.40f),
            cornerRadius = CornerRadius(w * 0.18f, w * 0.18f)
        )
        drawCircle(
            color = Color(0xFFFDE047),
            radius = w * 0.11f,
            center = Offset(w * 0.30f, h * 0.34f)
        )
        val mtn = Path().apply {
            moveTo(w * 0.14f, h * 0.80f)
            lineTo(w * 0.42f, h * 0.48f)
            lineTo(w * 0.60f, h * 0.66f)
            lineTo(w * 0.74f, h * 0.52f)
            lineTo(w * 0.88f, h * 0.80f)
            close()
        }
        drawPath(mtn, Color.White)
    }
}

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
fun BrowserPopupWindow(
    onClose: () -> Unit,
    onImportImage: (Bitmap) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val config = LocalConfiguration.current
    val screenWDp = config.screenWidthDp.toFloat().coerceAtLeast(600f)
    val screenHDp = config.screenHeightDp.toFloat().coerceAtLeast(340f)
    val maxSafeHDp = (screenHDp - 78f).coerceAtLeast(240f)
    val scope = rememberCoroutineScope()

    var viewMode by remember { mutableStateOf("Full") } // "Full", "Horiz", "Vert"
    var gameFitEnabled by remember { mutableStateOf(true) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var searchInput by remember { mutableStateOf("https://www.google.com") }
    var progress by remember { mutableIntStateOf(0) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    var selectedImageSrc by remember { mutableStateOf<String?>(null) }
    var importingImage by remember { mutableStateOf(false) }
    var importError by remember { mutableStateOf(false) }

    val activeWDp = when (viewMode) {
        "Vert" -> (maxSafeHDp * 0.58f).coerceIn(250f, 360f)
        "Horiz" -> (screenWDp * 0.78f).coerceIn(520f, (screenWDp - 24f).coerceAtLeast(520f))
        else -> (screenWDp * 0.96f).coerceIn(580f, (screenWDp - 12f).coerceAtLeast(580f))
    }
    val activeHDp = maxSafeHDp.coerceAtMost(if (viewMode == "Full") 720f else 660f)

    fun navigateToInput(raw: String) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return
        val targetUrl = when {
            trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
            !trimmed.contains(" ") && trimmed.contains(".") -> "https://$trimmed"
            else -> "https://www.google.com/search?q=" + URLEncoder.encode(trimmed, "UTF-8")
        }
        searchInput = targetUrl
        selectedImageSrc = null
        importError = false
        webViewRef?.loadUrl(targetUrl)
    }

    val pokiFitJs = """
        (function(){
          try {
            var h = location.hostname || '';
            if (!h.includes('poki')) return;
            document.documentElement.style.overflow = 'auto';
            document.body.style.overflow = 'auto';
            var ifr = document.querySelector('iframe#game-element, iframe[src*="poki-gdn"], iframe[src*="game"], iframe[allow*="fullscreen"]');
            if (ifr && ${if (gameFitEnabled) "true" else "false"}) {
              ifr.style.position = 'fixed';
              ifr.style.top = '0';
              ifr.style.left = '0';
              ifr.style.width = '100vw';
              ifr.style.height = '100vh';
              ifr.style.maxWidth = '100vw';
              ifr.style.maxHeight = '100vh';
              ifr.style.border = 'none';
              ifr.style.zIndex = '999999';
              document.documentElement.style.overflow = 'hidden';
              document.body.style.overflow = 'hidden';
            }
          } catch(e){}
        })();
    """.trimIndent()

    val imageTapHookJs = """
        (function(){
          try {
            if (window.__msBoardImgHooked) return;
            window.__msBoardImgHooked = true;
            document.addEventListener('click', function(e) {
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
                  if (rect.width >= 44 && rect.height >= 44) {
                    var src = img.currentSrc || img.src || img.getAttribute('data-src') || img.getAttribute('data-iurl');
                    var link = img.closest ? img.closest('a[href*="imgres"]') : null;
                    if (link && link.href && link.href.indexOf('imgurl=') !== -1) {
                      if (!src || src.indexOf('data:image') === 0) {
                        src = link.href;
                      }
                    }
                    if (src && window.MsBoardBridge) {
                      window.MsBoardBridge.onImageTapped(src);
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
            .imePadding()
            .offset { IntOffset(dragOffset.x.roundToInt(), dragOffset.y.roundToInt()) }
            .width(activeWDp.dp)
            .height(activeHDp.dp)
            .liquidGlass3D(cornerRadius = 20.dp, elevation = 24.dp)
    ) {
        // Draggable Top Browser Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(Color(0xFAFFFFFF), Color(0xF0EDF4FF))))
                .pointerInput(viewMode) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        dragOffset += dragAmount
                    }
                }
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BrowserGlobeBlueIcon(20.dp)
            if (viewMode != "Vert") {
                Text(
                    text = "Web",
                    color = MsColors.InkDark,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Back / Forward
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Box(
                    modifier = Modifier
                        .size(25.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color(0xFFEFF6FF))
                        .clickable {
                            SoundEffects.playClick()
                            if (webViewRef?.canGoBack() == true) webViewRef?.goBack()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("<", color = MsColors.InkDark, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Box(
                    modifier = Modifier
                        .size(25.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color(0xFFEFF6FF))
                        .clickable {
                            SoundEffects.playClick()
                            if (webViewRef?.canGoForward() == true) webViewRef?.goForward()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(">", color = MsColors.InkDark, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Address / Search Box
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(29.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color.White)
                    .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(9.dp))
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                BasicTextField(
                    value = searchInput,
                    onValueChange = { searchInput = it },
                    singleLine = true,
                    textStyle = TextStyle(color = MsColors.InkDark, fontSize = 11.sp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { navigateToInput(searchInput) }),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Go",
                    color = MsColors.SelectBlue,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(MsColors.SelectBlueBg)
                        .clickable {
                            SoundEffects.playClick()
                            navigateToInput(searchInput)
                        }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            // View Mode Selector: Full | Horiz | Vert
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFE2E8F0))
                    .padding(2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("Full", "Horiz", "Vert").forEach { mode ->
                    val active = viewMode == mode
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (active) MsColors.SelectBlue else Color.Transparent)
                            .clickable {
                                SoundEffects.playClick()
                                viewMode = mode
                                dragOffset = Offset.Zero
                            }
                            .padding(horizontal = 5.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = mode,
                            color = if (active) Color.White else MsColors.InkDark,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }

            // Game Fit Toggle
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(7.dp))
                    .background(if (gameFitEnabled) Color(0xFFDBEAFE) else Color(0xFFF1F5F9))
                    .border(0.8.dp, if (gameFitEnabled) MsColors.SelectBlue else Color(0xFFCBD5E1), RoundedCornerShape(7.dp))
                    .clickable {
                        SoundEffects.playClick()
                        gameFitEnabled = !gameFitEnabled
                        webViewRef?.reload()
                    }
                    .padding(horizontal = 5.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "Fit",
                    color = if (gameFitEnabled) MsColors.SelectBlue else MsColors.TextMuted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Close Button
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFEE2E2))
                    .border(1.dp, Color(0xFFFCA5A5), CircleShape)
                    .clickable {
                        SoundEffects.playClick()
                        onClose()
                    },
                contentAlignment = Alignment.Center
            ) {
                CloseCrossIcon(MsColors.DangerRed, 12.dp)
            }
        }

        if (progress in 1..99) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                color = MsColors.SelectBlue,
                trackColor = Color(0xFFE2E8F0),
                modifier = Modifier.fillMaxWidth().height(2.5.dp)
            )
        }

        Box(modifier = Modifier.fillMaxSize().background(Color.White)) {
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
                        settings.databaseEnabled = true
                        settings.loadWithOverviewMode = true
                        settings.useWideViewPort = true
                        settings.builtInZoomControls = true
                        settings.displayZoomControls = false
                        settings.mediaPlaybackRequiresUserGesture = false
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                        settings.cacheMode = WebSettings.LOAD_DEFAULT
                        addJavascriptInterface(
                            BrowserImageBridge { src ->
                                selectedImageSrc = src
                                importError = false
                            },
                            "MsBoardBridge"
                        )
                        setOnTouchListener { v, event ->
                            if (event.action == MotionEvent.ACTION_UP) {
                                val hit = (v as? WebView)?.hitTestResult
                                val type = hit?.type
                                val extra = hit?.extra
                                if ((type == WebView.HitTestResult.IMAGE_TYPE ||
                                        type == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE) &&
                                    !extra.isNullOrBlank()
                                ) {
                                    selectedImageSrc = extra
                                    importError = false
                                }
                            }
                            false
                        }
                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                progress = newProgress
                            }
                        }
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                if (!url.isNullOrBlank()) searchInput = url
                                progress = 100
                                view?.evaluateJavascript(pokiFitJs, null)
                                view?.evaluateJavascript(imageTapHookJs, null)
                                view?.postDelayed({
                                    view.evaluateJavascript(pokiFitJs, null)
                                    view.evaluateJavascript(imageTapHookJs, null)
                                }, 900L)
                            }
                        }
                        tag = viewMode
                        loadUrl("https://www.google.com")
                        webViewRef = this
                    }
                },
                update = { wv ->
                    val wantUa = if (viewMode == "Vert") {
                        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                    } else {
                        "Mozilla/5.0 (Linux; Android 13; Pixel Tablet) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
                    }
                    if (wv.tag != viewMode) {
                        wv.tag = viewMode
                        wv.settings.userAgentString = wantUa
                        wv.reload()
                    }
                }
            )

            // Floating Glassmorphic "Import to Board" Pill when an image is tapped
            BrowserFloatingImportPill(
                visible = selectedImageSrc != null,
                importError = importError,
                importingImage = importingImage,
                onImportClick = {
                    val target = selectedImageSrc ?: return@BrowserFloatingImportPill
                    SoundEffects.playClick()
                    importingImage = true
                    importError = false
                    scope.launch {
                        val bmp = VisualSearchEngine.downloadOrDecodeBitmap(target)
                        importingImage = false
                        if (bmp != null) {
                            onImportImage(bmp)
                            selectedImageSrc = null
                        } else {
                            importError = true
                        }
                    }
                },
                onDismiss = {
                    selectedImageSrc = null
                    importError = false
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp, start = 16.dp, end = 16.dp)
            )
        }
    }
}

@Composable
fun BrowserGlobeBlueIcon(sizeDp: Dp = 28.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width
        val r = w * 0.36f
        val cx = w / 2f
        val cy = size.height / 2f
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFFE0F2FE), Color(0xFFBAE6FD))),
            radius = r,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = MsColors.SelectBlue,
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = w * 0.08f)
        )
        drawOval(
            color = MsColors.SelectBlue,
            topLeft = Offset(cx - r * 0.45f, cy - r),
            size = Size(r * 0.9f, r * 2f),
            style = Stroke(width = w * 0.065f)
        )
        drawLine(
            color = MsColors.SelectBlue,
            start = Offset(cx - r * 0.95f, cy),
            end = Offset(cx + r * 0.95f, cy),
            strokeWidth = w * 0.065f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun ImportPhoto3DIcon(sizeDp: Dp = 26.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            brush = Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFF0284C7))),
            cornerRadius = CornerRadius(w * 0.24f, w * 0.24f)
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.55f),
            topLeft = Offset(w * 0.06f, h * 0.06f),
            size = Size(w * 0.88f, h * 0.40f),
            cornerRadius = CornerRadius(w * 0.18f, w * 0.18f)
        )
        drawCircle(
            color = Color(0xFFFDE047),
            radius = w * 0.11f,
            center = Offset(w * 0.30f, h * 0.34f)
        )
        val mtn = Path().apply {
            moveTo(w * 0.14f, h * 0.80f)
            lineTo(w * 0.42f, h * 0.48f)
            lineTo(w * 0.60f, h * 0.66f)
            lineTo(w * 0.74f, h * 0.52f)
            lineTo(w * 0.88f, h * 0.80f)
            close()
        }
        drawPath(mtn, Color.White)
    }
}

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
fun BrowserPopupWindow(
    onClose: () -> Unit,
    onImportImage: (Bitmap) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val config = LocalConfiguration.current
    val screenWDp = config.screenWidthDp.toFloat().coerceAtLeast(600f)
    val screenHDp = config.screenHeightDp.toFloat().coerceAtLeast(340f)
    val maxSafeHDp = (screenHDp - 78f).coerceAtLeast(240f)
    val scope = rememberCoroutineScope()

    var viewMode by remember { mutableStateOf("Full") } // "Full", "Horiz", "Vert"
    var gameFitEnabled by remember { mutableStateOf(true) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var searchInput by remember { mutableStateOf("https://www.google.com") }
    var progress by remember { mutableIntStateOf(0) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    var selectedImageSrc by remember { mutableStateOf<String?>(null) }
    var importingImage by remember { mutableStateOf(false) }
    var importError by remember { mutableStateOf(false) }

    val activeWDp = when (viewMode) {
        "Vert" -> (maxSafeHDp * 0.58f).coerceIn(250f, 360f)
        "Horiz" -> (screenWDp * 0.78f).coerceIn(520f, (screenWDp - 24f).coerceAtLeast(520f))
        else -> (screenWDp * 0.96f).coerceIn(580f, (screenWDp - 12f).coerceAtLeast(580f))
    }
    val activeHDp = maxSafeHDp.coerceAtMost(if (viewMode == "Full") 720f else 660f)

    fun navigateToInput(raw: String) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return
        val targetUrl = when {
            trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
            !trimmed.contains(" ") && trimmed.contains(".") -> "https://$trimmed"
            else -> "https://www.google.com/search?q=" + URLEncoder.encode(trimmed, "UTF-8")
        }
        searchInput = targetUrl
        selectedImageSrc = null
        importError = false
        webViewRef?.loadUrl(targetUrl)
    }

    val pokiFitJs = """
        (function(){
          try {
            var h = location.hostname || '';
            if (!h.includes('poki')) return;
            document.documentElement.style.overflow = 'auto';
            document.body.style.overflow = 'auto';
            var ifr = document.querySelector('iframe#game-element, iframe[src*="poki-gdn"], iframe[src*="game"], iframe[allow*="fullscreen"]');
            if (ifr && ${if (gameFitEnabled) "true" else "false"}) {
              ifr.style.position = 'fixed';
              ifr.style.top = '0';
              ifr.style.left = '0';
              ifr.style.width = '100vw';
              ifr.style.height = '100vh';
              ifr.style.maxWidth = '100vw';
              ifr.style.maxHeight = '100vh';
              ifr.style.border = 'none';
              ifr.style.zIndex = '999999';
              document.documentElement.style.overflow = 'hidden';
              document.body.style.overflow = 'hidden';
            }
          } catch(e){}
        })();
    """.trimIndent()

    val imageTapHookJs = """
        (function(){
          try {
            if (window.__msBoardImgHooked) return;
            window.__msBoardImgHooked = true;
            document.addEventListener('click', function(e) {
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
                  if (rect.width >= 44 && rect.height >= 44) {
                    var src = img.currentSrc || img.src || img.getAttribute('data-src') || img.getAttribute('data-iurl');
                    var link = img.closest ? img.closest('a[href*="imgres"]') : null;
                    if (link && link.href && link.href.indexOf('imgurl=') !== -1) {
                      if (!src || src.indexOf('data:image') === 0) {
                        src = link.href;
                      }
                    }
                    if (src && window.MsBoardBridge) {
                      window.MsBoardBridge.onImageTapped(src);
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
            .imePadding()
            .offset { IntOffset(dragOffset.x.roundToInt(), dragOffset.y.roundToInt()) }
            .width(activeWDp.dp)
            .height(activeHDp.dp)
            .liquidGlass3D(cornerRadius = 20.dp, elevation = 24.dp)
    ) {
        // Draggable Top Browser Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(Color(0xFAFFFFFF), Color(0xF0EDF4FF))))
                .pointerInput(viewMode) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        dragOffset += dragAmount
                    }
                }
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BrowserGlobeBlueIcon(20.dp)
            if (viewMode != "Vert") {
                Text(
                    text = "Web",
                    color = MsColors.InkDark,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Back / Forward
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Box(
                    modifier = Modifier
                        .size(25.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color(0xFFEFF6FF))
                        .clickable {
                            SoundEffects.playClick()
                            if (webViewRef?.canGoBack() == true) webViewRef?.goBack()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("<", color = MsColors.InkDark, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Box(
                    modifier = Modifier
                        .size(25.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color(0xFFEFF6FF))
                        .clickable {
                            SoundEffects.playClick()
                            if (webViewRef?.canGoForward() == true) webViewRef?.goForward()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(">", color = MsColors.InkDark, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Address / Search Box
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(29.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color.White)
                    .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(9.dp))
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                BasicTextField(
                    value = searchInput,
                    onValueChange = { searchInput = it },
                    singleLine = true,
                    textStyle = TextStyle(color = MsColors.InkDark, fontSize = 11.sp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { navigateToInput(searchInput) }),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Go",
                    color = MsColors.SelectBlue,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(MsColors.SelectBlueBg)
                        .clickable {
                            SoundEffects.playClick()
                            navigateToInput(searchInput)
                        }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            // View Mode Selector: Full | Horiz | Vert
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFE2E8F0))
                    .padding(2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("Full", "Horiz", "Vert").forEach { mode ->
                    val active = viewMode == mode
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (active) MsColors.SelectBlue else Color.Transparent)
                            .clickable {
                                SoundEffects.playClick()
                                viewMode = mode
                                dragOffset = Offset.Zero
                            }
                            .padding(horizontal = 5.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = mode,
                            color = if (active) Color.White else MsColors.InkDark,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }

            // Game Fit Toggle
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(7.dp))
                    .background(if (gameFitEnabled) Color(0xFFDBEAFE) else Color(0xFFF1F5F9))
                    .border(0.8.dp, if (gameFitEnabled) MsColors.SelectBlue else Color(0xFFCBD5E1), RoundedCornerShape(7.dp))
                    .clickable {
                        SoundEffects.playClick()
                        gameFitEnabled = !gameFitEnabled
                        webViewRef?.reload()
                    }
                    .padding(horizontal = 5.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "Fit",
                    color = if (gameFitEnabled) MsColors.SelectBlue else MsColors.TextMuted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Close Button
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFEE2E2))
                    .border(1.dp, Color(0xFFFCA5A5), CircleShape)
                    .clickable {
                        SoundEffects.playClick()
                        onClose()
                    },
                contentAlignment = Alignment.Center
            ) {
                CloseCrossIcon(MsColors.DangerRed, 12.dp)
            }
        }

        if (progress in 1..99) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                color = MsColors.SelectBlue,
                trackColor = Color(0xFFE2E8F0),
                modifier = Modifier.fillMaxWidth().height(2.5.dp)
            )
        }

        Box(modifier = Modifier.fillMaxSize().background(Color.White)) {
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
                        settings.databaseEnabled = true
                        settings.loadWithOverviewMode = true
                        settings.useWideViewPort = true
                        settings.builtInZoomControls = true
                        settings.displayZoomControls = false
                        settings.mediaPlaybackRequiresUserGesture = false
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                        settings.cacheMode = WebSettings.LOAD_DEFAULT
                        addJavascriptInterface(
                            BrowserImageBridge { src ->
                                selectedImageSrc = src
                                importError = false
                            },
                            "MsBoardBridge"
                        )
                        setOnTouchListener { v, event ->
                            if (event.action == MotionEvent.ACTION_UP) {
                                val hit = (v as? WebView)?.hitTestResult
                                val type = hit?.type
                                val extra = hit?.extra
                                if ((type == WebView.HitTestResult.IMAGE_TYPE ||
                                        type == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE) &&
                                    !extra.isNullOrBlank()
                                ) {
                                    selectedImageSrc = extra
                                    importError = false
                                }
                            }
                            false
                        }
                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                progress = newProgress
                            }
                        }
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                if (!url.isNullOrBlank()) searchInput = url
                                progress = 100
                                view?.evaluateJavascript(pokiFitJs, null)
                                view?.evaluateJavascript(imageTapHookJs, null)
                                view?.postDelayed({
                                    view.evaluateJavascript(pokiFitJs, null)
                                    view.evaluateJavascript(imageTapHookJs, null)
                                }, 900L)
                            }
                        }
                        tag = viewMode
                        loadUrl("https://www.google.com")
                        webViewRef = this
                    }
                },
                update = { wv ->
                    val wantUa = if (viewMode == "Vert") {
                        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                    } else {
                        "Mozilla/5.0 (Linux; Android 13; Pixel Tablet) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
                    }
                    if (wv.tag != viewMode) {
                        wv.tag = viewMode
                        wv.settings.userAgentString = wantUa
                        wv.reload()
                    }
                }
            )

            // Floating Glassmorphic "Import to Board" Pill when an image is tapped
            AnimatedVisibility(
                visible = selectedImageSrc != null,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp, start = 16.dp, end = 16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .shadow(20.dp, RoundedCornerShape(24.dp), ambientColor = Color(0x660284C7), spotColor = Color(0x660EA5E9))
                        .clip(RoundedCornerShape(24.dp))
                        .background(Brush.horizontalGradient(listOf(Color(0xFAFFFFFF), Color(0xF5E0F2FE))))
                        .border(1.5.dp, Brush.horizontalGradient(listOf(Color.White, Color(0xAA38BDF8))), RoundedCornerShape(24.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ImportPhoto3DIcon(28.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = if (importError) "Could not load image" else "Image Selected",
                            color = if (importError) MsColors.DangerRed else Color(0xFF0F172A),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tap Import to place on board",
                            color = Color(0xFF475569),
                            fontSize = 10.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(Brush.horizontalGradient(listOf(Color(0xFF0EA5E9), Color(0xFF2563EB))))
                            .clickable(enabled = !importingImage) {
                                val target = selectedImageSrc ?: return@clickable
                                SoundEffects.playClick()
                                importingImage = true
                                importError = false
                                scope.launch {
                                    val bmp = VisualSearchEngine.downloadOrDecodeBitmap(target)
                                    importingImage = false
                                    if (bmp != null) {
                                        onImportImage(bmp)
                                        selectedImageSrc = null
                                    } else {
                                        importError = true
                                    }
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (importingImage) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Text(
                                text = "Import to Board",
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE2E8F0))
                            .clickable {
                                selectedImageSrc = null
                                importError = false
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("✕", color = Color(0xFF334155), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun BrowserFloatingImportPill(
    visible: Boolean,
    importError: Boolean,
    importingImage: Boolean,
    onImportClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .shadow(20.dp, RoundedCornerShape(24.dp), ambientColor = Color(0x660284C7), spotColor = Color(0x660EA5E9))
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFAFFFFFF), Color(0xF5E0F2FE))))
                .border(1.5.dp, Brush.horizontalGradient(listOf(Color.White, Color(0xAA38BDF8))), RoundedCornerShape(24.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ImportPhoto3DIcon(28.dp)
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = if (importError) "Could not load image" else "Image Selected",
                    color = if (importError) MsColors.DangerRed else Color(0xFF0F172A),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Tap Import to place on board",
                    color = Color(0xFF475569),
                    fontSize = 10.sp
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF0EA5E9), Color(0xFF2563EB))))
                    .clickable(enabled = !importingImage, onClick = onImportClick)
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                if (importingImage) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    Text(
                        text = "Import to Board",
                        color = Color.White,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFE2E8F0))
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) {
                Text("✕", color = Color(0xFF334155), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
