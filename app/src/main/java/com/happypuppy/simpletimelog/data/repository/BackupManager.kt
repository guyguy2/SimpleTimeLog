package com.happypuppy.simpletimelog.data.repository

import com.happypuppy.simpletimelog.data.entity.TimestampRecordEntity
import com.happypuppy.simpletimelog.data.entity.TrackerEntity
import com.happypuppy.simpletimelog.domain.model.TrackerMode
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneOffset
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
 * Pure offline JSON and RFC 4180 CSV serializer/deserializer for Simple Time Log.
 */
object BackupManager {

    private const val BACKUP_SCHEMA_VERSION = 1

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
        val root = JSONObject(raw)
        val trackersArray = root.getJSONArray("trackers")
        val result = mutableListOf<BackupTrackerRecord>()
        for (i in 0 until trackersArray.length()) {
            val obj = trackersArray.getJSONObject(i)
            val name = obj.optString("name", "").trim()
            if (name.isEmpty()) continue
            val emoji = if (obj.has("emoji") && !obj.isNull("emoji")) obj.getString("emoji").ifBlank { null } else null
            val colorHex = if (obj.has("colorHex") && !obj.isNull("colorHex")) obj.getString("colorHex").ifBlank { null } else null
            val mode = parseTrackerMode(obj.optString("mode", TrackerMode.SPAN.name))
            val isArchived = obj.optBoolean("isArchived", false)
            val createdAt = obj.optLong("createdAt", System.currentTimeMillis())
            val sortOrder = obj.optInt("sortOrder", i)
            val isQuickLog = obj.optBoolean("isQuickLog", false)
            val recordsArray = obj.optJSONArray("records") ?: JSONArray()
            val records = mutableListOf<BackupTimestampEntry>()
            for (j in 0 until recordsArray.length()) {
                val r = recordsArray.getJSONObject(j)
                if (!r.has("startTimestamp")) continue
                val start = r.getLong("startTimestamp")
                val end = if (r.has("endTimestamp") && !r.isNull("endTimestamp")) r.getLong("endTimestamp") else null
                if (end != null && end < start) continue
                val rawDelta = if (r.has("deltaDurationMs") && !r.isNull("deltaDurationMs")) {
                    r.getLong("deltaDurationMs")
                } else {
                    null
                }
                val delta = if (end != null) {
                    rawDelta?.takeIf { it >= 0L } ?: (end - start).coerceAtLeast(0L)
                } else {
                    null
                }
                val note = if (r.has("note") && !r.isNull("note")) r.getString("note").ifBlank { null } else null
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
            sb.append(csvEscape(name)).append(',')
                .append(csvEscape(mode)).append(',')
                .append(csvEscape(startIso)).append(',')
                .append(csvEscape(endIso)).append(',')
                .append(csvEscape(durationMs)).append(',')
                .appendLine(csvEscape(note))
        }
        return sb.toString()
    }

    fun parseCsv(raw: String): List<BackupTrackerRecord> {
        val rows = parseCsvRows(raw)
        if (rows.isEmpty()) return emptyList()
        val firstRow = rows.first().map { it.trim().lowercase() }
        val hasHeader = firstRow.firstOrNull() == "tracker_name"
        val dataRows = if (hasHeader) rows.drop(1) else rows

        val grouped = linkedMapOf<String, Pair<TrackerMode, MutableList<BackupTimestampEntry>>>()
        for (cols in dataRows) {
            if (cols.size < 3) continue
            val name = cols[0].trim()
            if (name.isEmpty()) continue
            val mode = parseTrackerMode(cols.getOrNull(1)?.trim())
            val startMs = parseTimestampFlexible(cols.getOrNull(2)?.trim()) ?: continue
            val endMs = parseTimestampFlexible(cols.getOrNull(3)?.trim())
            if (endMs != null && endMs < startMs) continue
            val rawDelta = cols.getOrNull(4)?.trim()?.toLongOrNull()
            val deltaMs = if (endMs != null) {
                rawDelta?.takeIf { it >= 0L } ?: (endMs - startMs).coerceAtLeast(0L)
            } else {
                null
            }
            val note = cols.getOrNull(5)?.ifBlank { null }

            val entry = grouped.getOrPut(name) { mode to mutableListOf() }
            entry.second.add(BackupTimestampEntry(startMs, endMs, deltaMs, note))
        }

        val now = System.currentTimeMillis()
        return grouped.entries.mapIndexed { idx, (name, pair) ->
            BackupTrackerRecord(
                name = name,
                emoji = null,
                colorHex = null,
                mode = pair.first,
                isArchived = false,
                createdAt = now,
                sortOrder = idx,
                records = pair.second,
            )
        }
    }

    private fun parseTimestampFlexible(raw: String?): Long? {
        if (raw.isNullOrBlank()) return null
        raw.toLongOrNull()?.let { return it }
        return try {
            Instant.parse(raw).toEpochMilli()
        } catch (_: Exception) {
            try {
                java.time.LocalDateTime.parse(raw).toInstant(ZoneOffset.UTC).toEpochMilli()
            } catch (_: Exception) {
                null
            }
        }
    }

    internal fun csvEscape(value: String): String {
        val needsQuoting = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (needsQuoting) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    internal fun parseCsvRows(input: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < input.length) {
            val c = input[i]
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < input.length && input[i + 1] == '"') {
                        field.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    field.append(c)
                }
            } else {
                when (c) {
                    '"' -> inQuotes = true
                    ',' -> {
                        currentRow.add(field.toString())
                        field.clear()
                    }
                    '\r' -> {
                        if (i + 1 < input.length && input[i + 1] == '\n') i++
                        currentRow.add(field.toString())
                        field.clear()
                        if (currentRow.any { it.isNotBlank() }) rows.add(currentRow.toList())
                        currentRow.clear()
                    }
                    '\n' -> {
                        currentRow.add(field.toString())
                        field.clear()
                        if (currentRow.any { it.isNotBlank() }) rows.add(currentRow.toList())
                        currentRow.clear()
                    }
                    else -> field.append(c)
                }
            }
            i++
        }
        if (field.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(field.toString())
            if (currentRow.any { it.isNotBlank() }) rows.add(currentRow.toList())
        }
        return rows
    }
}
