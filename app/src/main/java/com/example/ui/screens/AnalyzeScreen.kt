package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.EngineVote
import com.example.model.ConnectionBadgeState
import com.example.model.DataSource
import com.example.model.RoadSide
import com.example.model.TableRecord
import com.example.ui.MainUiState
import com.example.ui.RoadViewMode
import com.example.ui.components.BeadDotRow
import com.example.ui.components.BigRoadGrid
import com.example.ui.components.DerivedAskMarker
import com.example.ui.components.DerivedRenderStyle
import com.example.ui.components.PulsingDot
import com.example.ui.components.RoadDistributionBar
import com.example.ui.components.SideConfidenceBar
import com.example.ui.components.SignalPill
import com.example.ui.components.TelemetryCard
import com.example.ui.theme.LocalTsgColors
import com.example.ui.theme.MonoFontFamily
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnalyzeScreen(
    state: MainUiState,
    onRefresh: () -> Unit,
    onToggleAuto: () -> Unit,
    onSelectTable: (String) -> Unit,
    onViewModeChange: (RoadViewMode) -> Unit,
    onOpenLogin: () -> Unit,
    onOpenLab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTsgColors.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1) Compact Header Toolbar
            item {
                HeaderBar(
                    connectionState = state.connectionState,
                    autoRefresh = state.autoRefresh,
                    isRefreshing = state.isRefreshing,
                    pollIntervalSec = state.pollIntervalSec,
                    onRefresh = onRefresh,
                    onToggleAuto = onToggleAuto
                )
            }

            // 2) Auth / Error Notice Banner when applicable
            if (state.connectionState is ConnectionBadgeState.NeedLogin ||
                state.connectionState is ConnectionBadgeState.Error
            ) {
                item {
                    StatusAlertCard(
                        connectionState = state.connectionState,
                        onOpenLogin = onOpenLogin,
                        onRetry = onRefresh,
                        onOpenLab = onOpenLab
                    )
                }
            }

            // 3) Empty state if no tables loaded yet
            if (state.selectedTable == null) {
                item {
                    EmptyTablesCard(
                        isConnecting = state.connectionState is ConnectionBadgeState.Connecting,
                        onOpenLogin = onOpenLogin,
                        onOpenLab = onOpenLab,
                        onRetry = onRefresh
                    )
                }
            } else {
                val table = state.selectedTable
                val pred = state.prediction

                // 4) Table selector strip
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.section_select_table),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(end = 4.dp)
                        ) {
                            items(state.tables, key = { it.tableId }) { item ->
                                TableChip(
                                    table = item,
                                    selected = item.tableId == table.tableId,
                                    onClick = { onSelectTable(item.tableId) }
                                )
                            }
                        }
                    }
                }

                // 5) Side-by-side Dual Prediction Comparison Card (Core Userscript Feature)
                item {
                    DualComparisonSection(
                        table = table,
                        pred = pred
                    )
                }

                // 6) Decoded Road Card with Bead/Big Road toggle & Ask B/P mini bar
                item {
                    TelemetryCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(
                                        R.string.label_decoded_road_title,
                                        state.decodedRoad.size,
                                        state.effectiveStats.b,
                                        state.effectiveStats.p,
                                        state.effectiveStats.t
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        RoadDistributionBar(
                            bCount = state.effectiveStats.b,
                            pCount = state.effectiveStats.p,
                            tCount = state.effectiveStats.t
                        )

                        SingleChoiceSegmentedButtonRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("road_view_toggle")
                        ) {
                            SegmentedButton(
                                selected = state.roadViewMode == RoadViewMode.BIG_ROAD,
                                onClick = { onViewModeChange(RoadViewMode.BIG_ROAD) },
                                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                                colors = SegmentedButtonDefaults.colors(
                                    activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    activeContentColor = MaterialTheme.colorScheme.primary,
                                    inactiveContainerColor = Color.Transparent,
                                    inactiveContentColor = colors.textMuted,
                                    activeBorderColor = MaterialTheme.colorScheme.primary,
                                    inactiveBorderColor = colors.border
                                ),
                                label = {
                                    Text(
                                        text = stringResource(R.string.label_view_big_road),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            )
                            SegmentedButton(
                                selected = state.roadViewMode == RoadViewMode.BEADS,
                                onClick = { onViewModeChange(RoadViewMode.BEADS) },
                                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                                colors = SegmentedButtonDefaults.colors(
                                    activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    activeContentColor = MaterialTheme.colorScheme.primary,
                                    inactiveContainerColor = Color.Transparent,
                                    inactiveContentColor = colors.textMuted,
                                    activeBorderColor = MaterialTheme.colorScheme.primary,
                                    inactiveBorderColor = colors.border
                                ),
                                label = {
                                    Text(
                                        text = stringResource(R.string.label_view_beads),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            )
                        }

                        AnimatedContent(
                            targetState = state.roadViewMode,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "roadViewSwitch"
                        ) { mode ->
                            when (mode) {
                                RoadViewMode.BIG_ROAD -> BigRoadGrid(road = state.decodedRoad)
                                RoadViewMode.BEADS -> BeadDotRow(road = state.decodedRoad, maxVisible = 36)
                            }
                        }

                        // Compact Ask B / Ask P strip
                        if (state.decodedRoad.count { it == RoadSide.BANKER || it == RoadSide.PLAYER } >= 4) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.elevatedBg.copy(alpha = 0.7f))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AskPreviewInline(
                                    label = "Hỏi B",
                                    labelColor = colors.bankerText,
                                    bigEye = pred.derivedAnalysis.askB.bigEye,
                                    small = pred.derivedAnalysis.askB.small,
                                    roach = pred.derivedAnalysis.askB.roach
                                )
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(20.dp)
                                        .background(colors.border)
                                )
                                AskPreviewInline(
                                    label = "Hỏi P",
                                    labelColor = colors.playerText,
                                    bigEye = pred.derivedAnalysis.askP.bigEye,
                                    small = pred.derivedAnalysis.askP.small,
                                    roach = pred.derivedAnalysis.askP.roach
                                )
                            }
                        }
                    }
                }

                // 7) 3-Engine Breakdown Card
                item {
                    TelemetryCard {
                        Text(
                            text = stringResource(R.string.label_engine_breakdown),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        EngineVoteRow(vote = pred.markovVote)
                        EngineVoteRow(vote = pred.patternVote)
                        EngineVoteRow(vote = pred.derivedVote)
                    }
                }

                // 8) Server Win/Loss History Card
                item {
                    val hist = table.predictionInfo?.history.orEmpty()
                    TelemetryCard {
                        Text(
                            text = stringResource(R.string.label_history_title, hist.size),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (hist.isEmpty()) {
                            Text(
                                text = stringResource(R.string.label_no_history),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted
                            )
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                hist.take(12).forEach { h ->
                                    val (fg, bg, mark) = when (h.outcome) {
                                        "win" -> Triple(colors.winText, colors.winBg, "✓")
                                        "loss" -> Triple(colors.lossText, colors.lossBg, "✗")
                                        else -> Triple(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, "—")
                                    }
                                    val ses = h.session.takeLast(2).ifBlank { "--" }
                                    SignalPill(
                                        text = "#$ses:${h.prediction}→${h.result} $mark",
                                        textColor = fg,
                                        bgColor = bg,
                                        borderColor = fg.copy(alpha = 0.25f)
                                    )
                                }
                            }
                        }
                    }
                }

                // 9) Raw Payload / Key telemetry chip row
                item {
                    TelemetryCard(
                        backgroundColor = MaterialTheme.colorScheme.surface,
                        borderColor = colors.border.copy(alpha = 0.7f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Key,
                                contentDescription = null,
                                tint = colors.gold,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.label_raw_payload),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted
                            )
                            Spacer(Modifier.weight(1f))
                            SignalPill(
                                text = "KEY ${table.key}",
                                textColor = colors.gold,
                                bgColor = colors.goldBg
                            )
                        }
                        Text(
                            text = table.resultEncoded.ifBlank { "(trống)" },
                            fontFamily = MonoFontFamily,
                            fontSize = 11.sp,
                            color = colors.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Informational footer
            item {
                Text(
                    text = stringResource(R.string.label_disclaimer),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun HeaderBar(
    connectionState: ConnectionBadgeState,
    autoRefresh: Boolean,
    isRefreshing: Boolean,
    pollIntervalSec: Int,
    onRefresh: () -> Unit,
    onToggleAuto: () -> Unit
) {
    val colors = LocalTsgColors.current
    val (statusText, statusColor, pulsing) = when (connectionState) {
        ConnectionBadgeState.Connecting -> Triple(stringResource(R.string.status_connecting), MaterialTheme.colorScheme.primary, true)
        is ConnectionBadgeState.Connected -> {
            val tag = when (connectionState.source) {
                DataSource.ONLINE -> stringResource(R.string.status_source_online)
                DataSource.MANUAL_JSON -> stringResource(R.string.status_source_manual)
                DataSource.SAMPLE -> stringResource(R.string.status_source_sample)
            }
            Triple(
                stringResource(R.string.status_online_tables, tag, connectionState.tableCount),
                if (connectionState.source == DataSource.ONLINE) colors.winText else colors.gold,
                connectionState.source == DataSource.ONLINE && autoRefresh
            )
        }
        is ConnectionBadgeState.NeedLogin -> Triple(
            if (connectionState.statusCode != null) stringResource(R.string.status_need_login, connectionState.statusCode)
            else stringResource(R.string.status_need_login_html),
            colors.gold,
            false
        )
        is ConnectionBadgeState.Error -> Triple(connectionState.message, colors.lossText, false)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.cardBg,
        border = BorderStroke(
            1.dp,
            Brush.horizontalGradient(
                listOf(
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                    colors.border
                )
            )
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.gold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PulsingDot(color = statusColor, isPulsing = pulsing)
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium,
                        color = statusColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    onClick = onToggleAuto,
                    shape = RoundedCornerShape(10.dp),
                    color = if (autoRefresh) colors.winBg else colors.elevatedBg,
                    border = BorderStroke(1.dp, if (autoRefresh) colors.winText.copy(alpha = 0.5f) else colors.border),
                    modifier = Modifier.testTag("auto_toggle_button")
                ) {
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (autoRefresh) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(R.string.cd_auto_toggle),
                            tint = if (autoRefresh) colors.winText else colors.textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (autoRefresh) "${pollIntervalSec}s" else "Tắt",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (autoRefresh) colors.winText else colors.textMuted
                        )
                    }
                }

                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("refresh_button")
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.cd_refresh),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TableChip(
    table: TableRecord,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalTsgColors.current
    val nextP = RoadSide.fromCode(table.predictionInfo?.nextPred)
    val badgeColor = when (nextP) {
        RoadSide.BANKER -> colors.bankerText
        RoadSide.PLAYER -> colors.playerText
        else -> colors.textMuted
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else colors.cardBg,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else colors.border
        ),
        modifier = Modifier.testTag("table_chip_${table.tableId}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (table.isActive) colors.winText else colors.textMuted)
            )
            Column {
                Text(
                    text = table.tableName,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val sub = buildString {
                    if (nextP != null) {
                        append("${nextP.code}·${table.serverConfidence}%")
                    } else {
                        append("—")
                    }
                    if (!table.isActive) append(" [${stringResource(R.string.status_paused_tag)}]")
                }
                Text(
                    text = sub,
                    style = MaterialTheme.typography.labelSmall,
                    color = badgeColor
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DualComparisonSection(
    table: TableRecord,
    pred: com.example.core.PredictionResult
) {
    val colors = LocalTsgColors.current
    val srvSide = RoadSide.fromCode(table.predictionInfo?.nextPred)
    val localSide = pred.predict
    val isConsensus = localSide != null && srvSide != null && localSide == srvSide
    val isDivergent = localSide != null && srvSide != null && localSide != srvSide

    val consensusBorder = when {
        isConsensus -> colors.winText.copy(alpha = 0.55f)
        isDivergent -> colors.gold.copy(alpha = 0.45f)
        else -> colors.border
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Left: Standalone Local Predictor
            val localTextColor = when (localSide) {
                RoadSide.BANKER -> colors.bankerText
                RoadSide.PLAYER -> colors.playerText
                else -> colors.textMuted
            }
            val localBg = when (localSide) {
                RoadSide.BANKER -> colors.bankerBg.copy(alpha = 0.5f)
                RoadSide.PLAYER -> colors.playerBg.copy(alpha = 0.5f)
                else -> colors.cardBg
            }
            TelemetryCard(
                modifier = Modifier.weight(1f),
                backgroundColor = localBg,
                borderColor = if (localSide != null) localTextColor.copy(alpha = 0.45f) else colors.border
            ) {
                Text(
                    text = stringResource(R.string.label_local_algo),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (localSide != null) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (localSide == RoadSide.BANKER) stringResource(R.string.label_banker)
                            else stringResource(R.string.label_player),
                            style = MaterialTheme.typography.headlineSmall,
                            color = localTextColor,
                            maxLines = 1
                        )
                        Text(
                            text = "${pred.confidence}%",
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = localTextColor.copy(alpha = 0.9f),
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                    val total = (pred.totalScoreB + pred.totalScoreP).coerceAtLeast(0.001)
                    SideConfidenceBar(
                        bankerRatio = (pred.totalScoreB / total).toFloat(),
                        bankerColor = colors.bankerSolid,
                        playerColor = colors.playerSolid
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (pred.reasons.isEmpty()) {
                            Text(
                                text = "Cầu cơ bản",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        } else {
                            pred.reasons.take(3).forEach { reason ->
                                SignalPill(
                                    text = reason,
                                    textColor = colors.textSecondary,
                                    bgColor = colors.elevatedBg,
                                    borderColor = colors.border
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = stringResource(R.string.label_waiting),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textMuted
                    )
                    Text(
                        text = pred.reasons.firstOrNull() ?: stringResource(R.string.label_waiting_road),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                }
            }

            // Right: Server ToolSaiGon
            val srvTextColor = when (srvSide) {
                RoadSide.BANKER -> colors.bankerText
                RoadSide.PLAYER -> colors.playerText
                else -> colors.textMuted
            }
            val srvBg = when (srvSide) {
                RoadSide.BANKER -> colors.bankerBg.copy(alpha = 0.4f)
                RoadSide.PLAYER -> colors.playerBg.copy(alpha = 0.4f)
                else -> colors.cardBg
            }
            TelemetryCard(
                modifier = Modifier.weight(1f),
                backgroundColor = srvBg,
                borderColor = if (srvSide != null) srvTextColor.copy(alpha = 0.45f) else colors.border
            ) {
                Text(
                    text = stringResource(R.string.label_server_algo),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (srvSide != null) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (srvSide == RoadSide.BANKER) stringResource(R.string.label_banker)
                            else stringResource(R.string.label_player),
                            style = MaterialTheme.typography.headlineSmall,
                            color = srvTextColor,
                            maxLines = 1
                        )
                        Text(
                            text = "${table.serverConfidence}%",
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = srvTextColor.copy(alpha = 0.9f),
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                    val info = table.predictionInfo
                    val ratio = if (info != null && (info.wins + info.losses) > 0) {
                        info.wins.toFloat() / (info.wins + info.losses)
                    } else 0f
                    SideConfidenceBar(
                        bankerRatio = ratio,
                        bankerColor = colors.winText,
                        playerColor = colors.lossText
                    )
                    Text(
                        text = if (info != null && (info.wins + info.losses) > 0) {
                            stringResource(R.string.label_server_real, info.wins, info.losses, info.realAccuracyPct)
                        } else {
                            stringResource(R.string.label_no_history)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                } else {
                    Text(
                        text = "--",
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.textMuted
                    )
                    Text(
                        text = stringResource(R.string.label_waiting_api),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                }
            }
        }

        // Consensus banner
        if (localSide != null && srvSide != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = if (isConsensus) colors.winBg else colors.goldBg,
                border = BorderStroke(1.dp, consensusBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (isConsensus) Icons.Rounded.CheckCircle else Icons.Rounded.Balance,
                        contentDescription = null,
                        tint = if (isConsensus) colors.winText else colors.gold,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isConsensus) {
                            val sideLabel = if (localSide == RoadSide.BANKER) "BANKER" else "PLAYER"
                            stringResource(R.string.label_consensus, sideLabel)
                        } else {
                            stringResource(R.string.label_divergent)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isConsensus) colors.winText else colors.gold
                    )
                }
            }
        }
    }
}

@Composable
private fun AskPreviewInline(
    label: String,
    labelColor: Color,
    bigEye: com.example.model.DerivedColor?,
    small: com.example.model.DerivedColor?,
    roach: com.example.model.DerivedColor?
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = labelColor
        )
        DerivedAskMarker(color = bigEye, style = DerivedRenderStyle.RING)
        DerivedAskMarker(color = small, style = DerivedRenderStyle.SOLID)
        DerivedAskMarker(color = roach, style = DerivedRenderStyle.SLASH)
    }
}

@Composable
private fun EngineVoteRow(vote: EngineVote) {
    val colors = LocalTsgColors.current
    val dirColor = when (vote.direction) {
        RoadSide.BANKER -> colors.bankerText
        RoadSide.PLAYER -> colors.playerText
        else -> colors.textMuted
    }
    val dirBg = when (vote.direction) {
        RoadSide.BANKER -> colors.bankerBg
        RoadSide.PLAYER -> colors.playerBg
        else -> colors.elevatedBg
    }
    val score = maxOf(vote.scoreB, vote.scoreP)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(colors.elevatedBg.copy(alpha = 0.55f))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = vote.label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = vote.summary,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        SignalPill(
            text = if (vote.direction != null) {
                "${vote.direction.code} (+${((score * 100).roundToInt() / 100f)})"
            } else "Trung tính",
            textColor = dirColor,
            bgColor = dirBg,
            borderColor = dirColor.copy(alpha = 0.3f)
        )
    }
}

@Composable
private fun StatusAlertCard(
    connectionState: ConnectionBadgeState,
    onOpenLogin: () -> Unit,
    onRetry: () -> Unit,
    onOpenLab: () -> Unit
) {
    val colors = LocalTsgColors.current
    val isAuth = connectionState is ConnectionBadgeState.NeedLogin
    val accent = if (isAuth) colors.gold else colors.lossText
    val bg = if (isAuth) colors.goldBg else colors.lossBg
    val msg = when (connectionState) {
        is ConnectionBadgeState.NeedLogin ->
            if (connectionState.statusCode != null) stringResource(R.string.status_need_login, connectionState.statusCode)
            else stringResource(R.string.status_need_login_html)
        is ConnectionBadgeState.Error -> connectionState.message
        else -> ""
    }

    TelemetryCard(
        backgroundColor = bg.copy(alpha = 0.65f),
        borderColor = accent.copy(alpha = 0.5f)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (isAuth) Icons.Outlined.Lock else Icons.Rounded.Warning,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = msg,
                style = MaterialTheme.typography.titleSmall,
                color = accent,
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onOpenLogin,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier.testTag("alert_login_button")
            ) {
                Icon(Icons.Rounded.Login, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.action_login_sync))
            }
            OutlinedButton(
                onClick = onRetry,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(stringResource(R.string.action_retry), color = accent)
            }
        }
    }
}

@Composable
private fun EmptyTablesCard(
    isConnecting: Boolean,
    onOpenLogin: () -> Unit,
    onOpenLab: () -> Unit,
    onRetry: () -> Unit
) {
    val colors = LocalTsgColors.current
    TelemetryCard(
        backgroundColor = colors.cardBg,
        borderColor = colors.border
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                if (isConnecting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        strokeWidth = 2.5.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Analytics,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
            Text(
                text = stringResource(R.string.empty_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.empty_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onOpenLogin,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("empty_login_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_login_sync), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onOpenLab,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("empty_lab_button"),
                    border = BorderStroke(1.dp, colors.borderActive.copy(alpha = 0.6f))
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.nav_lab), maxLines = 1)
                }
            }
        }
    }
}
