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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.rocksky.msboard.model.BoardSketchfabModel
import com.rocksky.msboard.ui.theme.MsColors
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
    var isLoading by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .offset { IntOffset(model.position.x.roundToInt(), model.position.y.roundToInt()) }
            .size(width = model.widthDp.dp, height = model.heightDp.dp)
            .shadow(16.dp, RoundedCornerShape(18.dp), ambientColor = Color(0x440F172A))
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xF20B1220))
            .border(
                width = 1.4.dp,
                brush = Brush.linearGradient(listOf(MsColors.LightBlue, MsColors.AiPurpleStart)),
                shape = RoundedCornerShape(18.dp)
            )
    ) {
        // Futuristic Draggable Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(Color(0xFF0F172A), Color(0xFF1E293B))))
                .pointerInput(model.id, model.isLocked) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        if (!model.isLocked) onMove(dragAmount)
                    }
                }
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "3D",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(MsColors.SelectBlue)
                        .padding(horizontal = 5.dp, vertical = 1.dp)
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
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { onResize(-45f) }.padding(horizontal = 4.dp)
                )
                Text(
                    text = "+",
                    color = MsColors.LightBlue,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { onResize(45f) }.padding(horizontal = 4.dp)
                )
                Text(
                    text = if (model.isLocked) "Unlock" else "Lock",
                    color = if (model.isLocked) MsColors.NeonGreen else Color(0xFFCBD5E1),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable(onClick = onToggleLock).padding(horizontal = 3.dp)
                )
                Text(
                    text = "✕",
                    color = MsColors.DangerRed,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable(onClick = onDelete).padding(horizontal = 4.dp)
                )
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
                        webView.loadUrl(model.embedUrl)
                    }
                }
            )

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xCC0F172A)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Loading Sketchfab 3D...",
                        color = MsColors.LightBlue,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
