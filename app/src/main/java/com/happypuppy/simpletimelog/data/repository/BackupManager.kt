package com.happypuppy.simpletimelog.data.repository

import com.happypuppy.simpletimelog.data.entity.TimestampRecordEntity
import com.happypuppy.simpletimelog.data.entity.TrackerEntity
import com.happypuppy.simpletimelog.domain.model.TrackerMode
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.io.InputStream
import java.time.Instant
import java.time.format.DateTimeFormatter

data class BackupTrackerRecord(
    val name: String,
    val emoji: String?,
    val colorHex: String?,
    val mode: TrackerMode,
    val isArchived: Boolean,
    val createdAt: Long,
    val sortOrder: Int,
    val isQuickLog: Boolean = false,
    val records: List<BackupTimestampEntry>,
)

data class BackupTimestampEntry(
    val startTimestamp: Long,
    val endTimestamp: Long?,
    val deltaDurationMs: Long?,
    val note: String?,
)

data class ImportSummary(
    val trackersImported: Int,
    val recordsImported: Int,
)

/**
 * Pure offline JSON backup/restore and CSV export serializer for Simple Time Log.
 */
object BackupManager {

    internal const val BACKUP_SCHEMA_VERSION = 1
    internal const val MAX_IMPORT_BYTES = 10 * 1024 * 1024 // 10 MiB
    internal const val MAX_JSON_DEPTH = 32
    private const val MIN_VALID_EPOCH_MS = 0L // 1970-01-01T00:00:00Z
    private const val MAX_VALID_EPOCH_MS = 4_133_980_799_000L // 2100-12-31T23:59:59Z
    private const val MAX_TRACKER_NAME_LEN = 120
    private const val MAX_EMOJI_LEN = 16
    private const val MAX_NOTE_LEN = 2_000
    private const val MAX_COLOR_HEX_LEN = 16
    private val VALID_OPAQUE_COLOR_HEX = Regex("^#([0-9A-Fa-f]{6}|[Ff]{2}[0-9A-Fa-f]{6})$")

