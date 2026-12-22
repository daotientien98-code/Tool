package com.example.core

import com.example.model.DerivedColor
import com.example.model.DerivedGridPoint
import com.example.model.GridPoint
import com.example.model.RoadSide
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

data class RoadColumn(val side: RoadSide, var len: Int)

data class AskCell(
    val bigEye: DerivedColor?,
    val small: DerivedColor?,
    val roach: DerivedColor?
)

data class DerivedPrediction(
    val color: DerivedColor,
    val confidence: Double
)

data class DerivedAnalysis(
    val bigEye: List<DerivedColor>,
    val small: List<DerivedColor>,
    val roach: List<DerivedColor>,
    val askB: AskCell,
    val askP: AskCell,
    val bigEyePred: DerivedPrediction?,
    val smallPred: DerivedPrediction?,
    val roachPred: DerivedPrediction?
)

data class MarkovOrderMatch(
    val order: Int,
    val pattern: String,
    val count: Int,
    val weightedB: Double,
    val weightedP: Double,
    val probB: Double,
    val effectiveWeight: Double
)

data class EngineVote(
    val label: String,
    val direction: RoadSide?,
    val scoreB: Double,
    val scoreP: Double,
    val summary: String
)

data class PredictionResult(
    val predict: RoadSide?,
    val confidence: Int,
    val reasons: List<String>,
    val totalScoreB: Double,
    val totalScoreP: Double,
    val markovVote: EngineVote,
    val patternVote: EngineVote,
    val derivedVote: EngineVote,
    val markovMatches: List<MarkovOrderMatch>,
    val derivedAnalysis: DerivedAnalysis
)

/**
 * Exact Kotlin port of the standalone Markov + Streak/Alternate + 3-Derived-Road Predictor.
 */
object RoadPredictor {

    private data class MarkovSpec(val order: Int, val minSamples: Int, val decay: Double, val weight: Double)

    private val markovSpecs = listOf(
        MarkovSpec(order = 4, minSamples = 2, decay = 0.96, weight = 1.6),
        MarkovSpec(order = 3, minSamples = 3, decay = 0.96, weight = 1.3),
        MarkovSpec(order = 2, minSamples = 3, decay = 0.95, weight = 1.0),
        MarkovSpec(order = 1, minSamples = 6, decay = 0.94, weight = 0.6)
    )

    fun evalDerivedCell(cols: List<RoadColumn>, cIdx: Int, rIdx: Int, lb: Int): DerivedColor? {
        if (cIdx < lb || (cIdx == lb && rIdx == 0)) return null
        if (rIdx == 0) {
            return if (cols[cIdx - 1].len == cols[cIdx - 1 - lb].len) DerivedColor.RED else DerivedColor.BLUE
        }
        val refLen = cols[cIdx - lb].len
        return when {
            rIdx < refLen -> DerivedColor.RED
            rIdx == refLen -> DerivedColor.BLUE
            else -> DerivedColor.RED
        }
    }

