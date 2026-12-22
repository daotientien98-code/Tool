package com.example.core

import com.example.model.RoadSide

/**
 * Pure Kotlin RFC-4648 Base64 + single-byte XOR decoder.
 * Works identically on Android API 24+ and JVM unit tests without android.util.Base64 stubs.
 */
object XorDecoder {
    private const val B64_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

    private val decodeTable = IntArray(128) { -1 }.apply {
        B64_ALPHABET.forEachIndexed { index, c -> this[c.code] = index }
    }

    fun decodeXorRoad(b64: String?, key: Int): List<RoadSide> {
        if (b64.isNullOrBlank()) return emptyList()
        val bytes = decodeBase64(b64.trim()) ?: return emptyList()
        val xorKey = key and 0xFF
        val out = ArrayList<RoadSide>(bytes.size)
        for (b in bytes) {
            val code = (b.toInt() and 0xFF) xor xorKey
            val side = RoadSide.fromChar(code.toChar())
            if (side != null) out.add(side)
        }
        return out
    }

    fun decodeXorRawText(b64: String?, key: Int): String? {
        if (b64.isNullOrBlank()) return null
        val bytes = decodeBase64(b64.trim()) ?: return null
        val xorKey = key and 0xFF
        val sb = StringBuilder(bytes.size)
        for (b in bytes) {
            val code = (b.toInt() and 0xFF) xor xorKey
            if (code in 32..126) sb.append(code.toChar()) else sb.append('.')
        }
        return sb.toString()
    }

    fun encodeXorRoad(rawRoad: String, key: Int): String {
        val xorKey = key and 0xFF
        val bytes = ByteArray(rawRoad.length) { idx ->
            ((rawRoad[idx].code and 0xFF) xor xorKey).toByte()
        }
        return encodeBase64(bytes)
    }

    internal fun decodeBase64(input: String): ByteArray? {
        val clean = buildString(input.length) {
            for (ch in input) {
                if (!ch.isWhitespace()) append(ch)
            }
        }
        if (clean.isEmpty()) return ByteArray(0)
        // Support URL-safe variants too
        val normalized = clean.replace('-', '+').replace('_', '/')
        val padded = when (normalized.length % 4) {
            0 -> normalized
            2 -> "$normalized=="
            3 -> "$normalized="
            else -> return null
        }

        val out = ArrayList<Byte>((padded.length / 4) * 3)
        var i = 0
        while (i < padded.length) {
            val c0 = padded[i]
            val c1 = padded[i + 1]
            val c2 = padded[i + 2]
            val c3 = padded[i + 3]

            if (c0.code >= 128 || c1.code >= 128) return null
            val v0 = decodeTable[c0.code]
            val v1 = decodeTable[c1.code]
            if (v0 < 0 || v1 < 0) return null

            val v2 = if (c2 == '=') -2 else if (c2.code < 128) decodeTable[c2.code] else -1
            val v3 = if (c3 == '=') -2 else if (c3.code < 128) decodeTable[c3.code] else -1
            if (v2 == -1 || v3 == -1) return null

            out.add(((v0 shl 2) or (v1 shr 4)).toByte())
            if (v2 != -2) {
                out.add((((v1 and 0x0F) shl 4) or (v2 shr 2)).toByte())
                if (v3 != -2) {
                    out.add((((v2 and 0x03) shl 6) or v3).toByte())
                }
            }
            i += 4
        }
        return out.toByteArray()
    }

    internal fun encodeBase64(bytes: ByteArray): String {
        val sb = StringBuilder(((bytes.size + 2) / 3) * 4)
        var i = 0
        while (i < bytes.size) {
            val b0 = bytes[i].toInt() and 0xFF
            val hasB1 = i + 1 < bytes.size
            val hasB2 = i + 2 < bytes.size
            val b1 = if (hasB1) bytes[i + 1].toInt() and 0xFF else 0
            val b2 = if (hasB2) bytes[i + 2].toInt() and 0xFF else 0

            sb.append(B64_ALPHABET[b0 shr 2])
            sb.append(B64_ALPHABET[((b0 and 0x03) shl 4) or (b1 shr 4)])
            sb.append(if (hasB1) B64_ALPHABET[((b1 and 0x0F) shl 2) or (b2 shr 6)] else '=')
            sb.append(if (hasB2) B64_ALPHABET[b2 and 0x3F] else '=')
            i += 3
        }
        return sb.toString()
    }
}
