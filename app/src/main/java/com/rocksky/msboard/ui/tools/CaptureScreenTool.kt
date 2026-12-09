package com.rocksky.msboard.ui.tools

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rocksky.msboard.audio.SoundEffects
import com.rocksky.msboard.model.BoardPage
import com.rocksky.msboard.utils.BoardExporter

@Composable
fun CaptureScreenToolWindow(
    pages: List<BoardPage>,
    currentPageIdx: Int,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var captureFullBoard by remember { mutableStateOf(false) }
    var previewBmp by remember { mutableStateOf<Bitmap?>(null) }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    fun refreshCapture() {
        val page = pages.getOrNull(currentPageIdx) ?: return
        previewBmp = if (captureFullBoard && pages.size > 1) {
            BoardExporter.renderFullBoardBitmap(pages)
        } else {
            BoardExporter.renderPageBitmap(page, 1280, 720)
        }
    }

    LaunchedEffect(captureFullBoard, currentPageIdx, pages.size) {
        refreshCapture()
    }

    DraggableToolWindow(
        title = "Capture Screen",
        width = 360.dp,
        initialX = 240f,
        initialY = 38f,
        headerIcon = { CaptureScreenBlueIcon(20.dp) },
        onClose = onClose
    ) {
        // Mode Switch: Current Page vs Full Board
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(false to "Current Page", true to "Full Board (${pages.size})").forEach { (isFull, label) ->
                val sel = captureFullBoard == isFull
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) Color(0xFF2563EB) else Color.White)
                        .border(1.dp, if (sel) Color(0xFF1D4ED8) else Color(0xFFCBD5E1), RoundedCornerShape(10.dp))
                        .clickable {
                            SoundEffects.playClick()
                            captureFullBoard = isFull
                            statusMsg = null
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, color = if (sel) Color.White else Color(0xFF0F172A), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Canvas Preview
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF0F172A))
                .border(1.2.dp, Color(0xFF93C5FD), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            val bmp = previewBmp
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Captured Canvas Preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Text("Rendering canvas...", color = Color(0xFF94A3B8), fontSize = 12.sp)
            }
        }

        if (statusMsg != null) {
            Spacer(Modifier.height(6.dp))
            Text(statusMsg!!, color = Color(0xFF15803D), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(Color(0xFFE0EAFF))
                    .border(1.dp, Color(0xFF93C5FD), RoundedCornerShape(11.dp))
                    .clickable {
                        SoundEffects.playClick()
                        refreshCapture()
                        statusMsg = "Canvas refreshed."
                    },
                contentAlignment = Alignment.Center
            ) {
                Text("Retake", color = Color(0xFF1D4ED8), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Box(
                modifier = Modifier
                    .weight(1.2f)
                    .height(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF10B981), Color(0xFF059669))))
                    .clickable {
                        val bmp = previewBmp ?: return@clickable
                        SoundEffects.playScore()
                        val res = BoardExporter.saveBitmapPng(context, bmp)
                        statusMsg = res.getOrElse { "Save error: ${it.message}" }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text("Save PNG", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Box(
                modifier = Modifier
                    .weight(1.1f)
                    .height(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8))))
                    .clickable {
                        val bmp = previewBmp ?: return@clickable
                        SoundEffects.playClick()
                        BoardExporter.shareBitmapPng(context, bmp)
                    },
                contentAlignment = Alignment.Center
            ) {
                Text("Share", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