    fun getDerivedRoadsAndAsk(road: List<RoadSide>): DerivedAnalysis {
        val clean = road.filter { it == RoadSide.BANKER || it == RoadSide.PLAYER }
        val bigEye = mutableListOf<DerivedColor>()
        val small = mutableListOf<DerivedColor>()
        val roach = mutableListOf<DerivedColor>()
        val cols = mutableListOf<RoadColumn>()

        for (c in clean) {
            if (cols.isEmpty() || cols.last().side != c) {
                cols.add(RoadColumn(c, 1))
            } else {
                cols.last().len++
            }
            val ci = cols.lastIndex
            val ri = cols[ci].len - 1
            evalDerivedCell(cols, ci, ri, 1)?.let { bigEye.add(it) }
            evalDerivedCell(cols, ci, ri, 2)?.let { small.add(it) }
            evalDerivedCell(cols, ci, ri, 3)?.let { roach.add(it) }
        }

        fun ask(nextSide: RoadSide): AskCell {
            val c2 = mutableListOf<RoadColumn>()
            for (x in clean + nextSide) {
                if (c2.isEmpty() || c2.last().side != x) {
                    c2.add(RoadColumn(x, 1))
                } else {
                    c2.last().len++
                }
            }
            val ci = c2.lastIndex
            val ri = c2[ci].len - 1
            return AskCell(
                bigEye = evalDerivedCell(c2, ci, ri, 1),
                small = evalDerivedCell(c2, ci, ri, 2),
                roach = evalDerivedCell(c2, ci, ri, 3)
            )
        }

        return DerivedAnalysis(
            bigEye = bigEye,
            small = small,
            roach = roach,
            askB = ask(RoadSide.BANKER),
            askP = ask(RoadSide.PLAYER),
            bigEyePred = predictDerivedColor(bigEye),
            smallPred = predictDerivedColor(small),
            roachPred = predictDerivedColor(roach)
        )
    }

    fun predictDerivedColor(seq: List<DerivedColor>): DerivedPrediction? {
        val n = seq.size
        if (n < 4) return null
        var sR = 0.0
        var sB = 0.0

        val last = seq[n - 1]
        var st = 1
        for (i in n - 2 downTo 0) {
            if (seq[i] == last) st++ else break
        }
        if (st >= 2) {
            val want = if (st <= 5) last else if (last == DerivedColor.RED) DerivedColor.BLUE else DerivedColor.RED
            val w = when {
                st >= 6 -> 1.5
                st >= 3 -> 1.35
                else -> 0.9
            }
            if (want == DerivedColor.RED) sR += w else sB += w
        }

        if (n >= 4) {
            val t4 = seq.subList(n - 4, n).joinToString("") { it.code.toString() }
            if (t4 == "RBRB" || t4 == "BRBR") {
                if (last == DerivedColor.RED) sB += 1.4 else sR += 1.4
            } else if (t4 == "RRBB" || t4 == "BBRR") {
                if (last == DerivedColor.RED) sB += 1.2 else sR += 1.2
            }
        }

        val derivedPatternSpecs = listOf(
            Triple(3, 1.8, 2),
            Triple(2, 1.3, 3)
        )
        for ((ord, w, minS) in derivedPatternSpecs) {
            if (n <= ord) continue
            val pat = seq.subList(n - ord, n).joinToString("") { it.code.toString() }
            var cR = 0
            var cB = 0
            for (i in 0 until n - ord) {
                val slice = seq.subList(i, i + ord).joinToString("") { it.code.toString() }
                if (slice == pat) {
                    if (seq[i + ord] == DerivedColor.RED) cR++ else cB++
                }
            }
            if (cR + cB >= minS) {
                val rel = min(1.0, (cR + cB) / 5.0)
                sR += ((cR + 0.5) / (cR + cB + 1.0)) * w * rel
                sB += ((cB + 0.5) / (cR + cB + 1.0)) * w * rel
            }
        }

        val tot = sR + sB
        if (tot <= 0.0 || abs(sR - sB) / tot < 0.08) return null
        return DerivedPrediction(
            color = if (sR >= sB) DerivedColor.RED else DerivedColor.BLUE,
            confidence = abs(sR - sB) / tot
        )
    }

