package com.mayank.studyflow.data

import androidx.compose.runtime.Immutable
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Local time-of-day productivity slots aligned to StudyFlow Insights buckets.
 */
enum class StudyTimeSlot(
    val key: String,
    val label: String,
    val subLabel: String
) {
    MORNING("morning", "Morning", "5–11 AM"),
    AFTERNOON("afternoon", "Afternoon", "12–4 PM"),
    EVENING("evening", "Evening", "5–8 PM"),
    NIGHT("night", "Night", "9 PM–4 AM");

    companion object {
        fun forHour(hourOfDay: Int): StudyTimeSlot = when (hourOfDay.coerceIn(0, 23)) {
            in 5..11 -> MORNING
            in 12..16 -> AFTERNOON
            in 17..20 -> EVENING
            else -> NIGHT
        }

        fun fromKey(raw: String?): StudyTimeSlot? =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) }
    }
}

/**
 * One calendar-day slice of a study session produced by [splitSessionByMidnight].
 */
@Immutable
data class SplitSessionSegment(
    val dayKey: String,
    val date: LocalDate,
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val durationMillis: Long,
    val durationMinutes: Int,
    val hourOfDay: Int,
    val slotBreakdown: Map<StudyTimeSlot, Int>
)

/**
 * Timezone- and DST-safe midnight-crossing session splitter using `java.time`.
 *
 * Guarantees:
 * - Splits `[startTimeMillis, endTimeMillis]` at every local `00:00:00` day boundary.
 * - Handles multi-day sessions, DST spring-forward/fall-back days, and very short sessions safely.
 * - Uses largest-remainder rounding so segment minutes always sum exactly to the session's total whole minutes.
 * - Splits time-of-day productivity slots (Morning / Afternoon / Evening / Night) along the exact same
 *   local day and slot boundaries so `sum(slotBreakdown.values) == durationMinutes`.
 */
object SessionTimeSplitter {

