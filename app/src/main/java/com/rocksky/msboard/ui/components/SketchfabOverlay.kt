package com.rocksky.msboard.ui.components

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.rocksky.msboard.model.BoardSketchfabModel
import com.rocksky.msboard.ui.icons.CloseXIcon
import com.rocksky.msboard.ui.icons.Cube3DIcon
import com.rocksky.msboard.ui.theme.MsColors
import kotlinx.coroutines.delay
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

    // Smooth GPU-only local drag & resize state (avoids laggy full-page recomposition on every drag frame)
    var localDrag by remember(model.id) { mutableStateOf(Offset.Zero) }
    var localResizeDelta by remember(model.id) { mutableFloatStateOf(0f) }

    LaunchedEffect(model.position) {
        localDrag = Offset.Zero
    }
    LaunchedEffect(model.widthDp) {
        localResizeDelta = 0f
    }
    LaunchedEffect(model.id, model.embedUrl, isLoading) {
        if (isLoading) {
            delay(4500L)
            isLoading = false
        }
    }

    val liveW = (model.widthDp + localResizeDelta).coerceIn(220f, 820f)
    val liveH = (model.heightDp + localResizeDelta * 0.72f).coerceIn(170f, 600f)

    Column(
        modifier = Modifier
            .offset { IntOffset(model.position.x.roundToInt(), model.position.y.roundToInt()) }
            .graphicsLayer {
                translationX = localDrag.x
                translationY = localDrag.y
            }
            .size(width = liveW.dp, height = liveH.dp)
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
                        var accumDrag = Offset.Zero
                        var accumZoom = 0f
                        do {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.isEmpty()) break
                            if (!isLockedState) {
                                if (pressed.size >= 2) {
                                    val zoom = event.calculateZoom()
                                    val pan = event.calculatePan()
                                    if (abs(zoom - 1f) > 0.008f) {
                                        accumZoom += (zoom - 1f) * 260f
                                        localResizeDelta = accumZoom
                                    }
                                    if (pan != Offset.Zero) {
                                        accumDrag += pan
                                        localDrag = accumDrag
                                    }
                                } else {
                                    val ch = pressed.first()
                                    val delta = ch.position - lastPos
                                    lastPos = ch.position
                                    if (delta != Offset.Zero) {
                                        accumDrag += delta
                                        localDrag = accumDrag
                                    }
                                }
                            }
                            pressed.forEach { it.consume() }
                        } while (true)
                        if (accumDrag != Offset.Zero) {
                            onMoveState(accumDrag)
                        }
                        if (abs(accumZoom) > 1f) {
                            onResizeState(accumZoom)
                        }
                    }
                }
                .padding(horizontal = 11.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Brush.linearGradient(listOf(MsColors.SelectBlue, MsColors.AiPurpleStart))),
                    contentAlignment = Alignment.Center
                ) {
                    Cube3DIcon(Color.White, 16.dp)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = model.title,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (model.isLocked) "Locked • Drag disabled" else "Drag bar to move • Corner to resize",
                        fontSize = 8.5.sp,
                        color = Color(0xFF94A3B8),
                        maxLines = 1
                    )
                }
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
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color(0x22FFFFFF))
                        .clickable { onResize(-45f) }
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                )
                Text(
                    text = "+",
                    color = MsColors.LightBlue,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color(0x22FFFFFF))
                        .clickable { onResize(45f) }
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                )
                Text(
                    text = if (model.isLocked) "Unlock" else "Lock",
                    color = if (model.isLocked) MsColors.NeonGreen else Color(0xFFCBD5E1),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color(0x18FFFFFF))
                        .clickable(onClick = onToggleLock)
                        .padding(horizontal = 7.dp, vertical = 4.dp)
                )
                Box(
                    modifier = Modifier
                        .size(24.dp)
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
                        .background(Color(0xE00B1220)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
                ) {
                    Cube3DIcon(MsColors.LightBlue, 32.dp)
                    CircularProgressIndicator(
                        color = MsColors.LightBlue,
                        strokeWidth = 2.8.dp,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = "Loading 3D Model...",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Smooth Bottom-Right Corner Resize Handle
            if (!model.isLocked) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(26.dp)
                        .clip(RoundedCornerShape(topStart = 10.dp))
                        .background(Color(0xAA0F172A))
                        .pointerInput(model.id) {
                            var accum = 0f
                            detectDragGestures(
                                onDragStart = { accum = 0f },
                                onDragEnd = {
                                    if (abs(accum) > 1f) onResizeState(accum)
                                    accum = 0f
                                },
                                onDragCancel = { localResizeDelta = 0f; accum = 0f },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    accum += (dragAmount.x + dragAmount.y) * 0.55f
                                    localResizeDelta = accum
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(14.dp)) {
                        drawLine(Color(0xFF38BDF8), Offset(4f, size.height - 2f), Offset(size.width - 2f, 4f), strokeWidth = 2.2f, cap = StrokeCap.Round)
                        drawLine(Color(0xFF93C5FD), Offset(9f, size.height - 2f), Offset(size.width - 2f, 9f), strokeWidth = 2.2f, cap = StrokeCap.Round)
                    }
                }
            }
        }
    }
}