    fun predict(road: List<RoadSide>): PredictionResult {
        val arr = road.filter { it == RoadSide.BANKER || it == RoadSide.PLAYER }
        val derivedAnalysis = getDerivedRoadsAndAsk(road)
        val n = arr.size
        if (n < 4) {
            return PredictionResult(
                predict = null,
                confidence = 0,
                reasons = listOf("Chưa đủ 4 ván"),
                totalScoreB = 0.0,
                totalScoreP = 0.0,
                markovVote = EngineVote("Markov", null, 0.0, 0.0, "Cần ≥4 ván"),
                patternVote = EngineVote("Cầu bệt / Đảo", null, 0.0, 0.0, "Cần ≥4 ván"),
                derivedVote = EngineVote("3 Cầu phụ", null, 0.0, 0.0, "Cần ≥6 ván"),
                markovMatches = emptyList(),
                derivedAnalysis = derivedAnalysis
            )
        }

        var scB = 0.06
        var scP = 0.0
        val reasons = mutableListOf<String>()

        // 1) Multi-order Markov (Order 1..4)
        var mkLogOdds = 0.0
        var mkW = 0.0
        val markovMatches = mutableListOf<MarkovOrderMatch>()
        for (spec in markovSpecs) {
            if (n <= spec.order) continue
            val pat = arr.subList(n - spec.order, n).joinToString("") { it.code.toString() }
            var wb = 0.0
            var wp = 0.0
            var cnt = 0
            for (i in 0 until n - spec.order) {
                val slice = arr.subList(i, i + spec.order).joinToString("") { it.code.toString() }
                if (slice == pat) {
                    val dw = spec.decay.pow((n - spec.order - 1 - i).toDouble())
                    if (arr[i + spec.order] == RoadSide.BANKER) wb += dw else wp += dw
                    cnt++
                }
            }
            if (cnt >= spec.minSamples && wb + wp > 0.0) {
                val pB = (wb + 1.0) / (wb + wp + 2.0)
                val ew = spec.weight * (cnt / (cnt + 4.0))
                mkLogOdds += ln(pB / (1.0 - pB)) * ew
                mkW += ew
                markovMatches.add(
                    MarkovOrderMatch(
                        order = spec.order,
                        pattern = pat,
                        count = cnt,
                        weightedB = wb,
                        weightedP = wp,
                        probB = pB,
                        effectiveWeight = ew
                    )
                )
            }
        }

        val markovVote = if (mkW > 0.0) {
            val pMixB = 1.0 / (1.0 + exp(-(mkLogOdds / mkW)))
            val edge = abs(pMixB - 0.5) * 2.0
            if (edge >= 0.06) {
                val dir = if (pMixB >= 0.5) RoadSide.BANKER else RoadSide.PLAYER
                val wt = 1.45 * min(1.0, 0.35 + edge * 1.15)
                if (dir == RoadSide.BANKER) scB += wt else scP += wt
                reasons.add("Markov→${dir.code}")
                EngineVote(
                    label = "Markov",
                    direction = dir,
                    scoreB = if (dir == RoadSide.BANKER) wt else 0.0,
                    scoreP = if (dir == RoadSide.PLAYER) wt else 0.0,
                    summary = "B ${(pMixB * 100).roundToInt()}% · ${markovMatches.size} bậc khớp"
                )
            } else {
                EngineVote("Markov", null, 0.0, 0.0, "Cân bằng (${(pMixB * 100).roundToInt()}%)")
            }
        } else {
            EngineVote("Markov", null, 0.0, 0.0, "Chưa đủ mẫu lặp")
        }

        // 2) Streak ("Cầu bệt") & Alternating 1-1 / 2-2 ("Cầu đảo")
        val last = arr[n - 1]
        var st = 1
        for (i in n - 2 downTo 0) {
            if (arr[i] == last) st++ else break
        }
        val patternVote = if (st >= 3) {
            val dir = if (st <= 5) last else if (last == RoadSide.BANKER) RoadSide.PLAYER else RoadSide.BANKER
            val wt = if (st >= 6) 1.15 else 0.95
            if (dir == RoadSide.BANKER) scB += wt else scP += wt
            val reason = if (st <= 5) "Bệt×$st→${dir.code}" else "Bẻ×$st→${dir.code}"
            reasons.add(reason)
            EngineVote(
                label = "Cầu bệt / Đảo",
                direction = dir,
                scoreB = if (dir == RoadSide.BANKER) wt else 0.0,
                scoreP = if (dir == RoadSide.PLAYER) wt else 0.0,
                summary = reason
            )
        } else if (n >= 4) {
            val t4 = arr.subList(n - 4, n).joinToString("") { it.code.toString() }
            if (t4 == "BPBP" || t4 == "PBPB") {
                val dir = if (last == RoadSide.BANKER) RoadSide.PLAYER else RoadSide.BANKER
                if (dir == RoadSide.BANKER) scB += 1.05 else scP += 1.05
                val reason = "1-1→${dir.code}"
                reasons.add(reason)
                EngineVote(
                    label = "Cầu bệt / Đảo",
                    direction = dir,
                    scoreB = if (dir == RoadSide.BANKER) 1.05 else 0.0,
                    scoreP = if (dir == RoadSide.PLAYER) 1.05 else 0.0,
                    summary = reason
                )
            } else if (t4 == "BBPP" || t4 == "PPBB") {
                val dir = if (last == RoadSide.BANKER) RoadSide.PLAYER else RoadSide.BANKER
                if (dir == RoadSide.BANKER) scB += 0.90 else scP += 0.90
                val reason = "2-2→${dir.code}"
                reasons.add(reason)
                EngineVote(
                    label = "Cầu bệt / Đảo",
                    direction = dir,
                    scoreB = if (dir == RoadSide.BANKER) 0.90 else 0.0,
                    scoreP = if (dir == RoadSide.PLAYER) 0.90 else 0.0,
                    summary = reason
                )
            } else {
                EngineVote("Cầu bệt / Đảo", null, 0.0, 0.0, "Chưa rõ mẫu ($t4)")
            }
        } else {
            EngineVote("Cầu bệt / Đảo", null, 0.0, 0.0, "Đang tích lũy")
        }

        // 3) 3 Derived Roads (Big Eye / Small / Roach)
        val derivedVote = if (n >= 6) {
            var dB = 0.0
            var dP = 0.0
            val dList = mutableListOf<String>()

            data class DerivedItem(
                val label: String,
                val weight: Double,
                val askBColor: DerivedColor?,
                val askPColor: DerivedColor?,
                val pred: DerivedPrediction?
            )

            val items = listOf(
                DerivedItem("MắtLớn", 1.15, derivedAnalysis.askB.bigEye, derivedAnalysis.askP.bigEye, derivedAnalysis.bigEyePred),
                DerivedItem("Nhỏ", 1.0, derivedAnalysis.askB.small, derivedAnalysis.askP.small, derivedAnalysis.smallPred),
                DerivedItem("Gián", 0.9, derivedAnalysis.askB.roach, derivedAnalysis.askP.roach, derivedAnalysis.roachPred)
            )
            for (item in items) {
                val cB = item.askBColor
                val cP = item.askPColor
                if (cB == null || cP == null || cB == cP) continue
                val pred = item.pred ?: continue
                if (pred.color == cB) {
                    dB += item.weight * pred.confidence
                    dList.add("${item.label}→B")
                } else if (pred.color == cP) {
                    dP += item.weight * pred.confidence
                    dList.add("${item.label}→P")
                }
            }
            if (dB + dP > 0.0 && abs(dB - dP) / (dB + dP) >= 0.1) {
                val dir = if (dB >= dP) RoadSide.BANKER else RoadSide.PLAYER
                val wt = 1.25 * min(1.0, 0.35 + (abs(dB - dP) / (dB + dP)) * 0.65)
                if (dir == RoadSide.BANKER) scB += wt else scP += wt
                val joined = dList.joinToString(" ")
                reasons.add(joined)
                EngineVote(
                    label = "3 Cầu phụ",
                    direction = dir,
                    scoreB = if (dir == RoadSide.BANKER) wt else 0.0,
                    scoreP = if (dir == RoadSide.PLAYER) wt else 0.0,
                    summary = joined
                )
            } else {
                EngineVote("3 Cầu phụ", null, 0.0, 0.0, if (dList.isEmpty()) "Chưa phân hóa" else dList.joinToString(" "))
            }
        } else {
            EngineVote("3 Cầu phụ", null, 0.0, 0.0, "Cần ≥6 ván B/P")
        }

        val tot = scB + scP
        val predict = if (scB >= scP) RoadSide.BANKER else RoadSide.PLAYER
        val edge = if (tot > 0.0) abs(scB - scP) / tot else 0.0
        val confidence = min(78, max(51, (51.0 + edge * 24.0).roundToInt()))

        return PredictionResult(
            predict = predict,
            confidence = confidence,
            reasons = reasons,
            totalScoreB = scB,
            totalScoreP = scP,
            markovVote = markovVote,
            patternVote = patternVote,
            derivedVote = derivedVote,
            markovMatches = markovMatches,
            derivedAnalysis = derivedAnalysis
        )
    }

