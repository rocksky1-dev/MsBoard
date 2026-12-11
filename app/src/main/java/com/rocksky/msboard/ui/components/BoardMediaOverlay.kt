package com.rocksky.msboard.ui.components

import android.graphics.Movie
import android.media.MediaPlayer
import android.net.Uri
import android.widget.VideoView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.rocksky.msboard.model.BoardMediaItem
import com.rocksky.msboard.model.BoardMediaType
import com.rocksky.msboard.ui.theme.MsColors
import java.io.File
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun BoardMediaOverlay(
    item: BoardMediaItem,
    onMove: (Offset) -> Unit,
    onResize: (Float) -> Unit,
    onToggleLock: () -> Unit,
    onDelete: () -> Unit
) {
    val isGif = item.type == BoardMediaType.GIF
    Column(
        modifier = Modifier
            .offset { IntOffset(item.position.x.roundToInt(), item.position.y.roundToInt()) }
            .width(item.widthDp.dp)
            .shadow(16.dp, RoundedCornerShape(18.dp), ambientColor = Color(0x380F172A))
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFAFFFFFF), Color(0xEEF0F6FF))))
            .border(1.4.dp, Color(0xFFBFDBFE), RoundedCornerShape(18.dp))
            .pointerInput(item.id, item.isLocked) {
                if (!item.isLocked) {
                    var prevSpan = 0f
                    var prevCenter = Offset.Zero
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.size >= 2) {
                                val p0 = pressed[0].position
                                val p1 = pressed[1].position
                                val span = hypot(p1.x - p0.x, p1.y - p0.y)
                                val center = Offset((p0.x + p1.x) / 2f, (p0.y + p1.y) / 2f)
                                if (prevSpan > 0f && span > 10f) {
                                    val deltaDp = (span - prevSpan) * 0.45f
                                    if (kotlin.math.abs(deltaDp) > 0.4f) onResize(deltaDp)
                                    val panDelta = center - prevCenter
                                    if (panDelta != Offset.Zero) onMove(panDelta)
                                }
                                prevSpan = span
                                prevCenter = center
                                pressed.forEach { it.consume() }
                            } else {
                                prevSpan = 0f
                            }
                        }
                    }
                }
            }
    ) {
        // Draggable Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(Color(0xFFEFF6FF), Color(0xFFE0ECFF))))
                .pointerInput(item.id, item.isLocked) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        if (!item.isLocked) onMove(dragAmount)
                    }
                }
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (isGif) Color(0xFF7C3AED) else Color(0xFF2563EB))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = if (isGif) "GIF" else "VIDEO",
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Text(
                text = item.title.ifBlank { if (isGif) "Animated GIF" else "Embedded Video" },
                color = MsColors.InkDark,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            // Lock / Unlock
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(if (item.isLocked) MsColors.SelectBlue else Color.White)
                    .border(1.dp, Color(0xFFCBD5E1), CircleShape)
                    .clickable { onToggleLock() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (item.isLocked) "L" else "U",
                    color = if (item.isLocked) Color.White else MsColors.InkDark,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            // Delete
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFEE2E2))
                    .clickable { onDelete() },
                contentAlignment = Alignment.Center
            ) {
                Text("✕", color = MsColors.DangerRed, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Media Content Area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(item.heightDp.dp)
                .background(if (isGif) Color(0xFFF8FAFC) else Color.Black),
            contentAlignment = Alignment.Center
        ) {
            if (isGif) {
                AnimatedGifPlayer(filePath = item.filePath, modifier = Modifier.fillMaxSize())
            } else {
                EmbeddedVideoPlayer(filePath = item.filePath, modifier = Modifier.fillMaxSize())
            }
        }
    }
}

@Composable
internal fun AnimatedGifPlayer(
    filePath: String,
    modifier: Modifier = Modifier
) {
    @Suppress("DEPRECATION")
    val movie = remember(filePath) {
        runCatching { Movie.decodeFile(filePath) }.getOrNull()
    }
    if (movie == null || movie.width() <= 0 || movie.height() <= 0) {
        Text("GIF ready (${File(filePath).name})", fontSize = 11.sp, color = MsColors.TextMuted)
        return
    }
    var elapsedMs by remember(filePath) { mutableLongStateOf(0L) }
    LaunchedEffect(filePath) {
        val start = System.currentTimeMillis()
        while (true) {
            withFrameMillis {
                elapsedMs = System.currentTimeMillis() - start
            }
        }
    }
    Canvas(modifier = modifier) {
        val duration = movie.duration().takeIf { it > 0 } ?: 1000
        val relTime = (elapsedMs % duration).toInt()
        movie.setTime(relTime)
        val mw = movie.width().toFloat().coerceAtLeast(1f)
        val mh = movie.height().toFloat().coerceAtLeast(1f)
        val scale = minOf(size.width / mw, size.height / mh)
        val dx = (size.width - mw * scale) / 2f
        val dy = (size.height - mh * scale) / 2f
        drawIntoCanvas { canvas ->
            canvas.nativeCanvas.save()
            canvas.nativeCanvas.translate(dx, dy)
            canvas.nativeCanvas.scale(scale, scale)
            movie.draw(canvas.nativeCanvas, 0f, 0f)
            canvas.nativeCanvas.restore()
        }
    }
}

@Composable
private fun EmbeddedVideoPlayer(
    filePath: String,
    modifier: Modifier = Modifier
) {
    var isPlaying by remember(filePath) { mutableStateOf(true) }
    var isMuted by remember(filePath) { mutableStateOf(false) }
    var videoViewRef by remember(filePath) { mutableStateOf<VideoView?>(null) }
    var mediaPlayerRef by remember(filePath) { mutableStateOf<MediaPlayer?>(null) }

    Box(modifier = modifier) {
        AndroidView(
            factory = { ctx ->
                VideoView(ctx).apply {
                    setVideoURI(Uri.fromFile(File(filePath)))
                    setOnPreparedListener { mp ->
                        mediaPlayerRef = mp
                        mp.isLooping = true
                        val vol = if (isMuted) 0f else 1f
                        mp.setVolume(vol, vol)
                        if (isPlaying) start()
                    }
                    setOnErrorListener { _, _, _ -> true }
                    videoViewRef = this
                }
            },
            update = { vv ->
                videoViewRef = vv
            },
            modifier = Modifier.fillMaxSize()
        )

        // Compact bottom glass playback controls (Play/Pause, Restart, Mute)
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(8.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xAA0F172A))
                .padding(horizontal = 10.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isPlaying) "Pause" else "Play",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF2563EB))
                    .clickable {
                        val vv = videoViewRef ?: return@clickable
                        if (vv.isPlaying) {
                            vv.pause()
                            isPlaying = false
                        } else {
                            vv.start()
                            isPlaying = true
                        }
                    }
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            )
            Text(
                text = "Restart",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0x33FFFFFF))
                    .clickable {
                        videoViewRef?.let { vv ->
                            vv.seekTo(0)
                            vv.start()
                            isPlaying = true
                        }
                    }
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            )
            Text(
                text = if (isMuted) "Unmute" else "Mute",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0x33FFFFFF))
                    .clickable {
                        isMuted = !isMuted
                        val vol = if (isMuted) 0f else 1f
                        runCatching { mediaPlayerRef?.setVolume(vol, vol) }
                    }
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}
