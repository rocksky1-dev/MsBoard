package com.rocksky.msboard.ui.components

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.rocksky.msboard.model.BoardSketchfabModel
import com.rocksky.msboard.ui.icons.CloseXIcon
import com.rocksky.msboard.ui.theme.MsColors
import kotlin.math.abs
import kotlin.math.roundToInt

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun SketchfabModelOverlay(
    model: BoardSketchfabModel,
    onMove: (Offset) -> Unit,
    onResize: (Float) -> Unit,
    onToggleLock: () -> Unit,
    onDelete: () -> Unit
) {
    var isLoading by remember(model.id, model.embedUrl) { mutableStateOf(true) }
    val onMoveState by rememberUpdatedState(onMove)
    val onResizeState by rememberUpdatedState(onResize)
    val isLockedState by rememberUpdatedState(model.isLocked)

    Column(
        modifier = Modifier
            .offset { IntOffset(model.position.x.roundToInt(), model.position.y.roundToInt()) }
            .size(width = model.widthDp.dp, height = model.heightDp.dp)
            .shadow(22.dp, RoundedCornerShape(22.dp), ambientColor = Color(0x440F172A), spotColor = Color(0x382563EB))
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xF50B1220))
            .border(
                width = 1.5.dp,
                brush = Brush.verticalGradient(listOf(Color(0xEEFFFFFF), Color(0x8838BDF8), Color(0xAA7C3AED))),
                shape = RoundedCornerShape(22.dp)
            )
    ) {
        // Clean 3D Glass Draggable Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(Color(0xFF0F172A), Color(0xFF1E293B))))
                .pointerInput(model.id) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var lastPos = down.position
                        do {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.isEmpty()) break
                            if (!isLockedState) {
                                if (pressed.size >= 2) {
                                    val zoom = event.calculateZoom()
                                    val pan = event.calculatePan()
                                    if (abs(zoom - 1f) > 0.008f) onResizeState((zoom - 1f) * 260f)
                                    if (pan != Offset.Zero) onMoveState(pan)
                                } else {
                                    val ch = pressed.first()
                                    val delta = ch.position - lastPos
                                    lastPos = ch.position
                                    if (delta != Offset.Zero) onMoveState(delta)
                                }
                            }
                            pressed.forEach { it.consume() }
                        } while (true)
                    }
                }
                .padding(horizontal = 12.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "3D",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Brush.linearGradient(listOf(MsColors.SelectBlue, MsColors.AiPurpleStart)))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
                Text(
                    text = model.title,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "−",
                    color = MsColors.LightBlue,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0x22FFFFFF))
                        .clickable { onResize(-45f) }
                        .padding(horizontal = 7.dp, vertical = 1.dp)
                )
                Text(
                    text = "+",
                    color = MsColors.LightBlue,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0x22FFFFFF))
                        .clickable { onResize(45f) }
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                )
                Text(
                    text = if (model.isLocked) "Unlock" else "Lock",
                    color = if (model.isLocked) MsColors.NeonGreen else Color(0xFFCBD5E1),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0x18FFFFFF))
                        .clickable(onClick = onToggleLock)
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                )
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color(0x33EF4444))
                        .clickable(onClick = onDelete),
                    contentAlignment = Alignment.Center
                ) {
                    CloseXIcon(Color(0xFFFCA5A5), 11.dp)
                }
            }
        }

        // Real Interactive Sketchfab 3D WebGL Viewport
        Box(modifier = Modifier.fillMaxSize()) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        setBackgroundColor(AndroidColor.TRANSPARENT)
                        setLayerType(View.LAYER_TYPE_HARDWARE, null)
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.loadWithOverviewMode = true
                        settings.useWideViewPort = true
                        settings.mediaPlaybackRequiresUserGesture = false
                        settings.setSupportZoom(true)
                        settings.builtInZoomControls = false
                        settings.cacheMode = WebSettings.LOAD_DEFAULT
                        webChromeClient = WebChromeClient()
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                isLoading = false
                            }
                        }
                        loadUrl(model.embedUrl)
                    }
                },
                update = { webView ->
                    if (webView.url != model.embedUrl) {
                        isLoading = true
                        webView.loadUrl(model.embedUrl)
                    }
                }
            )

            if (isLoading) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xE60B1220)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
                ) {
                    CircularProgressIndicator(
                        color = MsColors.LightBlue,
                        strokeWidth = 2.8.dp,
                        modifier = Modifier.size(30.dp)
                    )
                    Text(
                        text = "Loading Sketchfab 3D...",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "1 finger: Rotate  •  2 fingers: Zoom & Pan 3D  •  Drag top bar to move",
                        color = Color(0xFF94A3B8),
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}