    /**
     * Lays out a standard 6-row Baccarat Big Road grid with dragon-tail right turns and tie counters.
     */
    fun buildBigRoadGrid(road: List<RoadSide>, maxRows: Int = 6): Pair<List<GridPoint>, Int> {
        val occupied = mutableSetOf<Pair<Int, Int>>()
        val points = mutableListOf<GridPoint>()
        var lastSide: RoadSide? = null
        var logicalCol = -1
        var curCol = 0
        var curRow = 0
        var pendingTies = 0
        var maxCol = 0

        for (side in road) {
            if (side == RoadSide.TIE) {
                if (points.isNotEmpty()) {
                    val last = points.last()
                    points[points.lastIndex] = last.copy(tieCount = last.tieCount + 1)
                } else {
                    pendingTies++
                }
                continue
            }

            if (lastSide == null) {
                logicalCol = 0
                curCol = 0
                curRow = 0
            } else if (side != lastSide) {
                logicalCol++
                curCol = logicalCol
                curRow = 0
                while (occupied.contains(curCol to 0)) {
                    curCol++
                }
            } else {
                val nextRow = curRow + 1
                if (nextRow < maxRows && !occupied.contains(curCol to nextRow)) {
                    curRow = nextRow
                } else {
                    curCol++
                    while (occupied.contains(curCol to curRow)) {
                        curCol++
                    }
                }
            }

            lastSide = side
            occupied.add(curCol to curRow)
            points.add(GridPoint(curCol, curRow, side, pendingTies))
            pendingTies = 0
            if (curCol > maxCol) maxCol = curCol
        }

        return points to (if (points.isEmpty()) 0 else maxCol + 1)
    }

