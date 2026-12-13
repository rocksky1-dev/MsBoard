package com.rocksky.msboard.ui.components

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
    var webViewRef by remember(model.id) { mutableStateOf<WebView?>(null) }
    val onMoveState by rememberUpdatedState(onMove)
    val onResizeState by rememberUpdatedState(onResize)
    val isLockedState by rememberUpdatedState(model.isLocked)

    // GPU-only local drag & resize state with coordinate-compensated deltas (zero vibration/jitter)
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
    val outerShape = RoundedCornerShape(26.dp)
    val viewportShape = RoundedCornerShape(19.dp)

    Column(
        modifier = Modifier
            .offset { IntOffset(model.position.x.roundToInt(), model.position.y.roundToInt()) }
            .graphicsLayer {
                translationX = localDrag.x
                translationY = localDrag.y
            }
            .size(width = liveW.dp, height = liveH.dp)
            .shadow(26.dp, outerShape, ambientColor = Color(0x550284C7), spotColor = Color(0x440F172A))
            .clip(outerShape)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xEB0E1E36), Color(0xF2071121), Color(0xF5040A14))
                )
            )
            .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(
                    listOf(Color(0xEEFFFFFF), Color(0x887DD3FC), Color(0x5538BDF8), Color(0x886366F1))
                ),
                shape = outerShape
            )
    ) {
        // iOS 27 3D Liquid Glass Draggable Header Bar (coordinate-compensated for zero jitter)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x38FFFFFF), Color(0x14FFFFFF), Color(0x08FFFFFF))
                    )
                )
                .pointerInput(model.id) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        // Compensate with current localDrag so graphicsLayer translation never oscillates
                        var lastPos = down.position + localDrag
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
                                        accumZoom += (zoom - 1f) * 240f
                                        localResizeDelta = accumZoom
                                    }
                                    if (pan != Offset.Zero) {
                                        accumDrag += pan
                                        localDrag += pan
                                    }
                                    lastPos = pressed.first().position + localDrag
                                } else {
                                    val ch = pressed.first()
                                    val curPos = ch.position + localDrag
                                    val delta = curPos - lastPos
                                    lastPos = curPos
                                    if (delta != Offset.Zero) {
                                        accumDrag += delta
                                        localDrag += delta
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
                .padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Centered iOS 27 Glass Grabber Pill
            Box(
                modifier = Modifier
                    .width(38.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color(0x66FFFFFF))
            )
            Spacer(modifier = Modifier.height(5.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                            .size(28.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFF2563EB))))
                            .border(1.dp, Color(0x99FFFFFF), RoundedCornerShape(9.dp)),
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
                            text = if (model.isLocked) "Position Locked • Rotate & Zoom 3D" else "3D Viewer • Drag top bar to move",
                            fontSize = 8.5.sp,
                            color = Color(0xFF93C5FD),
                            maxLines = 1
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color(0x24FFFFFF))
                            .border(1.dp, Color(0x44FFFFFF), CircleShape)
                            .clickable { onResize(-45f) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("−", color = Color(0xFFE0F2FE), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color(0x24FFFFFF))
                            .border(1.dp, Color(0x44FFFFFF), CircleShape)
                            .clickable { onResize(45f) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("+", color = Color(0xFFE0F2FE), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color(0x24FFFFFF))
                            .border(1.dp, Color(0x44FFFFFF), CircleShape)
                            .clickable {
                                isLoading = true
                                webViewRef?.reload()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("⟳", color = Color(0xFFE0F2FE), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        modifier = Modifier
                            .height(26.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(if (model.isLocked) Color(0x3822C55E) else Color(0x22FFFFFF))
                            .border(1.dp, if (model.isLocked) Color(0x884ADE80) else Color(0x44FFFFFF), RoundedCornerShape(13.dp))
                            .clickable(onClick = onToggleLock)
                            .padding(horizontal = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (model.isLocked) "Unlock" else "Lock",
                            color = if (model.isLocked) Color(0xFF86EFAC) else Color(0xFFF1F5F9),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color(0x40EF4444))
                            .border(1.dp, Color(0x88FCA5A5), CircleShape)
                            .clickable(onClick = onDelete),
                        contentAlignment = Alignment.Center
                    ) {
                        CloseXIcon(Color(0xFFFEE2E2), 11.dp)
                    }
                }
            }
        }

        // Inset Frosted 3D WebGL Viewport
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(start = 7.dp, end = 7.dp, bottom = 7.dp)
                .clip(viewportShape)
                .background(Color(0xFF060D1A))
                .border(1.dp, Color(0x447DD3FC), viewportShape)
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        setBackgroundColor(AndroidColor.TRANSPARENT)
                        setLayerType(ViewGroup.LAYER_TYPE_HARDWARE, null)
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
                        webViewRef = this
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
                        .background(Color(0xE6071121)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
                ) {
                    Cube3DIcon(MsColors.LightBlue, 34.dp)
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

            // Smooth Jitter-Free Bottom-Right Corner Resize Handle
            if (!model.isLocked) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(28.dp)
                        .clip(RoundedCornerShape(topStart = 12.dp, bottomEnd = 19.dp))
                        .background(Color(0xBB0B192E))
                        .border(0.8.dp, Color(0x557DD3FC), RoundedCornerShape(topStart = 12.dp, bottomEnd = 19.dp))
                        .pointerInput(model.id) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val d = density
                                var lastX = down.position.x + localResizeDelta * d
                                var lastY = down.position.y + localResizeDelta * 0.72f * d
                                var accum = 0f
                                do {
                                    val event = awaitPointerEvent()
                                    val ch = event.changes.firstOrNull { it.pressed } ?: break
                                    val curX = ch.position.x + localResizeDelta * d
                                    val curY = ch.position.y + localResizeDelta * 0.72f * d
                                    val dx = curX - lastX
                                    val dy = curY - lastY
                                    lastX = curX
                                    lastY = curY
                                    val deltaDp = ((dx + dy) * 0.55f) / d.coerceAtLeast(1f)
                                    if (abs(deltaDp) > 0.05f) {
                                        accum += deltaDp
                                        localResizeDelta = accum
                                    }
                                    ch.consume()
                                } while (true)
                                if (abs(accum) > 1f) {
                                    onResizeState(accum)
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(14.dp)) {
                        drawLine(Color(0xFF7DD3FC), Offset(4f, size.height - 2f), Offset(size.width - 2f, 4f), strokeWidth = 2.2f, cap = StrokeCap.Round)
                        drawLine(Color(0xFFE0F2FE), Offset(9f, size.height - 2f), Offset(size.width - 2f, 9f), strokeWidth = 2.2f, cap = StrokeCap.Round)
                    }
                }
            }
        }
    }
}
