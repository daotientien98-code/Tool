package com.example.model

enum class RoadSide(val code: Char) {
    BANKER('B'),
    PLAYER('P'),
    TIE('T');

    companion object {
        fun fromChar(ch: Char): RoadSide? = when (ch.uppercaseChar()) {
            'B' -> BANKER
            'P' -> PLAYER
            'T' -> TIE
            else -> null
        }

        fun fromCode(raw: String?): RoadSide? {
            val upper = raw?.trim()?.uppercase() ?: return null
            return when (upper) {
                "B", "BANKER" -> BANKER
                "P", "PLAYER" -> PLAYER
                "T", "TIE" -> TIE
                else -> null
            }
        }
    }
}

enum class DerivedColor(val code: Char) {
    RED('R'),
    BLUE('B')
}

data class HistoryEntry(
    val session: String,
    val prediction: String,
    val result: String,
    val outcome: String // "win", "loss", "tie", or raw
)

data class PredictionInfo(
    val nextPred: String?,
    val confidence: Int?,
    val history: List<HistoryEntry>
) {
    val wins: Int get() = history.count { it.outcome.equals("win", ignoreCase = true) }
    val losses: Int get() = history.count { it.outcome.equals("loss", ignoreCase = true) }
    val realAccuracyPct: Int
        get() {
            val total = wins + losses
            return if (total > 0) kotlin.math.round((wins.toDouble() / total) * 100.0).toInt() else 0
        }
}

data class TableStats(
    val b: Int,
    val p: Int,
    val t: Int
)

data class TableRecord(
    val tableId: String,
    val tableName: String,
    val status: Int, // 1 = active, else paused
    val resultEncoded: String,
    val key: Int,
    val aiWinRate: Int?,
    val predictionInfo: PredictionInfo?,
    val tableStats: TableStats?
) {
    val isActive: Boolean get() = status == 1
    val serverConfidence: Int
        get() = predictionInfo?.confidence ?: aiWinRate ?: 0
}

sealed interface ConnectionBadgeState {
    data object Connecting : ConnectionBadgeState
    data class Connected(val source: DataSource, val tableCount: Int) : ConnectionBadgeState
    data class NeedLogin(val statusCode: Int?) : ConnectionBadgeState
    data class Error(val message: String) : ConnectionBadgeState
}

enum class DataSource {
    ONLINE,
    MANUAL_JSON,
    SAMPLE
}

data class BigRoadColumn(
    val side: RoadSide,
    val cells: List<BigRoadCell>
)

data class BigRoadCell(
    val side: RoadSide,
    val tieCount: Int = 0
)

data class GridPoint(
    val col: Int,
    val row: Int,
    val side: RoadSide,
    val tieCount: Int = 0
)

data class DerivedGridPoint(
    val col: Int,
    val row: Int,
    val color: DerivedColor
)
