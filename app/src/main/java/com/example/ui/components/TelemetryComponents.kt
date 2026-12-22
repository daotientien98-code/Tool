package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.RoadPredictor
import com.example.model.DerivedColor
import com.example.model.RoadSide
import com.example.ui.theme.LocalTsgColors
import com.example.ui.theme.MonoFontFamily

@Composable
fun TelemetryCard(
    modifier: Modifier = Modifier,
    borderColor: Color = LocalTsgColors.current.border,
    backgroundColor: Color = LocalTsgColors.current.cardBg,
    borderWidth: Dp = 1.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = backgroundColor,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(borderWidth, borderColor),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content
        )
    }
}

@Composable
fun PulsingDot(
    color: Color,
    isPulsing: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )
    Box(
        modifier = modifier
            .size(8.dp)
            .alpha(if (isPulsing) pulseAlpha else 0.7f)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
fun SignalPill(
    text: String,
    textColor: Color,
    bgColor: Color,
    borderColor: Color = textColor.copy(alpha = 0.35f),
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SideConfidenceBar(
    bankerRatio: Float,
    bankerColor: Color,
    playerColor: Color,
    modifier: Modifier = Modifier,
    height: Dp = 6.dp
) {
    val ratio = bankerRatio.coerceIn(0f, 1f)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(playerColor.copy(alpha = 0.25f))
    ) {
        if (ratio > 0f) {
            Box(
                modifier = Modifier
                    .weight(ratio)
                    .height(height)
                    .background(bankerColor)
            )
        }
        if (ratio < 1f) {
            Box(
                modifier = Modifier
                    .weight(1f - ratio)
                    .height(height)
                    .background(playerColor)
            )
        }
    }
}

@Composable
fun RoadDistributionBar(
    bCount: Int,
    pCount: Int,
    tCount: Int,
    modifier: Modifier = Modifier
) {
    val colors = LocalTsgColors.current
    val total = (bCount + pCount + tCount).coerceAtLeast(1)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(7.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(colors.elevatedBg),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (bCount > 0) {
            Box(
                modifier = Modifier
                    .weight(bCount.toFloat() / total)
                    .height(7.dp)
                    .background(colors.bankerSolid)
            )
        }
        if (pCount > 0) {
            Box(
                modifier = Modifier
                    .weight(pCount.toFloat() / total)
                    .height(7.dp)
                    .background(colors.playerSolid)
            )
        }
        if (tCount > 0) {
            Box(
                modifier = Modifier
                    .weight(tCount.toFloat() / total)
                    .height(7.dp)
                    .background(colors.tieSolid)
            )
        }
    }
}

@Composable
fun BeadDotRow(
    road: List<RoadSide>,
    modifier: Modifier = Modifier,
    maxVisible: Int = 36
) {
    val colors = LocalTsgColors.current
    val recent = remember(road, maxVisible) { road.takeLast(maxVisible) }

    @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
    androidx.compose.foundation.layout.FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        recent.forEach { side ->
            val bg = when (side) {
                RoadSide.BANKER -> colors.bankerSolid
                RoadSide.PLAYER -> colors.playerSolid
                RoadSide.TIE -> colors.tieSolid
            }
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(bg),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = side.code.toString(),
                    color = Color.White,
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
fun BigRoadGrid(
    road: List<RoadSide>,
    modifier: Modifier = Modifier,
    rows: Int = 6,
    cellSize: Dp = 20.dp
) {
    val colors = LocalTsgColors.current
    val (points, colsCount) = remember(road, rows) {
        RoadPredictor.buildBigRoadGrid(road, maxRows = rows)
    }
    val displayCols = maxOf(colsCount + 1, 14)
    val scrollState = rememberScrollState()

    val gridColor = colors.gridLine
    val bankerColor = colors.bankerText
    val playerColor = colors.playerText
    val tieColor = colors.tieText

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.background)
            .border(1.dp, colors.border, RoundedCornerShape(8.dp))
            .horizontalScroll(scrollState)
            .padding(6.dp)
    ) {
        Canvas(
            modifier = Modifier
                .width(cellSize * displayCols)
                .height(cellSize * rows)
        ) {
            val cw = size.width / displayCols
            val ch = size.height / rows

            // Draw crisp grid lines
            for (c in 0..displayCols) {
                val x = c * cw
                drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
            }
            for (r in 0..rows) {
                val y = r * ch
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            }

            // Draw hollow rings + tie slashes
            val radius = (minOf(cw, ch) * 0.36f)
            val strokeW = maxOf(2.5f, minOf(cw, ch) * 0.12f)
            for (pt in points) {
                val cx = pt.col * cw + cw / 2f
                val cy = pt.row * ch + ch / 2f
                val ringColor = if (pt.side == RoadSide.BANKER) bankerColor else playerColor
                drawCircle(
                    color = ringColor,
                    radius = radius,
                    center = Offset(cx, cy),
                    style = Stroke(width = strokeW)
                )
                if (pt.tieCount > 0) {
                    val d = radius * 0.9f
                    drawLine(
                        color = tieColor,
                        start = Offset(cx - d, cy + d),
                        end = Offset(cx + d, cy - d),
                        strokeWidth = strokeW * 0.85f,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

enum class DerivedRenderStyle {
    RING,
    SOLID,
    SLASH
}

@Composable
fun DerivedRoadGrid(
    sequence: List<DerivedColor>,
    style: DerivedRenderStyle,
    modifier: Modifier = Modifier,
    rows: Int = 6,
    cellSize: Dp = 15.dp
) {
    val colors = LocalTsgColors.current
    val (points, colsCount) = remember(sequence, rows) {
        RoadPredictor.buildDerivedGrid(sequence, maxRows = rows)
    }
    val displayCols = maxOf(colsCount + 1, 18)
    val scrollState = rememberScrollState()

    val gridColor = colors.gridLine
    val redColor = colors.bankerText
    val blueColor = colors.playerText

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.background)
            .border(1.dp, colors.border, RoundedCornerShape(8.dp))
            .horizontalScroll(scrollState)
            .padding(4.dp)
    ) {
        Canvas(
            modifier = Modifier
                .width(cellSize * displayCols)
                .height(cellSize * rows)
        ) {
            val cw = size.width / displayCols
            val ch = size.height / rows

            for (c in 0..displayCols) {
                drawLine(gridColor, Offset(c * cw, 0f), Offset(c * cw, size.height), strokeWidth = 1f)
            }
            for (r in 0..rows) {
                drawLine(gridColor, Offset(0f, r * ch), Offset(size.width, r * ch), strokeWidth = 1f)
            }

            val radius = minOf(cw, ch) * 0.34f
            val strokeW = maxOf(2f, minOf(cw, ch) * 0.14f)
            for (pt in points) {
                val cx = pt.col * cw + cw / 2f
                val cy = pt.row * ch + ch / 2f
                val color = if (pt.color == DerivedColor.RED) redColor else blueColor
                when (style) {
                    DerivedRenderStyle.RING -> {
                        drawCircle(
                            color = color,
                            radius = radius,
                            center = Offset(cx, cy),
                            style = Stroke(width = strokeW)
                        )
                    }
                    DerivedRenderStyle.SOLID -> {
                        drawCircle(
                            color = color,
                            radius = radius,
                            center = Offset(cx, cy)
                        )
                    }
                    DerivedRenderStyle.SLASH -> {
                        val d = radius * 0.95f
                        drawLine(
                            color = color,
                            start = Offset(cx - d, cy + d),
                            end = Offset(cx + d, cy - d),
                            strokeWidth = strokeW,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DerivedAskMarker(
    color: DerivedColor?,
    style: DerivedRenderStyle,
    modifier: Modifier = Modifier
) {
    val colors = LocalTsgColors.current
    if (color == null) {
        Text(
            text = "—",
            style = MaterialTheme.typography.labelMedium,
            color = colors.textMuted,
            modifier = modifier
        )
        return
    }
    val paintColor by animateColorAsState(
        targetValue = if (color == DerivedColor.RED) colors.bankerText else colors.playerText,
        label = "askColor"
    )
    Canvas(modifier = modifier.size(14.dp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = minOf(size.width, size.height) * 0.38f
        when (style) {
            DerivedRenderStyle.RING -> drawCircle(paintColor, r, Offset(cx, cy), style = Stroke(width = 3f))
            DerivedRenderStyle.SOLID -> drawCircle(paintColor, r, Offset(cx, cy))
            DerivedRenderStyle.SLASH -> drawLine(
                color = paintColor,
                start = Offset(cx - r, cy + r),
                end = Offset(cx + r, cy - r),
                strokeWidth = 3f,
                cap = StrokeCap.Round
            )
        }
    }
}