    /**
     * Lays out a 6-row Derived Road grid (Red/Blue) with dragon-tail turning.
     */
    fun buildDerivedGrid(seq: List<DerivedColor>, maxRows: Int = 6): Pair<List<DerivedGridPoint>, Int> {
        val occupied = mutableSetOf<Pair<Int, Int>>()
        val points = mutableListOf<DerivedGridPoint>()
        var lastColor: DerivedColor? = null
        var logicalCol = -1
        var curCol = 0
        var curRow = 0
        var maxCol = 0

        for (color in seq) {
            if (lastColor == null) {
                logicalCol = 0
                curCol = 0
                curRow = 0
            } else if (color != lastColor) {
                logicalCol++
                curCol = logicalCol
                curRow = 0
                while (occupied.contains(curCol to 0)) curCol++
            } else {
                val nextRow = curRow + 1
                if (nextRow < maxRows && !occupied.contains(curCol to nextRow)) {
                    curRow = nextRow
                } else {
                    curCol++
                    while (occupied.contains(curCol to curRow)) curCol++
                }
            }
            lastColor = color
            occupied.add(curCol to curRow)
            points.add(DerivedGridPoint(curCol, curRow, color))
            if (curCol > maxCol) maxCol = curCol
        }
        return points to (if (points.isEmpty()) 0 else maxCol + 1)
    }
}