    val DAY_KEY_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US)

    /**
     * Splits `[startTimeMillis, endTimeMillis]` across local calendar midnights.
     * Example: 11:00 PM – 2:00 AM yields Day 1 = 60m (NIGHT: 60) and Day 2 = 120m (NIGHT: 120).
     */
    fun splitSessionByMidnight(
        startTimeMillis: Long,
        endTimeMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<SplitSessionSegment> {
        if (endTimeMillis <= startTimeMillis) return emptyList()

        data class RawDaySlice(
            val date: LocalDate,
            val startMs: Long,
            val endMs: Long,
            val durationMs: Long,
            val hourOfDay: Int
        )

        val rawSlices = mutableListOf<RawDaySlice>()
        var cursorMs = startTimeMillis
        var safetySteps = 0

        while (cursorMs < endTimeMillis && safetySteps < 400) {
            safetySteps++
            val cursorZdt = Instant.ofEpochMilli(cursorMs).atZone(zoneId)
            val date = cursorZdt.toLocalDate()
            val nextMidnightMs = date.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
            // Guard against unexpected clock/zone anomalies causing non-advancing boundaries.
            val boundaryMs = if (nextMidnightMs > cursorMs) {
                minOf(nextMidnightMs, endTimeMillis)
            } else {
                endTimeMillis
            }
            val sliceDurationMs = (boundaryMs - cursorMs).coerceAtLeast(0L)
            if (sliceDurationMs > 0L) {
                rawSlices.add(
                    RawDaySlice(
                        date = date,
                        startMs = cursorMs,
                        endMs = boundaryMs,
                        durationMs = sliceDurationMs,
                        hourOfDay = cursorZdt.hour.coerceIn(0, 23)
                    )
                )
            }
            cursorMs = boundaryMs
        }

        if (rawSlices.isEmpty()) return emptyList()

        val totalMs = endTimeMillis - startTimeMillis
        val totalWholeMinutes = (totalMs / 60_000L).toInt().coerceAtLeast(0)

        // Distribute totalWholeMinutes across days using largest-remainder method so sums stay exact.
        val allocatedDayMinutes = if (totalWholeMinutes <= 0) {
            IntArray(rawSlices.size)
        } else {
            allocateByLargestRemainder(
                durationsMs = rawSlices.map { it.durationMs },
                totalUnits = totalWholeMinutes
            )
        }

        return rawSlices.mapIndexed { idx, slice ->
            val segMinutes = allocatedDayMinutes[idx]
            val slotMap = splitDaySliceByTimeSlots(
                startTimeMillis = slice.startMs,
                endTimeMillis = slice.endMs,
                targetMinutes = segMinutes,
                zoneId = zoneId
            )
            SplitSessionSegment(
                dayKey = slice.date.format(DAY_KEY_FORMATTER),
                date = slice.date,
                startTimeMillis = slice.startMs,
                endTimeMillis = slice.endMs,
                durationMillis = slice.durationMs,
                durationMinutes = segMinutes,
                hourOfDay = slice.hourOfDay,
                slotBreakdown = slotMap
            )
        }
    }

    /**
     * Convenience wrapper that preserves an exact caller-provided minute count (e.g., a 25m Pomodoro)
     * while anchoring its end time at [endTimeMillis].
     */
    fun splitDurationEndingAt(
        durationMinutes: Int,
        endTimeMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<SplitSessionSegment> {
        val safeMins = durationMinutes.coerceAtLeast(0)
        if (safeMins <= 0) return emptyList()
        val startMs = (endTimeMillis - safeMins * 60_000L).coerceAtLeast(0L)
        return splitSessionByMidnight(startMs, endTimeMillis, zoneId)
    }

    /**
     * Splits a single-day interval `[startTimeMillis, endTimeMillis]` into StudyTimeSlot buckets:
     * - 00:00–05:00 -> NIGHT
     * - 05:00–12:00 -> MORNING
     * - 12:00–17:00 -> AFTERNOON
     * - 17:00–21:00 -> EVENING
     * - 21:00–24:00 -> NIGHT
     */
    fun splitDaySliceByTimeSlots(
        startTimeMillis: Long,
        endTimeMillis: Long,
        targetMinutes: Int,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Map<StudyTimeSlot, Int> {
        if (endTimeMillis <= startTimeMillis || targetMinutes <= 0) return emptyMap()

        val rawSlots = mutableListOf<Pair<StudyTimeSlot, Long>>()
        var cursorMs = startTimeMillis
        var safetySteps = 0

        while (cursorMs < endTimeMillis && safetySteps < 24) {
            safetySteps++
            val zdt: ZonedDateTime = Instant.ofEpochMilli(cursorMs).atZone(zoneId)
            val date = zdt.toLocalDate()
            val slot = StudyTimeSlot.forHour(zdt.hour)
            val nextBoundaryHour = when (zdt.hour) {
                in 0..4 -> 5
                in 5..11 -> 12
                in 12..16 -> 17
                in 17..20 -> 21
                else -> 24
            }
            val boundaryMs = if (nextBoundaryHour == 24) {
                date.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
            } else {
                date.atTime(nextBoundaryHour, 0).atZone(zoneId).toInstant().toEpochMilli()
            }
            val stepEndMs = if (boundaryMs > cursorMs) {
                minOf(boundaryMs, endTimeMillis)
            } else {
                endTimeMillis
            }
            val durMs = (stepEndMs - cursorMs).coerceAtLeast(0L)
            if (durMs > 0L) {
                rawSlots.add(slot to durMs)
            }
            cursorMs = stepEndMs
        }

        if (rawSlots.isEmpty()) return emptyMap()

        val allocated = allocateByLargestRemainder(
            durationsMs = rawSlots.map { it.second },
            totalUnits = targetMinutes
        )
        val merged = linkedMapOf<StudyTimeSlot, Int>()
        rawSlots.forEachIndexed { idx, (slot, _) ->
            val mins = allocated[idx]
            if (mins > 0) {
                merged[slot] = (merged[slot] ?: 0) + mins
            }
        }
        return merged
    }

    /**
     * Exact largest-remainder apportionment so rounded integer minutes sum to [totalUnits].
     */
    private fun allocateByLargestRemainder(durationsMs: List<Long>, totalUnits: Int): IntArray {
        val result = IntArray(durationsMs.size)
        if (durationsMs.isEmpty() || totalUnits <= 0) return result
        val totalMs = durationsMs.sum().coerceAtLeast(1L)

        var assignedSum = 0
        val remainders = DoubleArray(durationsMs.size)
        for (i in durationsMs.indices) {
            val exact = (durationsMs[i].toDouble() * totalUnits.toDouble()) / totalMs.toDouble()
            val whole = kotlin.math.floor(exact).toInt()
            result[i] = whole
            remainders[i] = exact - whole
            assignedSum += whole
        }

        var remaining = (totalUnits - assignedSum).coerceAtLeast(0)
        if (remaining > 0) {
            val order = durationsMs.indices.sortedWith(
                compareByDescending<Int> { remainders[it] }
                    .thenByDescending { durationsMs[it] }
            )
            var idx = 0
            while (remaining > 0 && order.isNotEmpty()) {
                result[order[idx % order.size]]++
                remaining--
                idx++
            }
        }
        return result
    }

    fun formatLocalDayKey(epochMs: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(epochMs).atZone(zoneId).toLocalDate().format(DAY_KEY_FORMATTER)

    fun currentLocalDate(zoneId: ZoneId = ZoneId.systemDefault()): LocalDate =
        LocalDate.now(zoneId)

    fun parseLocalDateOrNull(dayKey: String?): LocalDate? {
        if (dayKey.isNullOrBlank()) return null
        return try {
            LocalDate.parse(dayKey.trim(), DAY_KEY_FORMATTER)
        } catch (_: Throwable) {
            null
        }
    }
}

/**
 * Convenience top-level function matching the requested API signature.
 */
fun splitSessionByMidnight(
    startTimeMillis: Long,
    endTimeMillis: Long,
    zoneId: ZoneId = ZoneId.systemDefault()
): List<SplitSessionSegment> = SessionTimeSplitter.splitSessionByMidnight(startTimeMillis, endTimeMillis, zoneId)
