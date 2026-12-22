package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.DerivedPrediction
import com.example.core.MarkovOrderMatch
import com.example.model.DerivedColor
import com.example.model.HistoryEntry
import com.example.ui.MainUiState
import com.example.ui.components.DerivedAskMarker
import com.example.ui.components.DerivedRenderStyle
import com.example.ui.components.DerivedRoadGrid
import com.example.ui.components.SideConfidenceBar
import com.example.ui.components.SignalPill
import com.example.ui.components.TelemetryCard
import com.example.ui.theme.LocalTsgColors
import com.example.ui.theme.MonoFontFamily
import kotlin.math.roundToInt

@Composable
fun DerivedRoadsScreen(
    state: MainUiState,
    modifier: Modifier = Modifier
) {
    val colors = LocalTsgColors.current
    val table = state.selectedTable
    val derived = state.prediction.derivedAnalysis

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        if (table == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Outlined.GridOn,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(44.dp)
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.empty_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.derived_need_more),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted
                )
            }
            return@Box
        }

        val hist = table.predictionInfo?.history.orEmpty()

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.derived_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${table.tableName} · ${state.decodedRoad.size} ván đã giải mã",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                }
            }

            // Ask B / Ask P Comparison Matrix
            item {
                TelemetryCard {
                    Text(
                        text = stringResource(R.string.derived_ask_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Cầu phụ", style = MaterialTheme.typography.labelSmall, color = colors.textMuted, modifier = Modifier.weight(1.4f))
                        Text("Hỏi B", style = MaterialTheme.typography.labelSmall, color = colors.bankerText, modifier = Modifier.weight(0.6f))
                        Text("Hỏi P", style = MaterialTheme.typography.labelSmall, color = colors.playerText, modifier = Modifier.weight(0.6f))
                        Text("Xu hướng", style = MaterialTheme.typography.labelSmall, color = colors.gold, modifier = Modifier.weight(1f))
                    }
                    AskMatrixRow(
                        name = stringResource(R.string.derived_big_eye),
                        style = DerivedRenderStyle.RING,
                        askB = derived.askB.bigEye,
                        askP = derived.askP.bigEye,
                        pred = derived.bigEyePred
                    )
                    AskMatrixRow(
                        name = stringResource(R.string.derived_small),
                        style = DerivedRenderStyle.SOLID,
                        askB = derived.askB.small,
                        askP = derived.askP.small,
                        pred = derived.smallPred
                    )
                    AskMatrixRow(
                        name = stringResource(R.string.derived_roach),
                        style = DerivedRenderStyle.SLASH,
                        askB = derived.askB.roach,
                        askP = derived.askP.roach,
                        pred = derived.roachPred
                    )
                }
            }

            // 3 Visual Derived Road Grids
            item {
                DerivedSectionCard(
                    title = stringResource(R.string.derived_big_eye),
                    sequence = derived.bigEye,
                    style = DerivedRenderStyle.RING,
                    pred = derived.bigEyePred
                )
            }
            item {
                DerivedSectionCard(
                    title = stringResource(R.string.derived_small),
                    sequence = derived.small,
                    style = DerivedRenderStyle.SOLID,
                    pred = derived.smallPred
                )
            }
            item {
                DerivedSectionCard(
                    title = stringResource(R.string.derived_roach),
                    sequence = derived.roach,
                    style = DerivedRenderStyle.SLASH,
                    pred = derived.roachPred
                )
            }

            // Markov Matches Table
            item {
                TelemetryCard {
                    Text(
                        text = stringResource(R.string.derived_markov_table),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val matches = state.prediction.markovMatches
                    if (matches.isEmpty()) {
                        Text(
                            text = stringResource(R.string.derived_no_matches),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted
                        )
                    } else {
                        matches.forEach { m ->
                            MarkovMatchRow(match = m)
                        }
                    }
                }
            }

            // Full Server History List
            item {
                Text(
                    text = "${stringResource(R.string.derived_full_history)} (${hist.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            if (hist.isEmpty()) {
                item {
                    TelemetryCard {
                        Text(
                            text = stringResource(R.string.label_no_history),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted
                        )
                    }
                }
            } else {
                items(hist.take(30)) { entry ->
                    HistoryRowCard(entry = entry)
                }
            }
        }
    }
}

