package com.rocksky.msboard.ui.tools

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebSettings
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.rocksky.msboard.audio.SoundEffects
import com.rocksky.msboard.ui.theme.MsColors
import com.rocksky.msboard.ui.theme.liquidGlass3D
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import java.net.URLEncoder
import kotlin.math.roundToInt

@Composable
fun BrowserGlobeBlueIcon(sizeDp: Dp = 28.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width
        val h = size.height
        val r = w * 0.36f
        val cx = w / 2f
        val cy = h / 2f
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
            size = androidx.compose.ui.geometry.Size(r * 0.9f, r * 2f),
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

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserPopupWindow(
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var searchInput by remember { mutableStateOf("https://www.google.com") }
    var progress by remember { mutableIntStateOf(0) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    fun navigateToInput(raw: String) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return
        val targetUrl = when {
            trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
            !trimmed.contains(" ") && trimmed.contains(".") -> "https://$trimmed"
            else -> "https://www.google.com/search?q=" + URLEncoder.encode(trimmed, "UTF-8")
        }
        searchInput = targetUrl
        webViewRef?.loadUrl(targetUrl)
    }

    Column(
        modifier = modifier
            .imePadding()
            .offset { IntOffset(dragOffset.x.roundToInt(), dragOffset.y.roundToInt()) }
            .width(680.dp)
            .height(455.dp)
            .liquidGlass3D(cornerRadius = 22.dp, elevation = 24.dp)
    ) {
        // Draggable Top Browser Bar with Back / Forward / Google Search / Close X on side
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(Color(0xFAFFFFFF), Color(0xF0EDF4FF))))
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        dragOffset += dragAmount
                    }
                }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BrowserGlobeBlueIcon(22.dp)
            Text(
                text = "Google",
                color = MsColors.InkDark,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )

            // Back / Forward / Home
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFEFF6FF))
                        .clickable {
                            SoundEffects.playClick()
                            if (webViewRef?.canGoBack() == true) webViewRef?.goBack()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("<", color = MsColors.InkDark, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFEFF6FF))
                        .clickable {
                            SoundEffects.playClick()
                            if (webViewRef?.canGoForward() == true) webViewRef?.goForward()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(">", color = MsColors.InkDark, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Address / Google Search Box
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White)
                    .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BasicTextField(
                    value = searchInput,
                    onValueChange = { searchInput = it },
                    singleLine = true,
                    textStyle = TextStyle(color = MsColors.InkDark, fontSize = 12.sp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { navigateToInput(searchInput) }),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Go",
                    color = MsColors.SelectBlue,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(MsColors.SelectBlueBg)
                        .clickable {
                            SoundEffects.playClick()
                            navigateToInput(searchInput)
                        }
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }

            // Side Cross Icon to close Browser popup
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFEE2E2))
                    .border(1.dp, Color(0xFFFCA5A5), CircleShape)
                    .clickable {
                        SoundEffects.playClick()
                        onClose()
                    },
                contentAlignment = Alignment.Center
            ) {
                CloseCrossIcon(MsColors.DangerRed, 13.dp)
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
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.loadWithOverviewMode = true
                        settings.useWideViewPort = true
                        settings.builtInZoomControls = true
                        settings.displayZoomControls = false
                        settings.cacheMode = WebSettings.LOAD_DEFAULT
                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                progress = newProgress
                            }
                        }
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                if (!url.isNullOrBlank()) searchInput = url
                                progress = 100
                            }
                        }
                        loadUrl("https://www.google.com")
                        webViewRef = this
                    }
                }
            )
        }
    }
}
