package com.example.data

import com.example.model.HistoryEntry
import com.example.model.PredictionInfo
import com.example.model.TableRecord
import com.example.model.TableStats
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

sealed interface ParseOutcome {
    data class Success(val tables: List<TableRecord>) : ParseOutcome
    data class MissingList(val message: String?) : ParseOutcome
    data object InvalidJson : ParseOutcome
}

/**
 * Mirrors extractTables(json) from the userscript, supporting:
 * - [...]
 * - { data: [...] }
 * - { tables: [...] }
 * - { data: { tables: [...] } }
 * - { result: [...] }
 */
object TablesParser {

    fun parse(rawJson: String): ParseOutcome {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return ParseOutcome.InvalidJson

        return try {
            val array = when {
                trimmed.startsWith("[") -> JSONArray(trimmed)
                trimmed.startsWith("{") -> {
                    val root = JSONObject(trimmed)
                    extractArray(root) ?: return ParseOutcome.MissingList(
                        root.optString("message").takeIf { it.isNotBlank() }
                    )
                }
                else -> return ParseOutcome.InvalidJson
            }

            val tables = ArrayList<TableRecord>(array.length())
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                tables.add(parseTable(obj, i))
            }
            ParseOutcome.Success(tables)
        } catch (_: Exception) {
            ParseOutcome.InvalidJson
        }
    }

    private fun extractArray(root: JSONObject): JSONArray? {
        root.optJSONArray("data")?.let { return it }
        root.optJSONArray("tables")?.let { return it }
        root.optJSONObject("data")?.optJSONArray("tables")?.let { return it }
        root.optJSONArray("result")?.let { return it }
        return null
    }

    private fun parseTable(obj: JSONObject, fallbackIndex: Int): TableRecord {
        val rawId = obj.opt("table_id") ?: obj.opt("id")
        val tableId = rawId?.toString()?.takeIf { it.isNotBlank() && it != "null" }
            ?: "table_${fallbackIndex + 1}"
        val tableName = obj.optString("table_name")
            .ifBlank { obj.optString("name") }
            .ifBlank { "Bàn $tableId" }
        val status = obj.optInt("status", 1)
        val resultEncoded = obj.optString("result", "")
        val key = parseIntLoose(obj.opt("key")) ?: 0
        val aiWinRate = parseIntLoose(obj.opt("aiWinRate"))

        val predObj = obj.optJSONObject("predictionInfo")
        val predictionInfo = predObj?.let { p ->
            val nextPred = p.optString("nextPred")
                .takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
                ?.uppercase()
            val confidence = parseIntLoose(p.opt("confidence"))
            val histArr = p.optJSONArray("history")
            val history = if (histArr != null) {
                buildList {
                    for (j in 0 until histArr.length()) {
                        val h = histArr.optJSONObject(j) ?: continue
                        add(
                            HistoryEntry(
                                session = h.opt("session")?.toString()?.takeIf { it != "null" } ?: "",
                                prediction = h.optString("prediction", "").uppercase(),
                                result = h.optString("result", "").uppercase(),
                                outcome = h.optString("outcome", "").lowercase()
                            )
                        )
                    }
                }
            } else emptyList()
            PredictionInfo(nextPred = nextPred, confidence = confidence, history = history)
        }

        val statsObj = obj.optJSONObject("tableStats")
        val tableStats = statsObj?.let { s ->
            TableStats(
                b = parseIntLoose(s.opt("b")) ?: 0,
                p = parseIntLoose(s.opt("p")) ?: 0,
                t = parseIntLoose(s.opt("t")) ?: 0
            )
        }

        return TableRecord(
            tableId = tableId,
            tableName = tableName,
            status = status,
            resultEncoded = resultEncoded,
            key = key,
            aiWinRate = aiWinRate,
            predictionInfo = predictionInfo,
            tableStats = tableStats
        )
    }

    private fun parseIntLoose(value: Any?): Int? {
        return when (value) {
            is Int -> value
            is Long -> value.toInt()
            is Double -> value.roundToInt()
            is Float -> value.roundToInt()
            is Number -> value.toDouble().roundToInt()
            is String -> value.trim().removeSuffix("%").toDoubleOrNull()?.roundToInt()
            else -> null
        }
    }
}
