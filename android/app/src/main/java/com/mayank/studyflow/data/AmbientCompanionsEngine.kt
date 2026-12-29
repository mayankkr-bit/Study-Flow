package com.mayank.studyflow.data

import kotlin.math.abs

/**
 * Pure, deterministic Ambient Focus Companions engine.
 *
 * Guarantees that EVERY device on EVERY server sees the EXACT same companions,
 * exact same statuses (`Focusing · XXm`, `On Break`, `Goal Met`), exact same
 * timer progress, and exact same active count at the exact same UTC second—
 * with ZERO Firestore writes and ZERO per-device randomness.
 */
object AmbientCompanionsEngine {

    private data class CompanionBlueprint(
        val id: String,
        val displayName: String,
        val handle: String,
        val focusBlockMinutes: Int,
        val breakMinutes: Int,
        val dailyGoalMinutes: Int,
        val baseStreakDays: Int,
        val hueIndex: Int
    )

    private val POOL: List<CompanionBlueprint> = listOf(
        CompanionBlueprint("lofi_desk", "Lofi Desk", "lofi_desk", 50, 10, 300, 18, 0),
        CompanionBlueprint("pomodoro_bot", "Pomodoro Bot", "pomodoro_bot", 25, 5, 240, 24, 1),
        CompanionBlueprint("deep_work", "Deep Work Partner", "deep_work", 60, 12, 360, 31, 2),
        CompanionBlueprint("midnight_owl", "Midnight Owl", "midnight_owl", 45, 10, 270, 14, 3),
        CompanionBlueprint("quiet_scholar", "Quiet Scholar", "quiet_scholar", 50, 10, 320, 42, 4),
        CompanionBlueprint("focus_metronome", "Focus Metronome", "metronome", 30, 5, 250, 19, 5),
        CompanionBlueprint("ink_paper", "Ink & Paper", "ink_paper", 40, 8, 280, 11, 6),
        CompanionBlueprint("dawn_reader", "Dawn Reader", "dawn_reader", 45, 9, 300, 27, 7),
        CompanionBlueprint("calm_synth", "Calm Synth", "calm_synth", 35, 7, 240, 16, 0),
        CompanionBlueprint("desk_lamp", "Desk Lamp", "desk_lamp", 50, 10, 300, 22, 1),
        CompanionBlueprint("page_turner", "Page Turner", "page_turner", 25, 5, 210, 9, 2),
        CompanionBlueprint("study_tide", "Study Tide", "study_tide", 55, 10, 330, 29, 3),
        CompanionBlueprint("north_star", "North Star", "north_star", 45, 10, 290, 36, 4),
        CompanionBlueprint("cedar_desk", "Cedar Desk", "cedar_desk", 40, 10, 260, 15, 5),
        CompanionBlueprint("amber_timer", "Amber Timer", "amber_timer", 30, 6, 240, 21, 6),
        CompanionBlueprint("cloud_notes", "Cloud Notes", "cloud_notes", 50, 10, 310, 13, 7)
    )

    private const val MS_PER_MINUTE = 60_000L
    private const val MS_PER_DAY = 86_400_000L

    /**
     * FNV-1a + SplitMix64 avalanche hash so `(roomId, companionId, dayIndex)` yields
     * identical unsigned 64-bit values across JVM / Android / ART runtimes.
     */
    private fun stableHash(seed: String): Long {
        var h = -3750763034362895579L // 0xcbf29ce484222325
        for (ch in seed) {
            h = h xor ch.code.toLong()
            h *= 1099511628211L // 0x100000001b3
        }
        // SplitMix64 finalizer
        h = (h xor (h ushr 30)) * -4658895280553007687L
        h = (h xor (h ushr 27)) * -7723592293110705685L
        return h xor (h ushr 31)
    }

    private fun positiveMod(value: Long, modulus: Int): Int {
        if (modulus <= 0) return 0
        val r = value % modulus.toLong()
        return if (r < 0L) (r + modulus.toLong()).toInt() else r.toInt()
    }