    /**
     * Reads UTF-8 text from [input] up to [maxBytes], throwing [IOException] if exceeded.
     */
    fun readBoundedUtf8(input: InputStream, maxBytes: Int = MAX_IMPORT_BYTES): String {
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8_192)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            total += read
            if (total > maxBytes) {
                throw IOException("Backup file exceeds maximum supported size ($maxBytes bytes)")
            }
            out.write(buffer, 0, read)
        }
        return out.toString(Charsets.UTF_8.name())
    }

    fun exportToJson(
        trackers: List<TrackerEntity>,
        records: List<TimestampRecordEntity>,
    ): String {
        val recordsByTracker = records.groupBy { it.trackerId }
        val trackersArray = JSONArray()
        trackers.forEach { tracker ->
            val trackerJson = JSONObject().apply {
                put("name", tracker.name)
                if (tracker.emoji != null) put("emoji", tracker.emoji)
                if (tracker.colorHex != null) put("colorHex", tracker.colorHex)
                put("mode", parseTrackerMode(tracker.mode).name)
                put("isArchived", tracker.isArchived)
                put("createdAt", tracker.createdAt)
                put("sortOrder", tracker.sortOrder)
                if (tracker.isQuickLog) put("isQuickLog", true)
                val recArray = JSONArray()
                recordsByTracker[tracker.id].orEmpty().forEach { rec ->
                    val recJson = JSONObject().apply {
                        put("startTimestamp", rec.startTimestamp)
                        if (rec.endTimestamp != null) put("endTimestamp", rec.endTimestamp)
                        if (rec.deltaDurationMs != null) put("deltaDurationMs", rec.deltaDurationMs)
                        if (!rec.note.isNullOrBlank()) put("note", rec.note)
                    }
                    recArray.put(recJson)
                }
                put("records", recArray)
            }
            trackersArray.put(trackerJson)
        }

        val root = JSONObject().apply {
            put("app", "SimpleTimeLog")
            put("schemaVersion", BACKUP_SCHEMA_VERSION)
            put("exportedAt", System.currentTimeMillis())
            put("trackers", trackersArray)
        }
        return root.toString(2)
    }

    fun parseJson(raw: String): List<BackupTrackerRecord> {
        validateJsonDepth(raw, MAX_JSON_DEPTH)
        val root = JSONObject(raw)
        if (root.has("schemaVersion") && !root.isNull("schemaVersion")) {
            val version = root.getInt("schemaVersion")
            if (version < 1 || version > BACKUP_SCHEMA_VERSION) {
                throw IllegalArgumentException("Unsupported backup schemaVersion: $version")
            }
        }
        val trackersArray = root.getJSONArray("trackers")
        val result = mutableListOf<BackupTrackerRecord>()
        for (i in 0 until trackersArray.length()) {
            val obj = trackersArray.getJSONObject(i)
            val name = if (obj.has("name") && !obj.isNull("name")) {
                obj.optString("name", "").trim().take(MAX_TRACKER_NAME_LEN)
            } else {
                ""
            }
            if (name.isEmpty()) continue
            val emoji = if (obj.has("emoji") && !obj.isNull("emoji")) {
                obj.getString("emoji").trim().take(MAX_EMOJI_LEN).ifBlank { null }
            } else {
                null
            }
            val colorHex = if (obj.has("colorHex") && !obj.isNull("colorHex")) {
                obj.getString("colorHex")
                    .trim()
                    .take(MAX_COLOR_HEX_LEN)
                    .takeIf { VALID_OPAQUE_COLOR_HEX.matches(it) }
            } else {
                null
            }
            val mode = parseTrackerMode(obj.optString("mode", TrackerMode.SPAN.name))
            val isArchived = obj.optBoolean("isArchived", false)
            val rawCreatedAt = obj.optLong("createdAt", System.currentTimeMillis())
            val createdAt = rawCreatedAt.coerceIn(MIN_VALID_EPOCH_MS, MAX_VALID_EPOCH_MS)
            val sortOrder = obj.optInt("sortOrder", i)
            val isQuickLog = obj.optBoolean("isQuickLog", false)
            val recordsArray = obj.optJSONArray("records") ?: JSONArray()
            val records = mutableListOf<BackupTimestampEntry>()
            for (j in 0 until recordsArray.length()) {
                val r = recordsArray.getJSONObject(j)
                if (!r.has("startTimestamp") || r.isNull("startTimestamp")) continue
                val start = r.getLong("startTimestamp")
                if (start !in MIN_VALID_EPOCH_MS..MAX_VALID_EPOCH_MS) continue
                val end = if (r.has("endTimestamp") && !r.isNull("endTimestamp")) {
                    r.getLong("endTimestamp")
                } else {
                    null
                }
                if (end != null && (end !in MIN_VALID_EPOCH_MS..MAX_VALID_EPOCH_MS || end < start)) {
                    continue
                }
                val delta = if (end != null) {
                    (end - start).coerceAtLeast(0L)
                } else {
                    null
                }
                val note = if (r.has("note") && !r.isNull("note")) {
                    r.getString("note").trim().take(MAX_NOTE_LEN).ifBlank { null }
                } else {
                    null
                }
                records.add(BackupTimestampEntry(start, end, delta, note))
            }
            result.add(
                BackupTrackerRecord(
                    name = name,
                    emoji = emoji,
                    colorHex = colorHex,
                    mode = mode,
                    isArchived = isArchived,
                    createdAt = createdAt,
                    sortOrder = sortOrder,
                    isQuickLog = isQuickLog,
                    records = records,
                ),
            )
        }
        return result
    }

    fun exportToCsv(
        trackers: List<TrackerEntity>,
        records: List<TimestampRecordEntity>,
    ): String {
        val trackerMap = trackers.associateBy { it.id }
        val sb = StringBuilder()
        sb.appendLine("tracker_name,tracker_mode,start_iso,end_iso,duration_ms,note")
        records.forEach { rec ->
            val tracker = trackerMap[rec.trackerId]
            val name = tracker?.name ?: "Unknown"
            val mode = parseTrackerMode(tracker?.mode).name
            val startIso = DateTimeFormatter.ISO_INSTANT.format(Instant.ofEpochMilli(rec.startTimestamp))
            val endIso = rec.endTimestamp?.let {
                DateTimeFormatter.ISO_INSTANT.format(Instant.ofEpochMilli(it))
            } ?: ""
            val durationMs = rec.deltaDurationMs?.toString() ?: ""
            val note = rec.note ?: ""
            sb.append(csvEscape(name, neutralizeFormula = true)).append(',')
                .append(csvEscape(mode)).append(',')
                .append(csvEscape(startIso)).append(',')
                .append(csvEscape(endIso)).append(',')
                .append(csvEscape(durationMs)).append(',')
                .appendLine(csvEscape(note, neutralizeFormula = true))
        }
        return sb.toString()
    }

    internal fun csvEscape(value: String, neutralizeFormula: Boolean = false): String {
        val safe = if (neutralizeFormula && isSpreadsheetFormulaTrigger(value)) {
            "'$value"
        } else {
            value
        }
        val needsQuoting = safe.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (needsQuoting) {
            "\"${safe.replace("\"", "\"\"")}\""
        } else {
            safe
        }
    }

    private fun validateJsonDepth(raw: String, maxDepth: Int = MAX_JSON_DEPTH) {
        var depth = 0
        var inString = false
        var escaped = false
        for (ch in raw) {
            if (inString) {
                if (escaped) {
                    escaped = false
                } else if (ch == '\\') {
                    escaped = true
                } else if (ch == '"') {
                    inString = false
                }
            } else {
                when (ch) {
                    '"' -> inString = true
                    '{', '[' -> {
                        depth++
                        if (depth > maxDepth) {
                            throw IllegalArgumentException(
                                "Backup JSON nesting depth exceeds maximum ($maxDepth)",
                            )
                        }
                    }
                    '}', ']' -> {
                        if (depth > 0) depth--
                    }
                }
            }
        }
    }

    private fun isSpreadsheetFormulaTrigger(value: String): Boolean {
        if (value.isEmpty()) return false
        val first = value.first()
        if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r') {
            return true
        }
        val trimmedFirst = value.trimStart().firstOrNull() ?: return false
        return trimmedFirst == '=' || trimmedFirst == '+' || trimmedFirst == '-' || trimmedFirst == '@'
    }
}
