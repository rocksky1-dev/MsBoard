package com.rocksky.msboard.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.rocksky.msboard.ppt.PptTemplateRegistry
import com.rocksky.msboard.ppt.PptTemplateSpec
import com.rocksky.msboard.ui.icons.CloseXIcon
import com.rocksky.msboard.ui.theme.MsColors

@Composable
fun PptTemplatesLibraryDialog(
    onUseTemplate: (PptTemplateSpec, Boolean) -> Unit,
    onExportTemplatePptx: (PptTemplateSpec) -> Unit,
    onDismiss: () -> Unit
) {
    var previewSpec by remember { mutableStateOf<PptTemplateSpec?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x990F172A))
                .clickable(onClick = onDismiss)
                .padding(horizontal = 24.dp, vertical = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .fillMaxHeight(0.90f)
                    .shadow(28.dp, RoundedCornerShape(24.dp), ambientColor = Color(0x442563EB))
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFFFAFCFF), Color(0xFFEFF6FF))))
                    .border(1.5.dp, Color(0xFF93C5FD), RoundedCornerShape(24.dp))
                    .clickable(enabled = false) {}
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "PPT Templates Library",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = "${PptTemplateRegistry.templates.size} Glossy 16:9 Educational Templates • Editable PPTX Ready",
                            fontSize = 11.5.sp,
                            color = MsColors.TextMuted
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE2E8F0))
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        CloseXIcon(Color(0xFF0F172A), 12.dp)
                    }
                }

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 235.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(PptTemplateRegistry.templates, key = { it.id }) { spec ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(8.dp, RoundedCornerShape(16.dp), ambientColor = Color(0x222563EB))
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White)
                                .border(1.dp, Color(0xFFBFDBFE), RoundedCornerShape(16.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, Color(0xFFDBEAFE), RoundedCornerShape(10.dp))
                                    .clickable { previewSpec = spec }
                            ) {
                                Image(
                                    painter = painterResource(spec.drawableResId),
                                    contentDescription = spec.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(6.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xDD1D4ED8))
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = String.format("%02d", spec.number),
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }

                            Text(
                                text = spec.name,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = spec.shortDescription,
                                fontSize = 10.5.sp,
                                color = MsColors.TextMuted,
                                maxLines = 2,
                                lineHeight = 14.sp,
                                overflow = TextOverflow.Ellipsis
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(32.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(Color(0xFFEFF6FF))
                                        .border(1.dp, Color(0xFF93C5FD), RoundedCornerShape(9.dp))
                                        .clickable { previewSpec = spec },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Preview", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1D4ED8))
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1.25f)
                                        .height(32.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(Brush.verticalGradient(listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8))))
                                        .clickable {
                                            onUseTemplate(spec, true)
                                            onDismiss()
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Use Template", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val curPreview = previewSpec
    if (curPreview != null) {
        Dialog(
            onDismissRequest = { previewSpec = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xBB0F172A))
                    .clickable { previewSpec = null }
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color.White)
                        .border(1.5.dp, Color(0xFF93C5FD), RoundedCornerShape(22.dp))
                        .clickable(enabled = false) {}
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "${String.format("%02d", curPreview.number)} • ${curPreview.name}",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF0F172A)
                            )
                            Text(
                                text = "${curPreview.placeholders.size} structured placeholders • ${curPreview.pptxAssetPath.substringAfterLast('/')}",
                                fontSize = 11.sp,
                                color = MsColors.TextMuted
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFF1F5F9))
                                .clickable { previewSpec = null },
                            contentAlignment = Alignment.Center
                        ) {
                            CloseXIcon(Color(0xFF0F172A), 11.dp)
                        }
                    }

                    Image(
                        painter = painterResource(curPreview.drawableResId),
                        contentDescription = curPreview.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, Color(0xFFBFDBFE), RoundedCornerShape(14.dp))
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(Color(0xFFEFF6FF))
                                .border(1.dp, Color(0xFF93C5FD), RoundedCornerShape(11.dp))
                                .clickable {
                                    onExportTemplatePptx(curPreview)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Export .pptx Template", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1D4ED8))
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(Brush.verticalGradient(listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8))))
                                .clickable {
                                    onUseTemplate(curPreview, true)
                                    previewSpec = null
                                    onDismiss()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Start Slide with Template", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}