    private fun targetCompanionCount(
        roomId: String,
        isGlobalHall: Boolean,
        enabled: Boolean,
        maxCapacity: Int
    ): Int {
        if (!enabled) return 0
        val base = if (isGlobalHall) {
            10
        } else {
            val h = stableHash("room_size:$roomId")
            4 + positiveMod(h, 4) // 4..7 companions per standard room
        }
        val safeCap = maxCapacity.coerceAtLeast(2)
        // Never crowd out small private rooms; leave breathing room for real users.
        return base.coerceAtMost((safeCap - 1).coerceAtLeast(1))
    }

    /**
     * Computes deterministic companions for a room at the given UTC epoch millisecond.
     */
    fun companionsForRoom(
        roomId: String,
        utcNowMs: Long,
        isGlobalHall: Boolean,
        enabled: Boolean,
        maxCapacity: Int = 250
    ): List<StudyRoomMember> {
        if (!enabled) return emptyList()
        val normalizedRoom = roomId.trim().uppercase().ifBlank { CuratedFocusRooms.GLOBAL_HALL_CODE }
        val count = targetCompanionCount(normalizedRoom, isGlobalHall, enabled, maxCapacity)
        if (count <= 0) return emptyList()

        val utcDayIndex = utcNowMs / MS_PER_DAY
        val utcMsOfDay = (utcNowMs % MS_PER_DAY).coerceAtLeast(0L)
        val utcMinuteOfDay = (utcMsOfDay / MS_PER_MINUTE).toInt()
        val dayFraction = (utcMsOfDay.toDouble() / MS_PER_DAY.toDouble()).toFloat().coerceIn(0f, 1f)

        // Deterministically pick `count` distinct blueprints ordered by room seed.
        val picked = POOL.sortedBy { bp ->
            stableHash("pick:$normalizedRoom:${bp.id}")
        }.take(count)

        return picked.map { bp ->
            val phaseHash = stableHash("phase:$normalizedRoom:${bp.id}:$utcDayIndex")
            val totalCycleMin = (bp.focusBlockMinutes + bp.breakMinutes).coerceAtLeast(10)
            val totalCycleMs = totalCycleMin * MS_PER_MINUTE
            val focusMs = bp.focusBlockMinutes * MS_PER_MINUTE
            val phaseOffsetMs = positiveMod(phaseHash, totalCycleMin) * MS_PER_MINUTE
            val posInCycleMs = (utcMsOfDay + phaseOffsetMs) % totalCycleMs

            // Subtle deterministic pacing multiplier (0.72..1.18) so companions progress naturally across UTC day.
            val paceHash = stableHash("pace:$normalizedRoom:${bp.id}:$utcDayIndex")
            val paceFactor = 0.72f + (positiveMod(paceHash, 47) / 100f)

            val rawTodayMinutes = (bp.dailyGoalMinutes * dayFraction * paceFactor).toInt()
            val warmupOffset = 18 + positiveMod(stableHash("warm:$normalizedRoom:${bp.id}"), 36)
            val todayMinutes = (rawTodayMinutes + warmupOffset).coerceIn(18, bp.dailyGoalMinutes + 75)
            val goalMet = todayMinutes >= bp.dailyGoalMinutes && utcMinuteOfDay >= 60

            val isStudying: Boolean
            val statusLabel: String
            val progressFraction: Float

            when {
                goalMet && positiveMod(posInCycleMs / MS_PER_MINUTE, 3) == 0 -> {
                    isStudying = false
                    statusLabel = "Goal Met"
                    progressFraction = 1f
                }
                posInCycleMs < focusMs -> {
                    isStudying = true
                    val elapsedMin = (posInCycleMs / MS_PER_MINUTE).toInt().coerceAtLeast(1)
                    val remainingMin = (bp.focusBlockMinutes - elapsedMin).coerceAtLeast(1)
                    statusLabel = "Focusing · ${remainingMin}m"
                    progressFraction = (posInCycleMs.toFloat() / focusMs.toFloat()).coerceIn(0f, 1f)
                }
                else -> {
                    isStudying = false
                    val breakElapsed = (posInCycleMs - focusMs).coerceAtLeast(0L)
                    val breakTotal = (bp.breakMinutes * MS_PER_MINUTE).coerceAtLeast(MS_PER_MINUTE)
                    statusLabel = "On Break"
                    progressFraction = (breakElapsed.toFloat() / breakTotal.toFloat()).coerceIn(0f, 1f)
                }
            }

            val weekJitter = positiveMod(stableHash("week:$normalizedRoom:${bp.id}:$utcDayIndex"), 520)
            val weekMinutes = todayMinutes + bp.dailyGoalMinutes * 3 + weekJitter
            val streakDays = bp.baseStreakDays + positiveMod(stableHash("strk:$normalizedRoom:${bp.id}"), 9)

            StudyRoomMember(
                uid = "companion_${normalizedRoom.lowercase()}_${bp.id}",
                username = bp.handle,
                displayName = bp.displayName,
                weekMinutes = weekMinutes,
                todayMinutes = todayMinutes,
                streakDays = streakDays,
                isStudying = isStudying,
                updatedAtMs = utcNowMs,
                lastNudgedAtMs = 0L,
                isCompanion = true,
                companionStatusLabel = statusLabel,
                timerProgressFraction = progressFraction,
                avatarHueIndex = bp.hueIndex
            )
        }
    }

