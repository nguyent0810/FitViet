package com.fitviet.app.data.local.seed

import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.domain.ExerciseDifficulty
import com.fitviet.app.domain.ExerciseDifficulty.ADVANCED
import com.fitviet.app.domain.ExerciseDifficulty.BEGINNER
import com.fitviet.app.domain.ExerciseDifficulty.INTERMEDIATE
import com.fitviet.app.domain.ExerciseInstructions
import com.fitviet.app.domain.MovementType
import com.fitviet.app.domain.MovementType.COMPOUND
import com.fitviet.app.domain.MovementType.ISOLATION
import com.fitviet.app.domain.MuscleGroup

/**
 * P1-7 library expansion (2026-12-26): 117 exercises on top of the 155 in [SeedData.exercises].
 *
 * Vietnamese names, steps and common mistakes are written for this app in everyday Vietnamese gym
 * vocabulary. Exercise selection and movement metadata were cross-checked against
 * yuhonas/free-exercise-db (Unlicense, text only — none of its images) and the Everkinetic exercise
 * list; no third-party description text is copied, so no text attribution is needed.
 *
 * Seeding matches by [ExerciseEntity.nameVi] (see [DatabaseSeeder]), so these names are stable keys:
 * renaming one would insert a duplicate on existing installs. Append new entries; never reorder or
 * rename.
 */
internal object SeedExercisesExpansion {
    val exercises: List<ExerciseEntity> by lazy { upperBody + lowerBodyAndCore() + SeedExercisesCalisthenics.exercises }
}

/** [muscles]: primary muscle first, then secondaries, each with its estimated share of the work
 * (must sum to 100, see [com.fitviet.app.domain.MuscleInvolvement]). [showInvolvement] = false for
 * cardio/mobility where a per-muscle split would mislead (same rule as the core seed). */
internal fun ex(
    nameVi: String,
    nameEn: String,
    group: MuscleGroup,
    movement: MovementType,
    difficulty: ExerciseDifficulty,
    equipment: String,
    muscles: List<Pair<String, Int>>,
    sets: IntRange,
    reps: IntRange,
    rest: Int,
    steps: List<String>,
    mistakes: List<String>,
    showInvolvement: Boolean = true,
): ExerciseEntity = ExerciseEntity(
    nameVi = nameVi,
    nameEn = nameEn,
    gifAsset = nameEn.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-') + ".gif",
    primaryMuscle = muscles.first().first + " · chính",
    secondaryMuscles = muscles.drop(1).map { it.first },
    involvementPercents = if (showInvolvement) muscles.map { it.second } else emptyList(),
    equipment = equipment,
    instructions = steps + mistakes.map(ExerciseInstructions::mistake),
    suggestedSetsMin = sets.first,
    suggestedSetsMax = sets.last,
    suggestedRepsMin = reps.first,
    suggestedRepsMax = reps.last,
    suggestedRestSeconds = rest,
    muscleGroupCode = group.name,
    movementType = movement.name,
    difficultyCode = difficulty.name,
)

