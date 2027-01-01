package com.mayank.studyflow.data

import java.time.Instant
import java.time.ZoneId
import java.util.Locale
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

    private val USERNAME_REGEX = Regex("^[a-z0-9_]{3,18}$")

    /** Normalizes a companion handle strictly to the same `[a-z0-9_]{3,18}` rules as real users. */
    fun sanitizeUsername(raw: String): String {
        val cleaned = raw.trim()
            .removePrefix("@")
            .lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9_]"), "")
            .take(18)
        return when {
            cleaned.length >= 3 && USERNAME_REGEX.matches(cleaned) -> cleaned
            cleaned.isNotEmpty() -> cleaned.padEnd(3, '0')
            else -> "scholar"
        }
    }

    private val GLOBAL_POOL: List<CompanionBlueprint> = listOf(
        CompanionBlueprint("aarav_sharma", "Aarav Sharma", "aarav_s", 50, 10, 300, 18, 0),
        CompanionBlueprint("ananya_verma", "Ananya Verma", "ananya07", 45, 9, 280, 24, 1),
        CompanionBlueprint("rohan_kulkarni", "Rohan Kulkarni", "rohan_k", 60, 12, 600, 31, 2), // 10h goal
        CompanionBlueprint("diya_patel", "Diya Patel", "diyapatel", 40, 8, 270, 14, 3),
        CompanionBlueprint("kabir_mehta", "Kabir Mehta", "kabir99", 50, 10, 540, 42, 4),     // 9h goal
        CompanionBlueprint("haruto_sato", "Haruto Sato", "haruto_s", 30, 5, 250, 19, 5),
        CompanionBlueprint("minji_kim", "Min-ji Kim", "minji_k", 45, 9, 290, 11, 6),
        CompanionBlueprint("yuki_tanaka", "Yuki Tanaka", "yuki24", 45, 9, 300, 27, 7),
        CompanionBlueprint("wei_chen", "Wei Chen", "wei_chen", 35, 7, 240, 16, 0),
        CompanionBlueprint("lucas_meyer", "Lucas Meyer", "lucasm", 50, 10, 300, 22, 1),
        CompanionBlueprint("sofia_rossi", "Sofia Rossi", "sofia_r", 25, 5, 210, 9, 2),
        CompanionBlueprint("ethan_brooks", "Ethan Brooks", "ethan_08", 55, 10, 660, 29, 3),   // 11h goal
        CompanionBlueprint("maya_lin", "Maya Lin", "mayalin", 45, 10, 290, 36, 4),
        CompanionBlueprint("liam_carter", "Liam Carter", "liam_c", 40, 10, 260, 15, 5),
        CompanionBlueprint("mateo_silva", "Mateo Silva", "mateo19", 30, 6, 240, 21, 6),
        CompanionBlueprint("chloe_dubois", "Chloe Dubois", "chloe_d", 50, 10, 310, 13, 7),
        CompanionBlueprint("noah_patel", "Noah Patel", "noahp", 45, 10, 295, 20, 0)
    )

    private val INDIA_EXAM_POOL: List<CompanionBlueprint> = listOf(
        CompanionBlueprint("aditya_verma", "Aditya Verma", "aditya_04", 50, 10, 340, 26, 0),
        CompanionBlueprint("priya_nair", "Priya Nair", "priyanair", 45, 9, 310, 19, 1),
        CompanionBlueprint("siddharth_gupta", "Siddharth Gupta", "siddharth_g", 60, 12, 600, 33, 2), // 10h goal
        CompanionBlueprint("kavya_iyer", "Kavya Iyer", "kavya22", 50, 10, 540, 28, 3),               // 9h goal
        CompanionBlueprint("ishaan_mishra", "Ishaan Mishra", "ishaan_m", 45, 9, 300, 17, 4),
        CompanionBlueprint("sneha_reddy", "Sneha Reddy", "snehar", 55, 10, 330, 22, 5),
        CompanionBlueprint("vikram_singh", "Vikram Singh", "vikram_11", 40, 8, 290, 15, 6),
        CompanionBlueprint("tanvi_joshi", "Tanvi Joshi", "tanvij", 50, 10, 315, 31, 7),
        CompanionBlueprint("rahul_yadav", "Rahul Yadav", "rahul_y", 35, 7, 270, 12, 0),
        CompanionBlueprint("meera_joshi", "Meera Joshi", "meera08", 45, 9, 305, 24, 1),
        CompanionBlueprint("arjun_nair", "Arjun Nair", "arjun_n", 60, 12, 660, 29, 2),               // 11h goal
        CompanionBlueprint("riya_chatterjee", "Riya Chatterjee", "riya_c", 45, 10, 295, 16, 3),
        CompanionBlueprint("noah_patel_nri", "Noah Patel", "noah_p", 40, 8, 280, 18, 4),
        CompanionBlueprint("maya_lin_intl", "Maya Lin", "maya_l", 50, 10, 310, 21, 5)
    )

    private val TITLES_STARTER = listOf("Rising Scholar", "Fresh Starter", "Focus Seeker")
    private val TITLES_STEADY = listOf("Steady Sprinter", "Deep Reader", "Momentum Builder")
    private val TITLES_STRONG = listOf("Exam Warrior", "Consistency Pro", "Discipline Ace")
    private val TITLES_ELITE = listOf("Marathon Legend", "Iron Focus", "Apex Grinder")

    /** Returns a deterministic rank title matched to a companion's daily goal/hours. */
    fun rankTitleForMinutes(minutes: Int, seed: String): String {
        val pool = when {
            minutes >= 480 -> TITLES_ELITE   // 8h+
            minutes >= 300 -> TITLES_STRONG  // 5h..8h
            minutes >= 120 -> TITLES_STEADY  // 2h..5h
            else -> TITLES_STARTER           // <2h
        }
        return pool[positiveMod(stableHash("title:$seed"), pool.size)]
    }

    data class MemberCounts(
        val realTotal: Int,
        val realFocusing: Int,
        val companionTotal: Int,
        val companionFocusing: Int
    )

    /** Counts real users and Ambient Companions separately. */
    fun splitCounts(members: List<StudyRoomMember>): MemberCounts {
        var realTotal = 0
        var realFocusing = 0
        var compTotal = 0
        var compFocusing = 0
        for (m in members) {
            if (m.isCompanion) {
                compTotal++
                if (m.isStudying) compFocusing++
            } else {
                realTotal++
                if (m.isStudying) realFocusing++
            }
        }
        return MemberCounts(realTotal, realFocusing, compTotal, compFocusing)
    }

    private const val MS_PER_MINUTE = 60_000L
    private const val MS_PER_DAY = 86_400_000L

    private fun isIndiaExamRoom(
        roomId: String,
        roomTag: String = "",
        roomName: String = ""
    ): Boolean {
        val combined = "$roomId $roomTag $roomName".uppercase()
        return combined.contains("JEE") ||
            combined.contains("NEET") ||
            combined.contains("AIIMS") ||
            combined.contains("UPSC") ||
            combined.contains("GATE")
    }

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
     * Global Focus Hall and general public rooms use a balanced global mix of human names;
     * JEE / NEET exam prep rooms use primarily Indian names with at most 1–2 international/NRI names.
     */
    fun companionsForRoom(
        roomId: String,
        utcNowMs: Long,
        isGlobalHall: Boolean,
        enabled: Boolean,
        maxCapacity: Int = 250,
        roomTag: String = "",
        roomName: String = "",
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<StudyRoomMember> {
        if (!enabled) return emptyList()
        val normalizedRoom = roomId.trim().uppercase().ifBlank { CuratedFocusRooms.GLOBAL_HALL_CODE }
        val count = targetCompanionCount(normalizedRoom, isGlobalHall, enabled, maxCapacity)
        if (count <= 0) return emptyList()

        // Reset daily study time at 12:00 AM local midnight, matching normal users.
        val zonedNow = Instant.ofEpochMilli(utcNowMs).atZone(zoneId)
        val localDate = zonedNow.toLocalDate()
        val localDayIndex = localDate.toEpochDay()
        val startOfDayMs = localDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val localMsOfDay = (utcNowMs - startOfDayMs).coerceAtLeast(0L)
        val localMinuteOfDay = (localMsOfDay / MS_PER_MINUTE).toInt()
        val dayFraction = (localMsOfDay.toDouble() / MS_PER_DAY.toDouble()).toFloat().coerceIn(0f, 1f)

        val useIndiaExamPool = !isGlobalHall && isIndiaExamRoom(normalizedRoom, roomTag, roomName)
        val sourcePool = if (useIndiaExamPool) INDIA_EXAM_POOL else GLOBAL_POOL

        // Deterministically pick `count` distinct blueprints ordered by room seed.
        val picked = sourcePool.sortedBy { bp ->
            stableHash("pick:$normalizedRoom:${bp.id}")
        }.take(count)

        return picked.map { bp ->
            val phaseHash = stableHash("phase:$normalizedRoom:${bp.id}:$localDayIndex")
            val totalCycleMin = (bp.focusBlockMinutes + bp.breakMinutes).coerceAtLeast(10)
            val totalCycleMs = totalCycleMin * MS_PER_MINUTE
            val focusMs = bp.focusBlockMinutes * MS_PER_MINUTE
            val phaseOffsetMs = positiveMod(phaseHash, totalCycleMin) * MS_PER_MINUTE
            val posInCycleMs = (localMsOfDay + phaseOffsetMs) % totalCycleMs

            // Subtle deterministic pacing multiplier (0.72..1.18) so companions progress naturally from 0m at midnight.
            val paceHash = stableHash("pace:$normalizedRoom:${bp.id}:$localDayIndex")
            val paceFactor = 0.72f + (positiveMod(paceHash, 47) / 100f)

            val todayMinutes = (bp.dailyGoalMinutes * dayFraction * paceFactor)
                .toInt()
                .coerceIn(0, bp.dailyGoalMinutes + 75)
            val goalMet = todayMinutes >= bp.dailyGoalMinutes && localMinuteOfDay >= 60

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

            val weekJitter = positiveMod(stableHash("week:$normalizedRoom:${bp.id}:$localDayIndex"), 520)
            val weekMinutes = todayMinutes + bp.dailyGoalMinutes * 3 + weekJitter
            val streakDays = bp.baseStreakDays + positiveMod(stableHash("strk:$normalizedRoom:${bp.id}"), 9)

            val rankTitle = rankTitleForMinutes(maxOf(todayMinutes, bp.dailyGoalMinutes), "$normalizedRoom:${bp.id}:$localDayIndex")
            StudyRoomMember(
                uid = "companion_${normalizedRoom.lowercase()}_${bp.id}",
                username = sanitizeUsername(bp.handle),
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
                avatarHueIndex = bp.hueIndex,
                rankTitle = rankTitle
            )
        }
    }

    /**
     * Merges real room members and deterministic companions, sorted naturally by live study time today.
     */
    fun mergeMembersWithCompanions(
        realMembers: List<StudyRoomMember>,
        room: StudyRoom,
        utcNowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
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
                maxCapacity = room.maxCapacity,
                roomTag = room.subjectTag,
                roomName = room.name,
                zoneId = zoneId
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
        maxCapacity: Int = 250,
        roomTag: String = "",
        roomName: String = ""
    ): Pair<Int, Int> {
        val list = companionsForRoom(roomId, utcNowMs, isGlobalHall, enabled, maxCapacity, roomTag, roomName)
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
                maxCapacity = spec.defaultCapacity,
                roomTag = spec.tag,
                roomName = spec.name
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