    /**
     * Merges real room members and deterministic companions, sorted naturally by live study time today.
     */
    fun mergeMembersWithCompanions(
        realMembers: List<StudyRoomMember>,
        room: StudyRoom,
        utcNowMs: Long = System.currentTimeMillis()
    ): List<StudyRoomMember> {
        val cleanedReal = realMembers.map { m ->
            if (m.avatarHueIndex == 0 && m.uid.isNotBlank()) {
                m.copy(avatarHueIndex = positiveMod(stableHash("hue:${m.uid}"), 8))
            } else m
        }
        val companions = if (room.companionsEnabled) {
            companionsForRoom(
                roomId = room.roomId.ifBlank { room.code },
                utcNowMs = utcNowMs,
                isGlobalHall = room.isPinnedGlobal || room.code.equals(CuratedFocusRooms.GLOBAL_HALL_CODE, ignoreCase = true),
                enabled = true,
                maxCapacity = room.maxCapacity
            )
        } else {
            emptyList()
        }
        return (cleanedReal + companions).sortedWith(
            compareByDescending<StudyRoomMember> { it.todayMinutes }
                .thenByDescending { it.isStudying }
                .thenBy { it.displayName.lowercase() }
        )
    }

    /**
     * Returns Pair(totalCompanionCount, activelyFocusingCompanionCount) for a room card.
     */
    fun companionCountsForRoom(
        roomId: String,
        utcNowMs: Long,
        isGlobalHall: Boolean,
        enabled: Boolean,
        maxCapacity: Int = 250
    ): Pair<Int, Int> {
        val list = companionsForRoom(roomId, utcNowMs, isGlobalHall, enabled, maxCapacity)
        return list.size to list.count { it.isStudying }
    }

    /**
     * Combined active count for the Timer screen's minimal live pill:
     * real cloud focusing users + deterministic active companions in curated public halls.
     * Identical on every device at the exact same UTC second.
     */
    fun globalFocusingCount(
        realCloudCount: Int,
        utcNowMs: Long = System.currentTimeMillis()
    ): Int {
        val companionActive = CuratedFocusRooms.ALL.sumOf { spec ->
            companionCountsForRoom(
                roomId = spec.code,
                utcNowMs = utcNowMs,
                isGlobalHall = spec.isPinnedGlobal,
                enabled = true,
                maxCapacity = spec.defaultCapacity
            ).second
        }
        return (realCloudCount.coerceAtLeast(0) + companionActive).coerceAtLeast(1)
    }

    /**
     * Two-letter initials for crisp SVG circular avatar badges.
     */
    fun initialsFor(name: String): String {
        val words = name.trim()
            .removePrefix("@")
            .split(Regex("[\\s_]+"))
            .filter { it.isNotBlank() }
        if (words.isEmpty()) return "SF"
        return if (words.size == 1) {
            words[0].take(2).uppercase()
        } else {
            "${words[0].first()}${words[1].first()}".uppercase()
        }
    }

    fun avatarColorHex(hueIndex: Int): Long = when (abs(hueIndex) % 8) {
        0 -> 0xFFF43F5EL // Rose
        1 -> 0xFF38BDF8L // Sky
        2 -> 0xFF34D399L // Emerald
        3 -> 0xFFA78BFAL // Violet
        4 -> 0xFFFBBF24L // Amber
        5 -> 0xFFFB923CL // Coral
        6 -> 0xFF2DD4BFL // Teal
        else -> 0xFFEC4899L // Pink
    }
}
