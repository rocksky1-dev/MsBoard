package com.rocksky.msboard.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rocksky.msboard.audio.SoundEffects
import com.rocksky.msboard.utils.MathEvaluator

@Composable
fun CalculatorToolWindow(
    onPinToBoard: (String) -> Unit,
    onClose: () -> Unit
) {
    var expr by remember { mutableStateOf("") }
    var resultText by remember { mutableStateOf("0") }
    var openParens by remember { mutableStateOf(0) }

    fun evaluateNow(raw: String): String {
        if (raw.isBlank()) return "0"
        val normalized = raw
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
        val v = MathEvaluator.evaluateRaw(normalized) ?: return "Error"
        return if (v == v.toLong().toDouble()) v.toLong().toString()
        else String.format("%.6f", v).trimEnd('0').trimEnd('.')
    }

    fun onKey(k: String) {
        SoundEffects.playClick()
        when (k) {
            "C" -> {
                expr = ""
                resultText = "0"
                openParens = 0
            }
            "⌫" -> {
                if (expr.isNotEmpty()) {
                    val last = expr.last()
                    if (last == '(') openParens = (openParens - 1).coerceAtLeast(0)
                    if (last == ')') openParens++
                    expr = expr.dropLast(1)
                    if (expr.isEmpty()) resultText = "0"
                }
            }
            "()" -> {
                val last = expr.lastOrNull()
                if (last == null || last in listOf('+', '−', '×', '÷', '(')) {
                    expr += "("
                    openParens++
                } else if (openParens > 0 && (last.isDigit() || last == ')' || last == '%')) {
                    expr += ")"
                    openParens--
                } else {
                    expr += "×("
                    openParens++
                }
            }
            "%" -> {
                val cur = evaluateNow(expr).toDoubleOrNull()
                if (cur != null) {
                    val pct = cur / 100.0
                    val formatted = if (pct == pct.toLong().toDouble()) pct.toLong().toString()
                    else String.format("%.6f", pct).trimEnd('0').trimEnd('.')
                    expr = formatted
                    resultText = formatted
                }
            }
            "=" -> {
                val res = evaluateNow(expr)
                resultText = res
                if (res != "Error") {
                    expr = res
                    openParens = 0
                }
            }
            else -> {
                if (resultText == "Error") expr = ""
                expr += k
                val preview = MathEvaluator.evaluateRaw(
                    expr.replace("×", "*").replace("÷", "/").replace("−", "-")
                )
                if (preview != null) {
                    resultText = if (preview == preview.toLong().toDouble()) preview.toLong().toString()
                    else String.format("%.4f", preview).trimEnd('0').trimEnd('.')
                }
            }
        }
    }

    DraggableToolWindow(
        title = "Calculator",
        width = 278.dp,
        initialX = 60f,
        initialY = 38f,
        headerIcon = { CalculatorBlueIcon(20.dp) },
        onClose = onClose,
        headerExtra = {
            Text(
                text = "Pin",
                color = Color(0xFF1D4ED8),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFDBEAFE))
                    .clickable {
                        SoundEffects.playClick()
                        val out = if (expr.isNotBlank() && expr != resultText) "$expr = $resultText" else resultText
                        onPinToBoard(out)
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    ) {
        // Large readable display
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF0F172A))
                .border(1.dp, Color(0xFF334155), RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = expr.ifBlank { " " },
                color = Color(0xFF94A3B8),
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = resultText,
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End
            )
        }

        Spacer(Modifier.height(10.dp))

        val rows = listOf(
            listOf("C", "()", "%", "÷"),
            listOf("7", "8", "9", "×"),
            listOf("4", "5", "6", "−"),
            listOf("1", "2", "3", "+"),
            listOf("0", ".", "⌫", "=")
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            rows.forEach { r ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    r.forEach { key ->
                        val isEquals = key == "="
                        val isOp = key in listOf("÷", "×", "−", "+")
                        val isFunc = key in listOf("C", "()", "%")
                        val bgBrush = when {
                            isEquals -> Brush.verticalGradient(listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8)))
                            isOp -> Brush.verticalGradient(listOf(Color(0xFFE0EAFF), Color(0xFFC7D7FE)))
                            isFunc -> Brush.verticalGradient(listOf(Color(0xFFF1F5F9), Color(0xFFE2E8F0)))
                            else -> Brush.verticalGradient(listOf(Color.White, Color(0xFFF8FAFC)))
                        }
                        val fgColor = when {
                            isEquals -> Color.White
                            isOp -> Color(0xFF1D4ED8)
                            key == "C" -> Color(0xFFDC2626)
                            else -> Color(0xFF0F172A)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(bgBrush)
                                .border(
                                    1.dp,
                                    if (isEquals) Color(0xFF60A5FA) else Color(0xFFDBEAFE),
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { onKey(key) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = key,
                                color = fgColor,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
