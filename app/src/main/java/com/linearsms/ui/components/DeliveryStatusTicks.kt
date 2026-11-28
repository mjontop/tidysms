package com.linearsms.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.linearsms.data.model.MessageStatus
import com.linearsms.ui.theme.DangerRed
import com.linearsms.ui.theme.LinearAccent
import com.linearsms.ui.theme.TextSecondary
import com.linearsms.ui.theme.TextTertiary

@Composable
fun DeliveryStatusTicks(
    status: MessageStatus,
    modifier: Modifier = Modifier
) {
    val tertiaryColor = TextTertiary
    val secondaryColor = TextSecondary
    val dangerColor = DangerRed

    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        when (status) {
            MessageStatus.PENDING -> {
                // Subtle clock icon indicating pending radio transmission
                Canvas(modifier = Modifier.size(12.dp)) {
                    val radius = size.minDimension / 2.2f
                    val center = Offset(size.width / 2f, size.height / 2f)
                    // Outer ring
                    drawCircle(
                        color = tertiaryColor,
                        radius = radius,
                        center = center,
                        style = Stroke(width = 1.3.dp.toPx())
                    )
                    // Clock hands
                    drawLine(
                        color = tertiaryColor,
                        start = center,
                        end = Offset(center.x, center.y - radius * 0.55f),
                        strokeWidth = 1.3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = tertiaryColor,
                        start = center,
                        end = Offset(center.x + radius * 0.45f, center.y),
                        strokeWidth = 1.3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            MessageStatus.SENT -> {
                // Single tick (✓) indicating message sent to carrier / SMSC
                Canvas(modifier = Modifier.size(width = 14.dp, height = 11.dp)) {
                    val strokePx = 1.4.dp.toPx()
                    val path = Path().apply {
                        moveTo(2.dp.toPx(), 6.dp.toPx())
                        lineTo(5.5.dp.toPx(), 9.5.dp.toPx())
                        lineTo(11.5.dp.toPx(), 2.5.dp.toPx())
                    }
                    drawPath(
                        path = path,
                        color = secondaryColor,
                        style = Stroke(
                            width = strokePx,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }

            MessageStatus.DELIVERED -> {
                // Double ticks (✓✓) in Linear Indigo indicating confirmed delivery to recipient phone
                Canvas(modifier = Modifier.size(width = 17.dp, height = 11.dp)) {
                    val strokePx = 1.4.dp.toPx()
                    val tickColor = Color(0xFF818CF8) // Linear Indigo highlight

                    // First tick
                    val firstTick = Path().apply {
                        moveTo(1.5.dp.toPx(), 6.dp.toPx())
                        lineTo(5.dp.toPx(), 9.5.dp.toPx())
                        lineTo(11.dp.toPx(), 2.5.dp.toPx())
                    }
                    drawPath(
                        path = firstTick,
                        color = tickColor,
                        style = Stroke(
                            width = strokePx,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )

                    // Second overlapping tick shifted right
                    val secondTick = Path().apply {
                        moveTo(6.dp.toPx(), 6.dp.toPx())
                        lineTo(9.5.dp.toPx(), 9.5.dp.toPx())
                        lineTo(15.5.dp.toPx(), 2.5.dp.toPx())
                    }
                    drawPath(
                        path = secondTick,
                        color = tickColor,
                        style = Stroke(
                            width = strokePx,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }

            MessageStatus.FAILED -> {
                // Red warning exclamation
                Canvas(modifier = Modifier.size(12.dp)) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = size.minDimension / 2.2f
                    drawCircle(
                        color = dangerColor,
                        radius = radius,
                        center = center,
                        style = Stroke(width = 1.3.dp.toPx())
                    )
                    drawLine(
                        color = dangerColor,
                        start = Offset(center.x, center.y - radius * 0.45f),
                        end = Offset(center.x, center.y + radius * 0.1f),
                        strokeWidth = 1.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = dangerColor,
                        radius = 1.dp.toPx(),
                        center = Offset(center.x, center.y + radius * 0.45f)
                    )
                }
            }
        }
    }
}