private val upperBody: List<ExerciseEntity> = listOf(
    // ---- Chest ----
    ex(
        SeedExerciseNames.CHEST_SMITH_BENCH_PRESS, "Smith Machine Bench Press", MuscleGroup.CHEST, COMPOUND, BEGINNER, "Máy Smith + ghế",
        muscles = listOf("Ngực" to 55, "Vai trước" to 20, "Tay sau" to 25), sets = 3..4, reps = 8..12, rest = 90,
        steps = listOf(
            "Đặt ghế phẳng sao cho thanh đòn rơi đúng giữa ngực khi hạ xuống.",
            "Nắm thanh rộng hơn vai một chút, xoay cổ tay để mở chốt an toàn.",
            "Siết bả vai, hạ thanh chậm tới khi chạm nhẹ giữa ngực.",
            "Đẩy thanh lên tới gần thẳng tay, thở ra khi đẩy, rồi xoay cổ tay để móc chốt khi kết thúc.",
        ),
        mistakes = listOf(
            "Đặt ghế lệch khiến thanh rơi vào cổ hoặc bụng.",
            "Quên cài chốt an toàn ở độ cao phù hợp trước khi tập.",
        ),
    ),
    ex(
        SeedExerciseNames.CHEST_SMITH_INCLINE_PRESS, "Smith Machine Incline Bench Press", MuscleGroup.CHEST, COMPOUND, BEGINNER, "Máy Smith + ghế",
        muscles = listOf("Ngực" to 50, "Vai trước" to 30, "Tay sau" to 20), sets = 3..4, reps = 8..12, rest = 90,
        steps = listOf(
            "Chỉnh ghế nghiêng 30–45 độ, đặt ghế để thanh rơi xuống phần ngực trên.",
            "Nắm thanh rộng hơn vai, mở chốt, siết bả vai và giữ ngực ưỡn.",
            "Hạ thanh có kiểm soát về ngực trên, khuỷu tay chếch khoảng 45–60 độ so với thân.",
            "Đẩy thanh lên, thở ra, dừng trước khi khóa cứng khuỷu tay.",
        ),
        mistakes = listOf(
            "Ghế dựng quá cao (trên 45 độ) làm vai trước gánh gần hết.",
            "Nhấc mông khỏi ghế để đẩy được nặng hơn.",
        ),
    ),
    ex(
        SeedExerciseNames.CHEST_INCLINE_MACHINE_PRESS, "Incline Chest Press Machine", MuscleGroup.CHEST, COMPOUND, BEGINNER, "Máy tập",
        muscles = listOf("Ngực" to 55, "Vai trước" to 25, "Tay sau" to 20), sets = 3..4, reps = 10..12, rest = 75,
        steps = listOf(
            "Chỉnh yên sao cho tay cầm ngang phần ngực trên.",
            "Ngồi tựa sát lưng vào đệm, bàn chân đặt chắc xuống sàn, siết bả vai.",
            "Đẩy tay cầm lên và ra trước tới gần thẳng tay, thở ra.",
            "Thả về chậm 2–3 giây tới khi cảm thấy ngực căng nhẹ.",
        ),
        mistakes = listOf(
            "Để tạ chạm chồng tạ giữa các lần, mất lực căng.",
            "Nhô vai lên tai khi đẩy.",
        ),
    ),
    ex(
        SeedExerciseNames.CHEST_DUMBBELL_PULLOVER, "Dumbbell Pullover", MuscleGroup.CHEST, ISOLATION, INTERMEDIATE, "Tạ đơn + ghế",
        muscles = listOf("Ngực" to 50, "Xô" to 35, "Tay sau" to 15), sets = 3..3, reps = 10..12, rest = 60,
        steps = listOf(
            "Nằm ngang hoặc dọc ghế, hai tay ôm một đầu tạ đơn phía trên ngực.",
            "Giữ khuỷu tay hơi cong, hạ tạ theo vòng cung ra sau đầu tới khi thấy căng ngực và xô.",
            "Kéo tạ trở lại phía trên ngực bằng lực ngực, thở ra.",
        ),
        mistakes = listOf(
            "Gập duỗi khuỷu tay liên tục, biến bài thành bài tay sau.",
            "Hạ tạ quá sâu khi vai còn cứng.",
        ),
    ),
    ex(
        SeedExerciseNames.CHEST_LOW_CABLE_FLY, "Low-to-High Cable Fly", MuscleGroup.CHEST, ISOLATION, BEGINNER, "Máy cáp",
        muscles = listOf("Ngực" to 75, "Vai trước" to 25), sets = 3..3, reps = 12..15, rest = 60,
        steps = listOf(
            "Đặt hai ròng rọc ở vị trí thấp nhất, mỗi tay cầm một tay cáp, bước lên trước một bước.",
            "Khuỷu tay hơi cong, kéo hai tay từ dưới hông lên trước mặt theo vòng cung.",
            "Hai tay gặp nhau ngang cằm, siết ngực trên 1 giây.",
            "Hạ về chậm, giữ cáp luôn căng.",
        ),
        mistakes = listOf(
            "Kéo bằng tay trước (gập khuỷu) thay vì khép tay từ vai.",
            "Ưỡn lưng, ngả người ra sau để kéo.",
        ),
    ),
    ex(
        SeedExerciseNames.CHEST_INCLINE_CABLE_FLY, "Incline Cable Fly", MuscleGroup.CHEST, ISOLATION, INTERMEDIATE, "Máy cáp + ghế",
        muscles = listOf("Ngực" to 75, "Vai trước" to 25), sets = 3..3, reps = 12..15, rest = 60,
        steps = listOf(
            "Đặt ghế nghiêng 30 độ giữa hai ròng rọc thấp, nằm xuống với mỗi tay một tay cáp.",
            "Khuỷu tay hơi cong, mở hai tay sang ngang tới khi ngực căng.",
            "Khép hai tay lên phía trên ngực trên theo vòng cung, siết 1 giây.",
        ),
        mistakes = listOf(
            "Mở tay quá rộng, kéo căng khớp vai.",
            "Để tay cầm đập vào nhau ở điểm cuối.",
        ),
    ),
    ex(
        SeedExerciseNames.CHEST_DECLINE_PUSHUP, "Decline (Feet-Elevated) Push-Up", MuscleGroup.CHEST, COMPOUND, INTERMEDIATE, "Ghế/bục",
        muscles = listOf("Ngực" to 50, "Vai trước" to 30, "Tay sau" to 20), sets = 3..4, reps = 8..15, rest = 60,
        steps = listOf(
            "Gác mũi chân lên ghế hoặc bục, hai tay chống sàn rộng hơn vai.",
            "Siết bụng và mông để thân thẳng từ vai tới gót.",
            "Hạ ngực xuống gần sàn, khuỷu tay chếch khoảng 45 độ.",
            "Đẩy người lên, thở ra.",
        ),
        mistakes = listOf(
            "Võng hông hoặc chổng mông.",
            "Cúi đầu chạm sàn thay vì hạ cả ngực.",
        ),
    ),
    ex(
        SeedExerciseNames.CHEST_KNEE_PUSHUP, "Knee Push-Up", MuscleGroup.CHEST, COMPOUND, BEGINNER, "Không thiết bị",
        muscles = listOf("Ngực" to 55, "Vai trước" to 20, "Tay sau" to 25), sets = 3..3, reps = 8..15, rest = 45,
        steps = listOf(
            "Quỳ gối trên thảm, hai tay chống sàn rộng hơn vai.",
            "Giữ thân thẳng từ đầu gối tới đầu, siết bụng.",
            "Hạ ngực xuống gần sàn rồi đẩy lên, thở ra khi đẩy.",
            "Khi làm được 15 cái dễ dàng, chuyển sang hít đất thường.",
        ),
        mistakes = listOf(
            "Gập hông, chỉ hạ đầu xuống.",
            "Dang khuỷu tay vuông góc 90 độ với thân, dễ đau vai.",
        ),
    ),
    ex(
        SeedExerciseNames.CHEST_BAND_FLY, "Resistance Band Chest Fly", MuscleGroup.CHEST, ISOLATION, BEGINNER, "Dây kháng lực",
        muscles = listOf("Ngực" to 80, "Vai trước" to 20), sets = 3..3, reps = 12..20, rest = 45,
        steps = listOf(
            "Móc dây kháng lực ngang ngực vào cột hoặc khung cửa, quay lưng lại, mỗi tay cầm một đầu.",
            "Bước lên trước để dây căng, khuỷu tay hơi cong.",
            "Khép hai tay vào giữa trước ngực theo vòng cung, siết ngực.",
            "Mở tay về chậm, không để dây kéo giật tay ra sau.",
        ),
        mistakes = listOf(
            "Móc dây không chắc, dây bật ngược.",
            "Đứng quá gần nên dây không đủ căng ở cuối động tác.",
        ),
    ),
    ex(
        SeedExerciseNames.CHEST_DUMBBELL_FLOOR_PRESS, "Dumbbell Floor Press", MuscleGroup.CHEST, COMPOUND, BEGINNER, "Tạ đơn",
        muscles = listOf("Ngực" to 50, "Vai trước" to 15, "Tay sau" to 35), sets = 3..4, reps = 8..12, rest = 75,
        steps = listOf(
            "Nằm ngửa trên sàn, co gối, mỗi tay một tạ đơn ngang ngực.",
            "Đẩy tạ thẳng lên trên ngực, thở ra.",
            "Hạ tạ tới khi bắp tay chạm nhẹ sàn, dừng một nhịp rồi đẩy lên.",
            "Hợp tập tại nhà khi không có ghế.",
        ),
        mistakes = listOf(
            "Thả bắp tay đập mạnh xuống sàn.",
            "Dang khuỷu tay quá rộng ngang vai.",
        ),
    ),

    // ---- Back ----
    ex(
        SeedExerciseNames.BACK_STRAIGHT_ARM_PULLDOWN, "Straight-Arm Pulldown", MuscleGroup.BACK, ISOLATION, BEGINNER, "Máy cáp",
        muscles = listOf("Xô" to 75, "Tay sau" to 10, "Bụng" to 15), sets = 3..3, reps = 12..15, rest = 60,
        steps = listOf(
            "Gắn thanh thẳng hoặc dây thừng ở ròng rọc cao, đứng lùi một bước, hơi gập hông.",
            "Hai tay gần thẳng, nắm thanh ngang tầm mắt.",
            "Kéo thanh xuống sát đùi theo vòng cung bằng lực xô, siết 1 giây.",
            "Đưa tay lên chậm tới khi xô căng.",
        ),
        mistakes = listOf(
            "Gập khuỷu tay, biến thành động tác đẩy cáp tay sau.",
            "Đung đưa thân để kéo.",
        ),
    ),
    ex(
        SeedExerciseNames.BACK_UNDERHAND_PULLDOWN, "Underhand Lat Pulldown", MuscleGroup.BACK, COMPOUND, BEGINNER, "Máy cáp",
        muscles = listOf("Xô" to 60, "Tay trước" to 25, "Lưng giữa" to 15), sets = 3..4, reps = 8..12, rest = 75,
        steps = listOf(
            "Ngồi máy kéo xô, chèn đùi dưới đệm, nắm thanh ngửa tay rộng bằng vai.",
            "Ngả người ra sau khoảng 15 độ, ngực ưỡn.",
            "Kéo thanh xuống ngực trên, dồn khuỷu tay sát hông.",
            "Thả thanh lên chậm tới khi tay gần thẳng.",
        ),
        mistakes = listOf(
            "Kéo thanh xuống bụng bằng cách ngả hẳn người ra sau.",
            "Thả thanh vụt lên, mất kiểm soát.",
        ),
    ),
    ex(
        SeedExerciseNames.BACK_SEATED_MACHINE_ROW, "Seated Machine Row", MuscleGroup.BACK, COMPOUND, BEGINNER, "Máy tập",
        muscles = listOf("Lưng giữa" to 55, "Xô" to 25, "Tay trước" to 20), sets = 3..4, reps = 10..12, rest = 75,
        steps = listOf(
            "Chỉnh yên để tay cầm ngang ngực dưới, ép ngực vào đệm.",
            "Nắm tay cầm, kéo về phía bụng, khép hai bả vai lại.",
            "Siết lưng 1 giây ở điểm cuối.",
            "Duỗi tay về chậm, để bả vai giãn ra trước.",
        ),
        mistakes = listOf(
            "Rời ngực khỏi đệm, dùng lực lưng dưới.",
            "Nhún vai lên tai khi kéo.",
        ),
    ),
    ex(
        SeedExerciseNames.BACK_CHEST_SUPPORTED_DB_ROW, "Chest-Supported Dumbbell Row", MuscleGroup.BACK, COMPOUND, BEGINNER, "Tạ đơn + ghế nghiêng",
        muscles = listOf("Lưng giữa" to 55, "Xô" to 25, "Tay trước" to 20), sets = 3..4, reps = 10..12, rest = 75,
        steps = listOf(
            "Chỉnh ghế nghiêng 30–45 độ, nằm sấp, ngực tựa vào đệm, mỗi tay một tạ đơn.",
            "Kéo hai tạ lên sát hông, khép bả vai.",
            "Dừng 1 giây rồi hạ chậm tới khi tay duỗi thẳng.",
        ),
        mistakes = listOf(
            "Nhấc ngực khỏi ghế để giật tạ.",
            "Kéo tạ lên vai thay vì về phía hông.",
        ),
    ),
    ex(
        SeedExerciseNames.BACK_REVERSE_GRIP_BB_ROW, "Reverse-Grip Barbell Row", MuscleGroup.BACK, COMPOUND, INTERMEDIATE, "Tạ đòn",
        muscles = listOf("Xô" to 45, "Lưng giữa" to 30, "Tay trước" to 25), sets = 3..4, reps = 8..10, rest = 90,
        steps = listOf(
            "Đứng rộng bằng hông, nắm đòn ngửa tay rộng bằng vai.",
            "Gập hông, lưng thẳng, thân nghiêng khoảng 45 độ, gối hơi chùng.",
            "Kéo đòn về phía rốn, khuỷu tay sát thân.",
            "Hạ đòn chậm, giữ lưng không cong.",
        ),
        mistakes = listOf(
            "Cong lưng dưới khi đòn nặng.",
            "Đứng thẳng dần lên để giật đòn.",
        ),
    ),
    ex(
        SeedExerciseNames.BACK_DUMBBELL_DEADLIFT, "Dumbbell Deadlift", MuscleGroup.BACK, COMPOUND, BEGINNER, "Tạ đơn",
        muscles = listOf("Lưng dưới" to 35, "Mông" to 30, "Đùi sau" to 25, "Đùi trước" to 10), sets = 3..4, reps = 8..12, rest = 90,
        steps = listOf(
            "Đứng rộng bằng hông, hai tạ đơn đặt hai bên bàn chân.",
            "Đẩy hông ra sau, chùng gối, lưng thẳng, nắm tạ.",
            "Đạp chân và đẩy hông lên trước để đứng thẳng, tạ đi sát chân.",
            "Hạ tạ về bằng cách đẩy hông ra sau, giữ lưng thẳng.",
        ),
        mistakes = listOf(
            "Cong lưng khi nhặt tạ.",
            "Ngả người ra sau quá mức ở điểm cuối.",
        ),
    ),
    ex(
        SeedExerciseNames.BACK_GOOD_MORNING, "Barbell Good Morning", MuscleGroup.BACK, COMPOUND, ADVANCED, "Tạ đòn + giá đỡ",
        muscles = listOf("Lưng dưới" to 40, "Đùi sau" to 40, "Mông" to 20), sets = 3..3, reps = 8..10, rest = 90,
        steps = listOf(
            "Đặt đòn nhẹ lên cầu vai như khi squat, đứng rộng bằng hông.",
            "Gối hơi chùng, đẩy hông ra sau để gập thân về trước, lưng thẳng.",
            "Dừng khi thân gần song song sàn hoặc khi đùi sau căng hết mức.",
            "Đẩy hông lên trước để đứng thẳng lại.",
        ),
        mistakes = listOf(
            "Dùng tạ quá nặng ngay từ đầu — bài này nên bắt đầu với thanh đòn không.",
            "Cong lưng khi gập người.",
        ),
    ),
    ex(
        SeedExerciseNames.BACK_SUPERMAN, "Superman", MuscleGroup.BACK, ISOLATION, BEGINNER, "Không thiết bị",
        muscles = listOf("Lưng dưới" to 60, "Mông" to 30, "Vai" to 10), sets = 3..3, reps = 10..15, rest = 45,
        steps = listOf(
            "Nằm sấp trên thảm, tay duỗi thẳng qua đầu.",
            "Siết mông, cùng lúc nhấc tay, ngực và chân khỏi sàn.",
            "Giữ 2 giây ở điểm cao, nhìn xuống sàn để cổ thẳng.",
            "Hạ xuống chậm rồi lặp lại.",
        ),
        mistakes = listOf(
            "Ngửa cổ lên nhìn phía trước.",
            "Giật người lên nhanh thay vì nâng có kiểm soát.",
        ),
    ),
    ex(
        SeedExerciseNames.BACK_BALL_EXTENSION, "Back Extension on Stability Ball", MuscleGroup.BACK, ISOLATION, BEGINNER, "Bóng tập",
        muscles = listOf("Lưng dưới" to 60, "Mông" to 25, "Đùi sau" to 15), sets = 3..3, reps = 12..15, rest = 45,
        steps = listOf(
            "Nằm sấp, bụng và hông tì lên bóng, mũi chân chống sàn (có thể kê vào tường).",
            "Hai tay đặt sau đầu hoặc bắt chéo trước ngực.",
            "Nâng ngực lên tới khi thân thẳng hàng với chân, siết lưng dưới và mông.",
            "Hạ xuống chậm ôm theo bóng.",
        ),
        mistakes = listOf(
            "Ưỡn quá mức, ngửa cả người ra sau.",
            "Dùng tay kéo đầu.",
        ),
    ),
    ex(
        SeedExerciseNames.BACK_NEUTRAL_PULLUP, "Neutral-Grip Pull-Up", MuscleGroup.BACK, COMPOUND, INTERMEDIATE, "Xà đơn",
        muscles = listOf("Xô" to 55, "Tay trước" to 30, "Lưng giữa" to 15), sets = 3..4, reps = 5..10, rest = 90,
        steps = listOf(
            "Nắm tay cầm song song (lòng bàn tay hướng vào nhau), treo người tay thẳng.",
            "Siết bụng, kéo bả vai xuống rồi kéo người lên tới khi cằm qua tay cầm.",
            "Hạ người chậm tới khi tay duỗi thẳng.",
        ),
        mistakes = listOf(
            "Đu người tạo đà.",
            "Chỉ kéo nửa chừng, không duỗi tay hết ở dưới.",
        ),
    ),
    ex(
        SeedExerciseNames.BACK_CABLE_SHRUG, "Cable Shrug", MuscleGroup.BACK, ISOLATION, BEGINNER, "Máy cáp",
        muscles = listOf("Cầu vai" to 85, "Cẳng tay" to 15), sets = 3..3, reps = 12..15, rest = 60,
        steps = listOf(
            "Gắn thanh thẳng ở ròng rọc thấp, đứng sát máy, nắm thanh úp tay rộng bằng vai.",
            "Tay thẳng, nhún vai thẳng lên phía tai.",
            "Giữ 1 giây ở đỉnh rồi hạ vai xuống chậm.",
        ),
        mistakes = listOf(
            "Xoay vai tròn — chỉ nhún lên xuống.",
            "Gập khuỷu tay để kéo.",
        ),
    ),
    ex(
        SeedExerciseNames.BACK_BAND_ROW, "Seated Resistance Band Row", MuscleGroup.BACK, COMPOUND, BEGINNER, "Dây kháng lực",
        muscles = listOf("Lưng giữa" to 50, "Xô" to 30, "Tay trước" to 20), sets = 3..3, reps = 12..20, rest = 45,
        steps = listOf(
            "Ngồi duỗi chân trên sàn, vòng dây kháng lực qua lòng bàn chân, mỗi tay một đầu.",
            "Ngồi thẳng lưng, kéo hai đầu dây về phía bụng, khép bả vai.",
            "Giữ 1 giây rồi duỗi tay về chậm.",
        ),
        mistakes = listOf(
            "Ngả người ra sau thay vì kéo bằng lưng.",
            "Gù lưng khi duỗi tay.",
        ),
    ),
    ex(
        SeedExerciseNames.BACK_PRONE_YTW, "Prone Y-T-W Raise", MuscleGroup.BACK, ISOLATION, BEGINNER, "Không thiết bị",
        muscles = listOf("Lưng giữa" to 50, "Vai" to 35, "Cầu vai" to 15), sets = 2..3, reps = 8..10, rest = 45,
        steps = listOf(
            "Nằm sấp, trán kê lên khăn, hai tay duỗi qua đầu thành chữ Y, ngón cái hướng lên.",
            "Nhấc hai tay khỏi sàn bằng lực bả vai, giữ 2 giây, hạ xuống.",
            "Lặp lại với tay dang ngang thành chữ T, rồi gập khuỷu thành chữ W.",
            "Một lượt Y-T-W tính là một lần.",
        ),
        mistakes = listOf(
            "Ưỡn lưng dưới để nhấc tay cao hơn.",
            "Nhún vai lên tai.",
        ),
    ),
    ex(
        SeedExerciseNames.BACK_WIDE_GRIP_CABLE_ROW, "Wide-Grip Seated Cable Row", MuscleGroup.BACK, COMPOUND, BEGINNER, "Máy cáp",
        muscles = listOf("Lưng giữa" to 50, "Vai" to 20, "Xô" to 15, "Tay trước" to 15), sets = 3..4, reps = 10..12, rest = 75,
        steps = listOf(
            "Gắn thanh dài ở máy kéo cáp ngồi, nắm úp tay rộng hơn vai.",
            "Ngồi thẳng, gối hơi chùng, kéo thanh về ngực dưới, khuỷu tay mở ra hai bên.",
            "Khép bả vai, giữ 1 giây.",
            "Duỗi tay về chậm, không gù lưng.",
        ),
        mistakes = listOf(
            "Ngả người ra sau quá 15 độ để kéo.",
            "Kéo bằng tay, không khép bả vai.",
        ),
    ),

    // ---- Shoulders ----
    ex(
        SeedExerciseNames.DELT_MACHINE_SHOULDER_PRESS, "Machine Shoulder Press", MuscleGroup.DELTOIDS, COMPOUND, BEGINNER, "Máy tập",
        muscles = listOf("Vai" to 60, "Tay sau" to 25, "Ngực" to 15), sets = 3..4, reps = 8..12, rest = 75,
        steps = listOf(
            "Chỉnh yên để tay cầm ngang hoặc hơi thấp hơn vai.",
            "Ngồi sát lưng vào đệm, siết bụng.",
            "Đẩy tay cầm thẳng lên, thở ra, không khóa cứng khuỷu.",
            "Hạ về chậm ngang vai.",
        ),
        mistakes = listOf(
            "Ưỡn lưng rời khỏi đệm khi đẩy nặng.",
            "Hạ quá thấp dưới tai khi vai còn cứng.",
        ),
    ),
    ex(
        SeedExerciseNames.DELT_CABLE_LATERAL_RAISE, "Single-Arm Cable Lateral Raise", MuscleGroup.DELTOIDS, ISOLATION, BEGINNER, "Máy cáp",
        muscles = listOf("Vai" to 85, "Cầu vai" to 15), sets = 3..4, reps = 12..15, rest = 45,
        steps = listOf(
            "Đặt ròng rọc thấp, đứng nghiêng người với máy, tay xa máy cầm tay cáp vắt qua trước người.",
            "Khuỷu tay hơi cong, nâng tay sang ngang tới ngang vai.",
            "Giữ 1 giây, hạ chậm. Tập hết số lần rồi đổi tay.",
        ),
        mistakes = listOf(
            "Nghiêng người giật cáp lên.",
            "Nâng cao quá vai làm cầu vai gánh thay.",
        ),
    ),
    ex(
        SeedExerciseNames.DELT_REVERSE_PEC_DECK, "Reverse Pec Deck", MuscleGroup.DELTOIDS, ISOLATION, BEGINNER, "Máy tập",
        muscles = listOf("Vai" to 70, "Lưng giữa" to 30), sets = 3..4, reps = 12..15, rest = 60,
        steps = listOf(
            "Ngồi quay mặt vào đệm máy ép ngực, chỉnh tay đòn về phía sau.",
            "Nắm tay cầm ngang vai, khuỷu tay hơi cong.",
            "Mở hai tay ra sau sang ngang tới khi thẳng hàng với vai, siết vai sau.",
            "Đưa về chậm.",
        ),
        mistakes = listOf(
            "Khép bả vai quá mạnh, lưng giữa làm thay vai sau.",
            "Giật tạ bằng đà.",
        ),
    ),
    ex(
        SeedExerciseNames.DELT_DB_UPRIGHT_ROW, "Dumbbell Upright Row", MuscleGroup.DELTOIDS, COMPOUND, BEGINNER, "Tạ đơn",
        muscles = listOf("Vai" to 60, "Cầu vai" to 30, "Tay trước" to 10), sets = 3..3, reps = 10..12, rest = 60,
        steps = listOf(
            "Đứng thẳng, hai tạ đơn trước đùi, lòng bàn tay hướng vào người.",
            "Dẫn bằng khuỷu tay, kéo tạ thẳng lên tới ngang ngực dưới.",
            "Hạ chậm về trước đùi.",
        ),
        mistakes = listOf(
            "Kéo tạ cao quá vai, dễ chèn ép khớp vai.",
            "Ngả người ra sau để kéo.",
        ),
    ),
    ex(
        SeedExerciseNames.DELT_CABLE_UPRIGHT_ROW, "Cable Upright Row", MuscleGroup.DELTOIDS, COMPOUND, BEGINNER, "Máy cáp",
        muscles = listOf("Vai" to 60, "Cầu vai" to 30, "Tay trước" to 10), sets = 3..3, reps = 10..12, rest = 60,
        steps = listOf(
            "Gắn thanh thẳng ở ròng rọc thấp, nắm úp tay rộng hơn vai một chút.",
            "Đứng thẳng sát máy, kéo thanh dọc thân lên ngực dưới, khuỷu tay cao hơn cổ tay.",
            "Hạ về chậm.",
        ),
        mistakes = listOf(
            "Nắm tay quá hẹp làm đau vai.",
            "Kéo lên tận cằm.",
        ),
    ),
    ex(
        SeedExerciseNames.DELT_LYING_REAR_RAISE, "Lying Rear Delt Raise", MuscleGroup.DELTOIDS, ISOLATION, BEGINNER, "Tạ đơn + ghế",
        muscles = listOf("Vai" to 75, "Lưng giữa" to 25), sets = 3..3, reps = 12..15, rest = 45,
        steps = listOf(
            "Nằm sấp trên ghế phẳng, hai tay cầm tạ đơn nhẹ buông thẳng xuống.",
            "Khuỷu tay hơi cong, mở hai tay sang ngang tới ngang vai.",
            "Giữ 1 giây, hạ chậm.",
        ),
        mistakes = listOf(
            "Dùng tạ quá nặng nên phải vung tay.",
            "Nhấc đầu và ngực khỏi ghế.",
        ),
    ),
    ex(
        SeedExerciseNames.DELT_PIKE_PUSHUP, "Pike Push-Up", MuscleGroup.DELTOIDS, COMPOUND, INTERMEDIATE, "Không thiết bị",
        muscles = listOf("Vai" to 60, "Tay sau" to 30, "Ngực" to 10), sets = 3..3, reps = 6..12, rest = 60,
        steps = listOf(
            "Từ tư thế hít đất, đẩy hông lên cao để người thành chữ V ngược.",
            "Hai tay rộng bằng vai, đầu nằm giữa hai tay.",
            "Gập khuỷu, hạ đỉnh đầu về phía sàn trước bàn tay.",
            "Đẩy người lên lại tư thế chữ V.",
        ),
        mistakes = listOf(
            "Hông thấp, động tác thành hít đất thường.",
            "Dang khuỷu tay quá rộng.",
        ),
    ),
    ex(
        SeedExerciseNames.DELT_BAND_PULL_APART, "Band Pull-Apart", MuscleGroup.DELTOIDS, ISOLATION, BEGINNER, "Dây kháng lực",
        muscles = listOf("Vai" to 60, "Lưng giữa" to 40), sets = 3..3, reps = 15..20, rest = 30,
        steps = listOf(
            "Đứng thẳng, hai tay cầm dây kháng lực trước ngực, tay duỗi, rộng bằng vai.",
            "Kéo giãn dây sang hai bên tới khi dây chạm ngực, khép bả vai.",
            "Đưa tay về chậm.",
            "Hợp làm khởi động trước các buổi đẩy.",
        ),
        mistakes = listOf(
            "Gập khuỷu tay.",
            "Ưỡn lưng, đẩy bụng ra trước.",
        ),
    ),
    ex(
        SeedExerciseNames.DELT_CABLE_EXTERNAL_ROTATION, "Cable External Rotation", MuscleGroup.DELTOIDS, ISOLATION, BEGINNER, "Máy cáp",
        muscles = listOf("Vai" to 100), sets = 2..3, reps = 12..15, rest = 45,
        steps = listOf(
            "Đặt ròng rọc ngang khuỷu tay, đứng nghiêng, tay xa máy cầm tay cáp.",
            "Kẹp khuỷu tay sát hông (có thể kẹp khăn), khuỷu gập 90 độ.",
            "Xoay cẳng tay ra ngoài, xa thân, khuỷu vẫn sát hông.",
            "Xoay về chậm. Dùng mức tạ rất nhẹ.",
        ),
        mistakes = listOf(
            "Để khuỷu tay rời khỏi hông.",
            "Dùng tạ nặng — bài này để giữ khớp vai khỏe, không để đẩy tạ.",
        ),
    ),
    ex(
        SeedExerciseNames.DELT_BAND_LATERAL_RAISE, "Resistance Band Lateral Raise", MuscleGroup.DELTOIDS, ISOLATION, BEGINNER, "Dây kháng lực",
        muscles = listOf("Vai" to 85, "Cầu vai" to 15), sets = 3..3, reps = 15..20, rest = 30,
        steps = listOf(
            "Giẫm lên giữa dây kháng lực, mỗi tay cầm một đầu.",
            "Khuỷu tay hơi cong, nâng hai tay sang ngang tới ngang vai.",
            "Hạ chậm, không để dây kéo tay xuống.",
        ),
        mistakes = listOf(
            "Nhún vai khi nâng.",
            "Dây quá căng nên phải vung người.",
        ),
    ),

    // ---- Biceps ----
    ex(
        SeedExerciseNames.BICEPS_ALTERNATING_DB_CURL, "Alternating Dumbbell Curl", MuscleGroup.BICEPS, ISOLATION, BEGINNER, "Tạ đơn",
        muscles = listOf("Tay trước" to 80, "Cẳng tay" to 20), sets = 3..3, reps = 10..12, rest = 60,
        steps = listOf(
            "Đứng thẳng, mỗi tay một tạ đơn, lòng bàn tay hướng vào thân.",
            "Cuốn một tay lên, vừa cuốn vừa xoay lòng bàn tay ngửa lên.",
            "Siết tay trước ở đỉnh, hạ chậm rồi đổi tay.",
        ),
        mistakes = listOf(
            "Đưa khuỷu tay ra trước để nâng tạ.",
            "Lắc người tạo đà.",
        ),
    ),
    ex(
        SeedExerciseNames.BICEPS_CROSS_BODY_HAMMER_CURL, "Cross-Body Hammer Curl", MuscleGroup.BICEPS, ISOLATION, BEGINNER, "Tạ đơn",
        muscles = listOf("Tay trước" to 60, "Cẳng tay" to 40), sets = 3..3, reps = 10..12, rest = 60,
        steps = listOf(
            "Đứng thẳng, cầm tạ đơn kiểu búa (lòng bàn tay hướng vào thân).",
            "Cuốn tạ chéo qua thân về phía vai đối diện.",
            "Hạ chậm, đổi tay.",
        ),
        mistakes = listOf(
            "Xoay người theo tạ.",
            "Thả tạ rơi tự do khi hạ.",
        ),
    ),
    ex(
        SeedExerciseNames.BICEPS_SPIDER_CURL, "Spider Curl", MuscleGroup.BICEPS, ISOLATION, INTERMEDIATE, "Tạ đòn + ghế nghiêng",
        muscles = listOf("Tay trước" to 85, "Cẳng tay" to 15), sets = 3..3, reps = 10..12, rest = 60,
        steps = listOf(
            "Nằm sấp trên ghế nghiêng 45 độ, tay buông thẳng xuống, nắm đòn hoặc thanh EZ ngửa tay.",
            "Cuốn đòn lên, khuỷu tay giữ cố định, không đưa ra trước.",
            "Siết ở đỉnh, hạ chậm tới khi tay thẳng.",
        ),
        mistakes = listOf(
            "Nhấc ngực khỏi ghế để giật đòn.",
            "Hạ không hết tầm.",
        ),
    ),
    ex(
        SeedExerciseNames.BICEPS_CABLE_PREACHER_CURL, "Cable Preacher Curl", MuscleGroup.BICEPS, ISOLATION, BEGINNER, "Máy cáp + ghế Scott",
        muscles = listOf("Tay trước" to 85, "Cẳng tay" to 15), sets = 3..3, reps = 10..15, rest = 60,
        steps = listOf(
            "Đặt ghế Scott trước ròng rọc thấp, gắn thanh thẳng hoặc EZ.",
            "Tì mặt sau bắp tay lên đệm, nắm thanh ngửa tay.",
            "Cuốn thanh lên tới khi cẳng tay gần thẳng đứng, siết 1 giây.",
            "Hạ chậm tới khi tay gần thẳng.",
        ),
        mistakes = listOf(
            "Nhấc khuỷu tay khỏi đệm.",
            "Duỗi khóa cứng khuỷu ở dưới.",
        ),
    ),
    ex(
        SeedExerciseNames.BICEPS_HIGH_CABLE_CURL, "High Cable Curl", MuscleGroup.BICEPS, ISOLATION, INTERMEDIATE, "Máy cáp",
        muscles = listOf("Tay trước" to 90, "Cẳng tay" to 10), sets = 3..3, reps = 12..15, rest = 45,
        steps = listOf(
            "Đặt hai ròng rọc cao ngang vai, đứng giữa, mỗi tay cầm một tay cáp, tay dang ngang.",
            "Giữ bắp tay song song sàn, cuốn tay cầm về phía tai.",
            "Siết như tư thế khoe cơ tay, duỗi về chậm.",
        ),
        mistakes = listOf(
            "Hạ khuỷu tay xuống khi cuốn.",
            "Ngả người về trước để kéo.",
        ),
    ),
    ex(
        SeedExerciseNames.BICEPS_DB_PREACHER_CURL, "One-Arm Dumbbell Preacher Curl", MuscleGroup.BICEPS, ISOLATION, BEGINNER, "Tạ đơn + ghế Scott",
        muscles = listOf("Tay trước" to 85, "Cẳng tay" to 15), sets = 3..3, reps = 10..12, rest = 60,
        steps = listOf(
            "Ngồi ghế Scott, tì mặt sau bắp tay lên đệm, một tay cầm tạ đơn ngửa tay.",
            "Cuốn tạ lên, siết tay trước ở đỉnh.",
            "Hạ chậm tới khi tay gần thẳng, tập hết số lần rồi đổi tay.",
        ),
        mistakes = listOf(
            "Thả tạ rơi nhanh ở nửa dưới — đây là đoạn dễ chấn thương nhất.",
            "Gập cổ tay để nâng tạ.",
        ),
    ),
    ex(
        SeedExerciseNames.BICEPS_BAND_CURL, "Resistance Band Curl", MuscleGroup.BICEPS, ISOLATION, BEGINNER, "Dây kháng lực",
        muscles = listOf("Tay trước" to 85, "Cẳng tay" to 15), sets = 3..3, reps = 12..20, rest = 45,
        steps = listOf(
            "Giẫm lên giữa dây kháng lực, mỗi tay cầm một đầu, lòng bàn tay ngửa.",
            "Khuỷu tay sát hông, cuốn hai tay lên vai.",
            "Siết 1 giây, hạ chậm.",
        ),
        mistakes = listOf(
            "Đưa khuỷu tay ra trước.",
            "Thả tay nhanh để dây tự kéo xuống.",
        ),
    ),
    ex(
        SeedExerciseNames.BICEPS_DRAG_CURL, "Barbell Drag Curl", MuscleGroup.BICEPS, ISOLATION, INTERMEDIATE, "Tạ đòn",
        muscles = listOf("Tay trước" to 85, "Cẳng tay" to 15), sets = 3..3, reps = 8..12, rest = 60,
        steps = listOf(
            "Đứng thẳng, nắm đòn ngửa tay rộng bằng vai.",
            "Kéo khuỷu tay ra sau, cho đòn trượt sát dọc bụng lên ngực.",
            "Siết tay trước ở đỉnh, hạ đòn theo đường cũ.",
        ),
        mistakes = listOf(
            "Đưa đòn ra xa thân như cuốn tạ thường.",
            "Nhún vai khi kéo.",
        ),
    ),

    // ---- Triceps ----
    ex(
        SeedExerciseNames.TRICEPS_DIAMOND_PUSHUP, "Diamond Push-Up", MuscleGroup.TRICEPS, COMPOUND, INTERMEDIATE, "Không thiết bị",
        muscles = listOf("Tay sau" to 55, "Ngực" to 30, "Vai" to 15), sets = 3..3, reps = 6..12, rest = 60,
        steps = listOf(
            "Chống tay dưới ngực, hai ngón cái và ngón trỏ chạm nhau thành hình thoi.",
            "Thân thẳng từ đầu tới gót, siết bụng.",
            "Hạ ngực xuống gần tay, khuỷu tay sát thân.",
            "Đẩy lên, thở ra. Khó quá thì chống gối.",
        ),
        mistakes = listOf(
            "Dang khuỷu tay ra hai bên.",
            "Võng hông.",
        ),
    ),
    ex(
        SeedExerciseNames.TRICEPS_SEATED_DB_OVERHEAD, "Seated Two-Arm Dumbbell Overhead Extension", MuscleGroup.TRICEPS, ISOLATION, BEGINNER, "Tạ đơn + ghế",
        muscles = listOf("Tay sau" to 90, "Vai" to 10), sets = 3..3, reps = 10..12, rest = 60,
        steps = listOf(
            "Ngồi ghế có tựa lưng, hai tay ôm một đầu tạ đơn đưa thẳng lên trên đầu.",
            "Giữ bắp tay sát tai, hạ tạ ra sau đầu tới khi khuỷu gập khoảng 90 độ.",
            "Duỗi tay đẩy tạ lên lại, thở ra.",
        ),
        mistakes = listOf(
            "Dang khuỷu tay rộng ra ngoài.",
            "Ưỡn lưng khi đẩy.",
        ),
    ),
    ex(
        SeedExerciseNames.TRICEPS_SINGLE_ARM_CABLE_EXTENSION, "Single-Arm Cable Triceps Extension", MuscleGroup.TRICEPS, ISOLATION, BEGINNER, "Máy cáp",
        muscles = listOf("Tay sau" to 100), sets = 3..3, reps = 12..15, rest = 45,
        steps = listOf(
            "Đặt ròng rọc cao, một tay nắm tay cáp đơn.",
            "Khuỷu tay sát thân, duỗi tay đẩy cáp xuống tới khi thẳng.",
            "Siết tay sau 1 giây, đưa về chậm, tập hết rồi đổi tay.",
        ),
        mistakes = listOf(
            "Khuỷu tay trôi ra trước khi đưa về.",
            "Nghiêng người dồn trọng lượng vào cáp.",
        ),
    ),
    ex(
        SeedExerciseNames.TRICEPS_REVERSE_GRIP_PUSHDOWN, "Reverse-Grip Triceps Pushdown", MuscleGroup.TRICEPS, ISOLATION, BEGINNER, "Máy cáp",
        muscles = listOf("Tay sau" to 90, "Cẳng tay" to 10), sets = 3..3, reps = 12..15, rest = 45,
        steps = listOf(
            "Gắn thanh thẳng ở ròng rọc cao, nắm ngửa tay rộng bằng vai.",
            "Khuỷu tay sát hông, đẩy thanh xuống tới khi tay thẳng.",
            "Đưa về chậm tới ngang ngực dưới.",
        ),
        mistakes = listOf(
            "Dùng tạ nặng làm cổ tay bị bẻ ngược.",
            "Khuỷu tay rời khỏi thân.",
        ),
    ),
    ex(
        SeedExerciseNames.TRICEPS_VBAR_PUSHDOWN, "V-Bar Triceps Pushdown", MuscleGroup.TRICEPS, ISOLATION, BEGINNER, "Máy cáp",
        muscles = listOf("Tay sau" to 100), sets = 3..4, reps = 10..12, rest = 60,
        steps = listOf(
            "Gắn thanh chữ V ở ròng rọc cao, nắm hai bên thanh.",
            "Hơi nghiêng người về trước, khuỷu tay sát thân.",
            "Đẩy thanh xuống tới khi tay thẳng, siết tay sau.",
            "Đưa về chậm, khuỷu tay không nhích lên.",
        ),
        mistakes = listOf(
            "Dùng vai và thân đè thanh xuống.",
            "Để thanh đi quá cao, khuỷu bay ra trước.",
        ),
    ),
    ex(
        SeedExerciseNames.TRICEPS_JM_PRESS, "JM Press", MuscleGroup.TRICEPS, COMPOUND, ADVANCED, "Tạ đòn + ghế",
        muscles = listOf("Tay sau" to 70, "Ngực" to 20, "Vai" to 10), sets = 3..3, reps = 8..10, rest = 90,
        steps = listOf(
            "Nằm ghế phẳng, nắm đòn hẹp hơn vai như đẩy ngực tay hẹp.",
            "Hạ đòn bằng cách gập khuỷu, cho đòn đi về phía cằm, khuỷu tay hướng về chân.",
            "Dừng khi đòn cách cằm vài cm, đẩy lên bằng tay sau.",
        ),
        mistakes = listOf(
            "Dùng tạ nặng khi chưa quen đường đi của đòn.",
            "Dang khuỷu tay ra hai bên.",
        ),
    ),
    ex(
        SeedExerciseNames.TRICEPS_BAND_PUSHDOWN, "Resistance Band Triceps Pushdown", MuscleGroup.TRICEPS, ISOLATION, BEGINNER, "Dây kháng lực",
        muscles = listOf("Tay sau" to 100), sets = 3..3, reps = 15..20, rest = 30,
        steps = listOf(
            "Móc dây kháng lực lên cao (khung cửa, xà), nắm hai đầu dây.",
            "Khuỷu tay sát hông, duỗi tay đẩy dây xuống tới khi thẳng.",
            "Đưa về chậm.",
        ),
        mistakes = listOf(
            "Móc dây không chắc.",
            "Khuỷu tay rời khỏi thân.",
        ),
    ),

    // ---- Forearm ----
    ex(
        SeedExerciseNames.FOREARM_DEAD_HANG, "Dead Hang", MuscleGroup.FOREARM, ISOLATION, BEGINNER, "Xà đơn",
        muscles = listOf("Cẳng tay" to 70, "Xô" to 20, "Vai" to 10), sets = 3..3, reps = 1..1, rest = 60,
        steps = listOf(
            "Nắm xà úp tay rộng bằng vai, treo người, chân rời đất.",
            "Thả lỏng vai hoặc kéo nhẹ bả vai xuống, thở đều.",
            "Giữ 20–60 giây, tăng dần theo tuần.",
        ),
        mistakes = listOf(
            "Đung đưa người.",
            "Nhảy xuống đột ngột — hãy hạ chân xuống bục.",
        ),
    ),
    ex(
        SeedExerciseNames.FOREARM_REVERSE_PLATE_CURL, "Reverse Plate Curl", MuscleGroup.FOREARM, ISOLATION, BEGINNER, "Đĩa tạ",
        muscles = listOf("Cẳng tay" to 70, "Tay trước" to 30), sets = 3..3, reps = 12..15, rest = 45,
        steps = listOf(
            "Đứng thẳng, hai tay kẹp hai bên một đĩa tạ, lòng bàn tay úp.",
            "Khuỷu tay sát hông, cuốn đĩa lên ngang ngực.",
            "Hạ chậm về trước đùi.",
        ),
        mistakes = listOf(
            "Dùng đĩa quá nặng, phải vung lưng.",
            "Gập cổ tay xuống khi cuốn.",
        ),
    ),
)
