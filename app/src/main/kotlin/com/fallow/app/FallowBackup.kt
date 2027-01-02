package com.fallow.app

data class BackupFast(
    val startedAt: Long,
    val endedAt: Long?,
    val goalMillis: Long,
    val mood: FastMood?,
    val note: String?,
    val dry: List<DryInterval>,
)

data class BackupWeight(
    val at: Long,
    val grams: Int,
)

data class BackupPrefs(
    val unit: WeightUnit,
    val theme: ThemeMode,
    val palette: ColorPalette,
    val clockStyle: ClockStyle,
    val fastGoalMillis: Long,
    val weightGoalGrams: Int,
    val hypercarnivore: HypercarnivoreConfig = HypercarnivoreConfig(),
)

data class BackupPayload(
    val version: Int = 1,
    val exportedAt: Long,
    val fasts: List<BackupFast>,
    val weights: List<BackupWeight>,
    val prefs: BackupPrefs?,
    val carnivoreDays: List<CarnivoreCheckIn> = emptyList(),
)

/**
 * Pure-Kotlin offline JSON serializer & parser for local backup/restore.
 * Zero network dependencies and testable directly on the JVM.
 */
object FallowBackup {
    fun encode(payload: BackupPayload): String {
        val sb = StringBuilder(1024)
        sb.append("{\n")
        sb.append("  \"app\": \"fallow\",\n")
        sb.append("  \"version\": ").append(payload.version).append(",\n")
        sb.append("  \"exportedAt\": ").append(payload.exportedAt).append(",\n")
        if (payload.prefs != null) {
            sb.append("  \"prefs\": {\n")
            sb.append("    \"unit\": ").append(quote(payload.prefs.unit.name)).append(",\n")
            sb.append("    \"theme\": ").append(quote(payload.prefs.theme.name)).append(",\n")
            sb.append("    \"palette\": ").append(quote(payload.prefs.palette.name)).append(",\n")
            sb.append("    \"clockStyle\": ").append(quote(payload.prefs.clockStyle.name)).append(",\n")
            sb.append("    \"fastGoalMillis\": ").append(payload.prefs.fastGoalMillis).append(",\n")
            sb.append("    \"weightGoalGrams\": ").append(payload.prefs.weightGoalGrams).append(",\n")
            val hc = payload.prefs.hypercarnivore
            sb.append("    \"hypercarnivore\": {\n")
            sb.append("      \"enabled\": ").append(hc.enabled).append(",\n")
            sb.append("      \"schedule\": ").append(quote(hc.schedule.name)).append(",\n")
            sb.append("      \"startedAt\": ").append(hc.startedAt).append(",\n")
            sb.append("      \"targetWeeks\": ").append(hc.targetWeeks).append("\n")
            sb.append("    }\n")
            sb.append("  },\n")
        }
        sb.append("  \"fasts\": [")
        payload.fasts.forEachIndexed { idx, f ->
            if (idx > 0) sb.append(',')
            sb.append("\n    {")
            sb.append("\"startedAt\":").append(f.startedAt)
            sb.append(",\"endedAt\":").append(f.endedAt ?: "null")
            sb.append(",\"goalMillis\":").append(f.goalMillis)
            sb.append(",\"mood\":").append(f.mood?.level ?: "null")
            sb.append(",\"note\":").append(if (f.note == null) "null" else quote(f.note))
            sb.append(",\"dry\":[")
            f.dry.forEachIndexed { dIdx, d ->
                if (dIdx > 0) sb.append(',')
                sb.append("{\"startedAt\":").append(d.startedAt)
                sb.append(",\"endedAt\":").append(d.endedAt ?: "null").append('}')
            }
            sb.append("]}")
        }
        if (payload.fasts.isNotEmpty()) sb.append("\n  ")
        sb.append("],\n")
        sb.append("  \"weights\": [")
        payload.weights.forEachIndexed { idx, w ->
            if (idx > 0) sb.append(',')
            sb.append("\n    {\"at\":").append(w.at).append(",\"grams\":").append(w.grams).append('}')
        }
        if (payload.weights.isNotEmpty()) sb.append("\n  ")
        sb.append("],\n")
        sb.append("  \"carnivoreDays\": [")
        payload.carnivoreDays.forEachIndexed { idx, c ->
            if (idx > 0) sb.append(',')
            sb.append("\n    {\"day\":").append(quote(c.day)).append(",\"strict\":").append(c.strict).append('}')
        }
        if (payload.carnivoreDays.isNotEmpty()) sb.append("\n  ")
        sb.append("]\n}\n")
        return sb.toString()
    }