@Composable
private fun AskMatrixRow(
    name: String,
    style: DerivedRenderStyle,
    askB: DerivedColor?,
    askP: DerivedColor?,
    pred: DerivedPrediction?
) {
    val colors = LocalTsgColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(colors.elevatedBg.copy(alpha = 0.55f))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1.4f)
        )
        Box(modifier = Modifier.weight(0.6f), contentAlignment = Alignment.CenterStart) {
            DerivedAskMarker(color = askB, style = style)
        }
        Box(modifier = Modifier.weight(0.6f), contentAlignment = Alignment.CenterStart) {
            DerivedAskMarker(color = askP, style = style)
        }
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            if (pred != null) {
                val label = if (pred.color == DerivedColor.RED) "Đỏ" else "Xanh"
                val fg = if (pred.color == DerivedColor.RED) colors.bankerText else colors.playerText
                val bg = if (pred.color == DerivedColor.RED) colors.bankerBg else colors.playerBg
                SignalPill(
                    text = "$label ${(pred.confidence * 100).roundToInt()}%",
                    textColor = fg,
                    bgColor = bg
                )
            } else {
                Text("—", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
            }
        }
    }
}

@Composable
private fun DerivedSectionCard(
    title: String,
    sequence: List<DerivedColor>,
    style: DerivedRenderStyle,
    pred: DerivedPrediction?
) {
    val colors = LocalTsgColors.current
    val rCount = sequence.count { it == DerivedColor.RED }
    val bCount = sequence.count { it == DerivedColor.BLUE }
    TelemetryCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${sequence.size} ô · Đỏ: $rCount · Xanh: $bCount",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted
                )
            }
            if (pred != null) {
                val label = if (pred.color == DerivedColor.RED) "Dự báo: Đỏ" else "Dự báo: Xanh"
                val fg = if (pred.color == DerivedColor.RED) colors.bankerText else colors.playerText
                val bg = if (pred.color == DerivedColor.RED) colors.bankerBg else colors.playerBg
                SignalPill(text = label, textColor = fg, bgColor = bg)
            }
        }
        DerivedRoadGrid(sequence = sequence, style = style)
    }
}

@Composable
private fun MarkovMatchRow(match: MarkovOrderMatch) {
    val colors = LocalTsgColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(colors.elevatedBg.copy(alpha = 0.55f))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SignalPill(
                    text = stringResource(R.string.derived_order, match.order),
                    textColor = MaterialTheme.colorScheme.primary,
                    bgColor = MaterialTheme.colorScheme.primaryContainer
                )
                Text(
                    text = match.pattern,
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = colors.gold
                )
            }
            Text(
                text = "n=${match.count} · B ${(match.probB * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary
            )
        }
        SideConfidenceBar(
            bankerRatio = match.probB.toFloat(),
            bankerColor = colors.bankerSolid,
            playerColor = colors.playerSolid,
            height = 5.dp
        )
    }
}

@Composable
private fun HistoryRowCard(entry: HistoryEntry) {
    val colors = LocalTsgColors.current
    val (fg, bg, mark) = when (entry.outcome) {
        "win" -> Triple(colors.winText, colors.winBg, "✓ THẮNG")
        "loss" -> Triple(colors.lossText, colors.lossBg, "✗ THUA")
        else -> Triple(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, "— HÒA")
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(colors.cardBg)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = "Phiên #${entry.session.ifBlank { "--" }}",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textMuted
            )
            Text(
                text = "Dự đoán: ${entry.prediction}  →  Kết quả: ${entry.result}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        SignalPill(text = mark, textColor = fg, bgColor = bg)
    }
}
