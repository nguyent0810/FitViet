package com.fitviet.app.domain

/**
 * Curated equipment-availability profiles for [MonthlyPlanGenerator]'s exercise filter.
 *
 * [com.fitviet.app.data.local.entity.ExerciseEntity.equipment] is free Vietnamese display text
 * with no structured taxonomy (~140 exercises use one of ~35 distinct literal strings, e.g.
 * "Không thiết bị", "Tạ đòn", "Tạ đòn + ghế", "Máy cáp"). This map is exact-string membership
 * against that real literal set, not a parsed/tagged taxonomy — a genuinely brittle, flagged
 * limitation: any future exercise-adding gate that introduces new equipment phrasing silently
 * excludes that exercise from every equipment-constrained plan unless this map is updated too.
 * The correct long-term fix is a real structured equipment enum/tag column on [ExerciseEntity];
 * out of scope for this pass (see the "Hit & Run" plan's explicit scope note).
 */
object EquipmentProfiles {
    const val NO_EQUIPMENT = "NO_EQUIPMENT"
    const val HOME_DUMBBELLS = "HOME_DUMBBELLS"

    /** W1-F — "Xà, công viên": a pull-up bar, parallel bars, a low fixed bar and a park bench, plus
     * the lifter's own body. No machines, no barbells, no dumbbells. */
    const val BAR_PARK = "BAR_PARK"

    private val PROFILES: Map<String, Set<String>> = mapOf(
        NO_EQUIPMENT to setOf("Không thiết bị"),
        HOME_DUMBBELLS to setOf(
            "Không thiết bị",
            "Tạ đơn",
            "Tạ đơn + ghế",
            "Tạ đơn + ghế nghiêng",
            "Tạ đơn + ghế dốc",
            "Dây kháng lực",
            "Bóng tập",
            "Bục/ghế",
            "Ghế",
            "Ghế/bục",
        ),
        BAR_PARK to setOf(
            "Không thiết bị",
            "Xà đơn",
            "Xà kép",
            "Thanh đòn cố định",
            "Ghế",
            "Bục/ghế",
            "Ghế/bục",
            "Dây nhảy",
        ),
    )

    /** Equipment a profile is built around, preferred by [MonthlyPlanGenerator] when it fits. */
    private val SIGNATURE: Map<String, Set<String>> = mapOf(
        BAR_PARK to setOf("Xà đơn", "Xà kép", "Thanh đòn cố định"),
    )

    /** True if [equipment] is what [profileKey] is about (the bars for [BAR_PARK]). */
    fun isSignature(profileKey: String?, equipment: String): Boolean =
        profileKey != null && SIGNATURE[profileKey]?.contains(equipment) == true

    /** Equipment that carries no selectable load: the exercise is done with the lifter's own body
     * weight, a band, or on a cardio machine. Same exact-string matching (and same limitation) as
     * [PROFILES]. */
    private val UNLOADED_EQUIPMENT: Set<String> = setOf(
        "Không thiết bị",
        "Xà đơn",
        "Xà kép",
        "Thanh đòn cố định",
        "Ghế",
        "Ghế/bục",
        "Bục/ghế",
        "Ghế dốc",
        "Ghế ưỡn lưng",
        "Máy GHR",
        "Bóng tập",
        "Bánh xe tập bụng",
        "Dây kháng lực",
        "Dây nhảy",
        "Dây thừng tập",
        "Dây/khăn hỗ trợ",
        "Gậy hoặc khăn dài",
        "Máy chạy bộ",
        "Máy chèo thuyền",
        "Máy elliptical",
        "Máy leo cầu thang",
        "Xe đạp nằm",
        "Xe đạp tập",
    )

    /** False for exercises like push-ups, whose suggested weight must start at 0kg: any other
     * default would be logged as lifted volume. */
    fun usesExternalLoad(equipment: String): Boolean = equipment !in UNLOADED_EQUIPMENT

    /** True if [equipment] is allowed under [profileKey], or [profileKey] is null (unconstrained
     * = "FULL_GYM" in the plan's language, expressed here as no filter at all rather than a third
     * named profile enumerating every gym-equipment string). Unknown [profileKey] values are
     * treated as unconstrained rather than excluding everything, matching this app's general
     * "unrecognized code degrades gracefully, doesn't crash a generator" posture. */
    fun allows(profileKey: String?, equipment: String): Boolean {
        if (profileKey == null) return true
        val allowed = PROFILES[profileKey] ?: return true
        return equipment in allowed
    }

    /** The profile that allows only what both [a] and [b] allow, as one of the named profiles: the
     * user's answer limits what they own, a program's limits what it is about. Null is unconstrained
     * (a full gym). Home dumbbells and the bar/park profile only share bodyweight work, so together
     * they narrow to [NO_EQUIPMENT]. Unknown keys count as unconstrained, like [allows]. */
    fun stricter(a: String?, b: String?): String? {
        val ka = a?.takeIf { it in PROFILES }
        val kb = b?.takeIf { it in PROFILES }
        return when {
            ka == null -> kb
            kb == null || ka == kb -> ka
            // Any two different named profiles share only bodyweight work.
            else -> NO_EQUIPMENT
        }
    }
}
