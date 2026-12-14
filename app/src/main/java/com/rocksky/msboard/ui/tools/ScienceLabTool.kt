package com.rocksky.msboard.ui.tools

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.rocksky.msboard.R
import com.rocksky.msboard.audio.SoundEffects

@Composable
fun ScienceLabOverlay(
    onClose: () -> Unit
) {
    var selectedSubject by remember { mutableStateOf(ScienceSubject.PHYSICS) }
    var activeExperiment by remember { mutableStateOf<LabExperimentId?>(null) }
    var resetTrigger by remember { mutableIntStateOf(0) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(80f)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
    ) {
        Image(
            painter = painterResource(R.drawable.lab_bg_main),
            contentDescription = "Science Laboratory",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alignment = Alignment.BottomCenter
        )

        AnimatedContent(
            targetState = activeExperiment,
            transitionSpec = {
                (fadeIn(tween(240)) + scaleIn(initialScale = 0.96f, animationSpec = tween(240))) togetherWith
                    fadeOut(tween(180))
            },
            label = "ScienceLabTransition"
        ) { currentExp ->
            if (currentExp == null) {
                SubjectSelectionPopup(
                    selectedSubject = selectedSubject,
                    onSelectSubject = { subj ->
                        SoundEffects.playClick()
                        selectedSubject = subj
                    },
                    onSelectExperiment = { exp ->
                        SoundEffects.playClick()
                        resetTrigger = 0
                        activeExperiment = exp
                    },
                    onClose = {
                        SoundEffects.playClick()
                        onClose()
                    }
                )
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    when (currentExp.subject) {
                        ScienceSubject.PHYSICS -> PhysicsLabStage(currentExp, resetTrigger)
                        ScienceSubject.CHEMISTRY -> ChemistryLabStage(currentExp, resetTrigger)
                        ScienceSubject.BIOLOGY -> BiologyLabStage(currentExp, resetTrigger)
                    }

                    // Top-Center Compact Glass Title Pill
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 18.dp)
                            .shadow(16.dp, RoundedCornerShape(50), ambientColor = Color(0x440EA5E9))
                            .clip(RoundedCornerShape(50))
                            .background(Brush.verticalGradient(listOf(Color(0xF5FFFFFF), Color(0xE8EFF6FF))))
                            .border(1.5.dp, Color(0xCCBAE6FD), RoundedCornerShape(50))
                            .padding(horizontal = 22.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Experiment3DIcon(exp = currentExp, modifier = Modifier.size(26.dp))
                        Text(
                            text = currentExp.title,
                            color = Color(0xFF0F172A),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF0EA5E9))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(currentExp.classTag, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Top-Right Reset + Close Buttons
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 18.dp, end = 22.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .shadow(12.dp, RoundedCornerShape(14.dp), ambientColor = Color(0x440EA5E9))
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.verticalGradient(listOf(Color(0xF5FFFFFF), Color(0xE8E0F2FE))))
                                .border(1.5.dp, Color(0xCCBAE6FD), RoundedCornerShape(14.dp))
                                .clickable {
                                    SoundEffects.playClick()
                                    resetTrigger++
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            ResetArrowIcon(color = Color(0xFF0284C7), sizeDp = 19)
                        }
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .shadow(12.dp, RoundedCornerShape(14.dp), ambientColor = Color(0x440EA5E9))
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.verticalGradient(listOf(Color(0xF5FFFFFF), Color(0xE8E0F2FE))))
                                .border(1.5.dp, Color(0xCCBAE6FD), RoundedCornerShape(14.dp))
                                .clickable {
                                    SoundEffects.playClick()
                                    activeExperiment = null
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            CloseCrossIcon(color = Color(0xFF0F172A), sizeDp = 17)
                        }
                    }

                    // Bottom-Center Compact Glass Scientific Explanation Pill
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 14.dp, start = 24.dp, end = 24.dp)
                            .widthIn(max = 780.dp)
                            .shadow(10.dp, RoundedCornerShape(16.dp), ambientColor = Color(0x330EA5E9))
                            .clip(RoundedCornerShape(16.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xEBFFFFFF), Color(0xE0EFF6FF))))
                            .border(1.dp, Color(0xCCBAE6FD), RoundedCornerShape(16.dp))
                            .padding(horizontal = 18.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = currentExp.explanation,
                            color = Color(0xFF0F172A),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SubjectSelectionPopup(
    selectedSubject: ScienceSubject,
    onSelectSubject: (ScienceSubject) -> Unit,
    onSelectExperiment: (LabExperimentId) -> Unit,
    onClose: () -> Unit
) {
    val experiments = remember(selectedSubject) {
        LabExperimentId.entries.filter { it.subject == selectedSubject }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x22E0F2FE)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.64f)
                .fillMaxHeight(0.86f)
                .shadow(28.dp, RoundedCornerShape(28.dp), ambientColor = Color(0x550EA5E9))
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.verticalGradient(listOf(Color(0xF7FFFFFF), Color(0xF0EFF6FF), Color(0xEBE0F2FE))))
                .border(1.8.dp, Color.White, RoundedCornerShape(28.dp))
                .padding(horizontal = 24.dp, vertical = 18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ScienceLabBlueIcon(size = 32.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Select Subject",
                    color = Color(0xFF0F172A),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .shadow(8.dp, CircleShape, ambientColor = Color(0x330EA5E9))
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(1.2.dp, Color(0xFFCBD5E1), CircleShape)
                        .clickable { onClose() },
                    contentAlignment = Alignment.Center
                ) {
                    CloseCrossIcon(color = Color(0xFF0F172A), sizeDp = 15)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ScienceSubject.entries.forEach { subj ->
                    val active = subj == selectedSubject
                    val count = LabExperimentId.entries.count { it.subject == subj }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .shadow(
                                elevation = if (active) 12.dp else 4.dp,
                                shape = RoundedCornerShape(24.dp),
                                ambientColor = if (active) Color(0x660EA5E9) else Color(0x220F172A)
                            )
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                if (active) Brush.horizontalGradient(listOf(Color(0xFF0284C7), Color(0xFF0EA5E9), Color(0xFF38BDF8)))
                                else Brush.verticalGradient(listOf(Color.White, Color(0xFFF1F5F9)))
                            )
                            .border(1.2.dp, if (active) Color(0xFFBAE6FD) else Color(0xFFCBD5E1), RoundedCornerShape(24.dp))
                            .clickable { onSelectSubject(subj) },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        SubjectTabIcon(subject = subj, active = active, size = 20.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${subj.label} ($count)",
                            color = if (active) Color.White else Color(0xFF0F172A),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(experiments, key = { it.name }) { exp ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(134.dp)
                            .shadow(6.dp, RoundedCornerShape(18.dp), ambientColor = Color(0x260EA5E9))
                            .clip(RoundedCornerShape(18.dp))
                            .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFF8FAFC))))
                            .border(1.2.dp, Color(0xFFE2E8F0), RoundedCornerShape(18.dp))
                            .clickable { onSelectExperiment(exp) }
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        val badgeBg = when (exp.classTag) {
                            "9th" -> Color(0xFFE0F2FE)
                            "10th" -> Color(0xFFDCFCE7)
                            "11th" -> Color(0xFFFEF3C7)
                            else -> Color(0xFFF3E8FF)
                        }
                        val badgeBorder = when (exp.classTag) {
                            "9th" -> Color(0xFF38BDF8)
                            "10th" -> Color(0xFF4ADE80)
                            "11th" -> Color(0xFFFBBF24)
                            else -> Color(0xFFC084FC)
                        }
                        val badgeFg = when (exp.classTag) {
                            "9th" -> Color(0xFF0284C7)
                            "10th" -> Color(0xFF15803D)
                            "11th" -> Color(0xFFB45309)
                            else -> Color(0xFF7E22CE)
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .clip(RoundedCornerShape(7.dp))
                                .background(badgeBg)
                                .border(1.dp, badgeBorder, RoundedCornerShape(7.dp))
                                .padding(horizontal = 6.dp, vertical = 1.5.dp)
                        ) {
                            Text(
                                text = exp.classTag,
                                color = badgeFg,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Experiment3DIcon(exp = exp, modifier = Modifier.size(66.dp))
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = exp.title,
                                color = Color(0xFF0F172A),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 14.5.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CloseCrossIcon(color: Color, sizeDp: Int) {
    Canvas(modifier = Modifier.size(sizeDp.dp)) {
        val w = size.width; val h = size.height; val pad = w * 0.14f
        drawLine(color, Offset(pad, pad), Offset(w - pad, h - pad), strokeWidth = 3.2f, cap = StrokeCap.Round)
        drawLine(color, Offset(w - pad, pad), Offset(pad, h - pad), strokeWidth = 3.2f, cap = StrokeCap.Round)
    }
}

@Composable
private fun ResetArrowIcon(color: Color, sizeDp: Int) {
    Canvas(modifier = Modifier.size(sizeDp.dp)) {
        val w = size.width; val h = size.height
        drawArc(
            color = color,
            startAngle = -55f,
            sweepAngle = 285f,
            useCenter = false,
            topLeft = Offset(w * 0.14f, h * 0.14f),
            size = Size(w * 0.72f, h * 0.72f),
            style = Stroke(width = 3f, cap = StrokeCap.Round)
        )
        val arrow = Path().apply {
            moveTo(w * 0.78f, h * 0.12f)
            lineTo(w * 0.86f, h * 0.36f)
            lineTo(w * 0.62f, h * 0.34f)
            close()
        }
        drawPath(arrow, color = color)
    }
}