    fun decode(json: String): BackupPayload? {
        return try {
            val root = JsonParser(json).parseValue() as? Map<*, *> ?: return null
            if (root["app"] != "fallow") return null
            val version = (root["version"] as? Number)?.toInt() ?: return null
            val exportedAt = (root["exportedAt"] as? Number)?.toLong() ?: 0L
            val prefsMap = root["prefs"] as? Map<*, *>
            val prefs = if (prefsMap != null) {
                val hcMap = prefsMap["hypercarnivore"] as? Map<*, *>
                val hc = if (hcMap != null) {
                    HypercarnivoreConfig(
                        enabled = (hcMap["enabled"] as? Boolean) ?: false,
                        schedule = enumOrDefault(
                            hcMap["schedule"] as? String,
                            HypercarnivoreSchedule.ThreePerWeek,
                        ),
                        startedAt = ((hcMap["startedAt"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
                        targetWeeks = HypercarnivoreConfig.sanitizeTargetWeeks(
                            (hcMap["targetWeeks"] as? Number)?.toInt() ?: 4,
                        ),
                    )
                } else {
                    HypercarnivoreConfig()
                }
                BackupPrefs(
                    unit = enumOrDefault(prefsMap["unit"] as? String, WeightUnit.Metric),
                    theme = enumOrDefault(prefsMap["theme"] as? String, ThemeMode.System),
                    palette = enumOrDefault(prefsMap["palette"] as? String, ColorPalette.Editorial),
                    clockStyle = enumOrDefault(prefsMap["clockStyle"] as? String, ClockStyle.Ring),
                    fastGoalMillis = FastPresets.sanitize((prefsMap["fastGoalMillis"] as? Number)?.toLong() ?: 0L),
                    weightGoalGrams = ((prefsMap["weightGoalGrams"] as? Number)?.toInt() ?: 0)
                        .let { if (it in 20_000..400_000) it else 0 },
                    hypercarnivore = hc,
                )
            } else {
                null
            }
            val fastList = (root["fasts"] as? List<*>) ?: emptyList<Any>()
            val fasts = fastList.mapNotNull { item ->
                val map = item as? Map<*, *> ?: return@mapNotNull null
                val startedAt = (map["startedAt"] as? Number)?.toLong() ?: return@mapNotNull null
                val endedAt = (map["endedAt"] as? Number)?.toLong()
                val goalMillis = FastPresets.sanitize((map["goalMillis"] as? Number)?.toLong() ?: 0L)
                val mood = FastMood.fromLevel((map["mood"] as? Number)?.toInt())
                val note = map["note"] as? String
                val dryRaw = (map["dry"] as? List<*>) ?: emptyList<Any>()
                val dry = dryRaw.mapNotNull { dItem ->
                    val dMap = dItem as? Map<*, *> ?: return@mapNotNull null
                    val ds = (dMap["startedAt"] as? Number)?.toLong() ?: return@mapNotNull null
                    val de = (dMap["endedAt"] as? Number)?.toLong()
                    DryInterval(ds, de)
                }
                BackupFast(startedAt, endedAt, goalMillis, mood, note, dry)
            }
            val weightList = (root["weights"] as? List<*>) ?: emptyList<Any>()
            val weights = weightList.mapNotNull { item ->
                val map = item as? Map<*, *> ?: return@mapNotNull null
                val at = (map["at"] as? Number)?.toLong() ?: return@mapNotNull null
                val grams = (map["grams"] as? Number)?.toInt() ?: return@mapNotNull null
                if (grams !in 20_000..400_000) return@mapNotNull null
                BackupWeight(at, grams)
            }
            val carnivoreRaw = (root["carnivoreDays"] as? List<*>) ?: emptyList<Any>()
            val carnivoreDays = carnivoreRaw.mapNotNull { item ->
                val map = item as? Map<*, *> ?: return@mapNotNull null
                val day = map["day"] as? String ?: return@mapNotNull null
                if (HypercarnivoreMath.parseDayKey(day) == null) return@mapNotNull null
                val strict = map["strict"] as? Boolean ?: return@mapNotNull null
                CarnivoreCheckIn(day = day, strict = strict)
            }
            BackupPayload(version, exportedAt, fasts, weights, prefs, carnivoreDays)
        } catch (_: Exception) {
            null
        }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String?, fallback: T): T {
        if (name == null) return fallback
        return enumValues<T>().firstOrNull { it.name == name } ?: fallback
    }

    private fun quote(value: String): String {
        val out = StringBuilder(value.length + 2)
        out.append('"')
        for (ch in value) {
            when (ch) {
                '"' -> out.append("\\\"")
                '\\' -> out.append("\\\\")
                '\n' -> out.append("\\n")
                '\r' -> out.append("\\r")
                '\t' -> out.append("\\t")
                '\b' -> out.append("\\b")
                '\u000C' -> out.append("\\f")
                else -> if (ch.code < 0x20) {
                    out.append("\\u%04x".format(ch.code))
                } else {
                    out.append(ch)
                }
            }
        }
        out.append('"')
        return out.toString()
    }

    private class JsonParser(private val src: String) {
        private var pos = 0

        fun parseValue(): Any? {
            skipWhitespace()
            if (pos >= src.length) error("Unexpected EOF")
            return when (src[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> consume("true", true)
                'f' -> consume("false", false)
                'n' -> consume("null", null)
                '-', in '0'..'9' -> parseNumber()
                else -> error("Unexpected char ${src[pos]} at $pos")
            }
        }

        private fun parseObject(): Map<String, Any?> {
            expect('{')
            val map = LinkedHashMap<String, Any?>()
            skipWhitespace()
            if (peek('}')) {
                pos++
                return map
            }
            while (true) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                expect(':')
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                when {
                    peek(',') -> pos++
                    peek('}') -> {
                        pos++
                        return map
                    }
                    else -> error("Expected , or } at $pos")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            expect('[')
            val list = ArrayList<Any?>()
            skipWhitespace()
            if (peek(']')) {
                pos++
                return list
            }
            while (true) {
                list.add(parseValue())
                skipWhitespace()
                when {
                    peek(',') -> pos++
                    peek(']') -> {
                        pos++
                        return list
                    }
                    else -> error("Expected , or ] at $pos")
                }
            }
        }

        private fun parseString(): String {
            expect('"')
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= src.length) error("Unterminated escape")
                        when (val esc = src[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                val hex = src.substring(pos, pos + 4)
                                pos += 4
                                sb.append(hex.toInt(16).toChar())
                            }
                            else -> error("Invalid escape \\$esc")
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            error("Unterminated string")
        }

        private fun parseNumber(): Number {
            val start = pos
            if (peek('-')) pos++
            while (pos < src.length && src[pos].isDigit()) pos++
            var isFloat = false
            if (peek('.')) {
                isFloat = true
                pos++
                while (pos < src.length && src[pos].isDigit()) pos++
            }
            if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
                isFloat = true
                pos++
                if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
                while (pos < src.length && src[pos].isDigit()) pos++
            }
            val raw = src.substring(start, pos)
            return if (isFloat) raw.toDouble() else raw.toLong()
        }

        private fun <T> consume(literal: String, result: T): T {
            if (!src.startsWith(literal, pos)) error("Expected $literal at $pos")
            pos += literal.length
            return result
        }

        private fun expect(ch: Char) {
            if (pos >= src.length || src[pos] != ch) error("Expected $ch at $pos")
            pos++
        }

        private fun peek(ch: Char): Boolean = pos < src.length && src[pos] == ch

        private fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }
    }
}
