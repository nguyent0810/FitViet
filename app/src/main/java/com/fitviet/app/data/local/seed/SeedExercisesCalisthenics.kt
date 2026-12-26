package com.fitviet.app.data.local.seed

import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.domain.ExerciseDifficulty.ADVANCED
import com.fitviet.app.domain.ExerciseDifficulty.BEGINNER
import com.fitviet.app.domain.ExerciseDifficulty.INTERMEDIATE
import com.fitviet.app.domain.MovementType.COMPOUND
import com.fitviet.app.domain.MovementType.ISOLATION
import com.fitviet.app.domain.MuscleGroup

/**
 * W3-F — stable keys of the calisthenics exercises the skill trees ([com.fitviet.app.domain.skills])
 * need and the library did not have. Same rule as [SeedExerciseNames]: the seeder matches by
 * `nameVi`, so never rename one (it would insert a duplicate on existing installs).
 */
object CalisthenicsExerciseNames {
    const val PULL_SCAPULAR = "Kéo bả vai trên xà"
    const val PULL_NEGATIVE = "Kéo xà hạ chậm"
    const val PULL_BAND_ASSISTED = "Kéo xà có dây hỗ trợ"
    const val PULL_CHEST_TO_BAR = "Kéo xà ngực chạm xà"
    const val PULL_L_SIT = "Kéo xà chữ L"
    const val PUSH_ARCHER = "Hít đất lệch tay (Archer)"
    const val DIP_SUPPORT_HOLD = "Giữ người trên xà kép"
    const val DIP_NEGATIVE = "Dip hạ chậm"
    const val DIP_STRAIGHT_BAR = "Dip xà đơn"
    const val HS_ELEVATED_PIKE = "Hít đất chữ V gác chân"
    const val HS_WALL_HOLD = "Trồng chuối dựa tường"
    const val HS_WALL_PUSHUP = "Hít đất trồng chuối dựa tường"
    const val HS_FREESTANDING = "Trồng chuối tự do"
    const val PISTOL_BOX = "Squat một chân xuống ghế"
    const val PISTOL_ASSISTED = "Squat một chân có bám"
    const val PISTOL = "Squat một chân (Pistol)"
    const val CORE_TUCK_L_SIT = "L-sit co gối"
    const val CORE_L_SIT = "L-sit"
    const val MU_NEGATIVE = "Muscle-up hạ chậm"
    const val MU_BAR = "Muscle-up trên xà"
    const val FL_TUCK = "Front lever co gối"
    const val FL_ADVANCED_TUCK = "Front lever co gối duỗi lưng"
    const val FL_ONE_LEG = "Front lever một chân"
}

/**
 * W3-F library additions for park and bar training (onboarding's "Xà, công viên"). Written for this
 * app in everyday Vietnamese; progressions follow common public calisthenics practice (see the
 * skill-tree sources on the credits screen). No third-party text is copied.
 *
 * Holds keep `reps = 1..1` like the existing Dead Hang/Hollow Hold entries; their steps say how
 * long to hold. These exercises are kept out of the plan generator's pool
 * ([com.fitviet.app.domain.skills.SkillCatalog.skillOnlyExerciseNames]): they are reached through
 * a skill tree, not handed to a beginner by a generated plan.
 */
internal object SeedExercisesCalisthenics {
    val exercises: List<ExerciseEntity> by lazy { pulls + pushes + legsAndCore + levers }
}

private val pulls: List<ExerciseEntity> = listOf(
    ex(
        CalisthenicsExerciseNames.PULL_SCAPULAR, "Scapular Pull-Up", MuscleGroup.BACK, ISOLATION, BEGINNER, "Xà đơn",
        muscles = listOf("Lưng giữa" to 45, "Xô" to 35, "Cẳng tay" to 20), sets = 3..3, reps = 8..12, rest = 60,
        steps = listOf(
            "Treo người trên xà, tay thẳng, nắm rộng bằng vai.",
            "Giữ khuỷu tay thẳng, kéo hai bả vai xuống và ép về sau, người nhích lên vài phân.",
            "Dừng một nhịp ở trên rồi thả bả vai về chậm, vẫn giữ tay nắm chắc.",
        ),
        mistakes = listOf(
            "Gập khuỷu tay để kéo — động tác chỉ đến từ bả vai.",
            "Thả rơi bả vai đột ngột ở cuối mỗi lần.",
        ),
    ),
    ex(
        CalisthenicsExerciseNames.PULL_NEGATIVE, "Negative Pull-Up", MuscleGroup.BACK, COMPOUND, BEGINNER, "Xà đơn",
        muscles = listOf("Xô" to 55, "Tay trước" to 30, "Lưng giữa" to 15), sets = 3..4, reps = 3..6, rest = 90,
        steps = listOf(
            "Đứng lên ghế hoặc bật nhảy để cằm qua xà, tay nắm úp rộng hơn vai một chút.",
            "Siết bụng, khép bả vai, rồi hạ người thật chậm trong 3–5 giây tới khi tay thẳng.",
            "Chạm chân xuống ghế, lên lại vị trí trên và lặp lại.",
        ),
        mistakes = listOf(
            "Rơi nhanh ở nửa dưới — chậm đều suốt cả quãng.",
            "Nhảy lên quá mạnh làm giật vai.",
        ),
    ),
    ex(
        CalisthenicsExerciseNames.PULL_BAND_ASSISTED, "Band-Assisted Pull-Up", MuscleGroup.BACK, COMPOUND, BEGINNER, "Dây kháng lực",
        muscles = listOf("Xô" to 55, "Tay trước" to 30, "Lưng giữa" to 15), sets = 3..4, reps = 5..10, rest = 90,
        steps = listOf(
            "Móc dây kháng lực chắc vào giữa xà, đặt một gối hoặc bàn chân vào vòng dây.",
            "Treo người tay thẳng, kéo bả vai xuống rồi kéo người lên tới khi cằm qua xà.",
            "Hạ người có kiểm soát tới khi tay thẳng hoàn toàn. Mạnh dần thì đổi dây nhẹ hơn.",
        ),
        mistakes = listOf(
            "Để dây bật người lên ở đáy thay vì tự kéo.",
            "Dây móc lỏng hoặc dây đã nứt — kiểm tra trước mỗi buổi.",
        ),
    ),
    ex(
        CalisthenicsExerciseNames.PULL_CHEST_TO_BAR, "Chest-to-Bar Pull-Up", MuscleGroup.BACK, COMPOUND, ADVANCED, "Xà đơn",
        muscles = listOf("Xô" to 50, "Lưng giữa" to 25, "Tay trước" to 25), sets = 3..4, reps = 3..6, rest = 120,
        steps = listOf(
            "Treo người, tay nắm úp rộng hơn vai, siết bụng và mông.",
            "Kéo mạnh và nhanh, đưa ngực trên chạm xà, khuỷu tay kéo xuống về phía hông.",
            "Hạ chậm về tay thẳng trước lần kế tiếp.",
        ),
        mistakes = listOf(
            "Đánh đu người hoặc đá chân lấy đà.",
            "Rút ngắn quãng: chỉ lên tới cằm rồi dừng.",
        ),
    ),
    ex(
        CalisthenicsExerciseNames.PULL_L_SIT, "L-Sit Pull-Up", MuscleGroup.BACK, COMPOUND, ADVANCED, "Xà đơn",
        muscles = listOf("Xô" to 45, "Bụng" to 30, "Tay trước" to 25), sets = 3..3, reps = 3..6, rest = 120,
        steps = listOf(
            "Treo người, nâng hai chân thẳng ra trước tới ngang hông thành chữ L.",
            "Giữ chân ở yên, kéo người lên tới khi cằm qua xà.",
            "Hạ chậm về tay thẳng, chân vẫn giữ chữ L suốt cả set.",
        ),
        mistakes = listOf(
            "Chân tụt dần xuống khi mệt — co gối lại còn hơn để chân rơi.",
            "Lắc người lấy đà.",
        ),
    ),
    ex(
        CalisthenicsExerciseNames.MU_NEGATIVE, "Negative Muscle-Up", MuscleGroup.BACK, COMPOUND, ADVANCED, "Xà đơn",
        muscles = listOf("Xô" to 40, "Tay sau" to 25, "Ngực" to 20, "Tay trước" to 15), sets = 3..3, reps = 2..4, rest = 120,
        steps = listOf(
            "Dùng ghế hoặc xà thấp để lên vị trí chống thẳng tay phía trên xà.",
            "Hạ chậm qua tư thế dip, rồi vòng ngực qua xà về tư thế cằm trên xà.",
            "Tiếp tục hạ chậm tới tay thẳng. Mỗi lần 4–6 giây.",
        ),
        mistakes = listOf(
            "Thả rơi ở đoạn chuyển qua xà — chỗ này cần kiểm soát nhất.",
            "Tập khi khuỷu tay hoặc vai đang đau.",
        ),
    ),
    ex(
        CalisthenicsExerciseNames.MU_BAR, "Bar Muscle-Up", MuscleGroup.BACK, COMPOUND, ADVANCED, "Xà đơn",
        muscles = listOf("Xô" to 40, "Tay sau" to 25, "Ngực" to 20, "Tay trước" to 15), sets = 3..5, reps = 1..5, rest = 150,
        steps = listOf(
            "Treo người, tay nắm úp rộng bằng vai, có thể nắm sâu (cổ tay trên xà).",
            "Kéo mạnh để xà về sát bụng dưới, đồng thời ngả vai về trước qua xà.",
            "Chuyển nhanh sang tư thế dip trên xà rồi đẩy thẳng tay. Hạ có kiểm soát.",
        ),
        mistakes = listOf(
            "Kéo lên một tay trước một tay sau (gà bới) — dễ đau vai.",
            "Đá chân quá mạnh thay vì kéo đủ cao.",
        ),
    ),
)

private val pushes: List<ExerciseEntity> = listOf(
    ex(
        CalisthenicsExerciseNames.PUSH_ARCHER, "Archer Push-Up", MuscleGroup.CHEST, COMPOUND, ADVANCED, "Không thiết bị",
        muscles = listOf("Ngực" to 50, "Tay sau" to 25, "Vai trước" to 25), sets = 3..3, reps = 4..8, rest = 90,
        steps = listOf(
            "Chống tay rất rộng, mũi tay hơi xoay ra, thân thẳng như tư thế hít đất.",
            "Hạ người về phía một tay, tay kia duỗi thẳng sang bên như kéo cung.",
            "Đẩy lên, rồi đổi bên. Mỗi bên tính một lần.",
        ),
        mistakes = listOf(
            "Võng lưng hoặc chổng mông.",
            "Tay duỗi bị gập lại để đỡ bớt — giảm quãng hạ thay vì gập tay.",
        ),
    ),
    ex(
        CalisthenicsExerciseNames.DIP_SUPPORT_HOLD, "Parallel Bar Support Hold", MuscleGroup.TRICEPS, ISOLATION, BEGINNER, "Xà kép",
        muscles = listOf("Tay sau" to 45, "Vai" to 30, "Ngực" to 25), sets = 3..3, reps = 1..1, rest = 60,
        steps = listOf(
            "Chống hai tay lên xà kép, nhấc người lên tới khi tay thẳng.",
            "Đẩy vai xuống xa tai, ngực mở, thân thẳng, chân khép.",
            "Giữ 20–30 giây, thở đều, rồi bước xuống nhẹ nhàng.",
        ),
        mistakes = listOf(
            "Vai rụt lên sát tai.",
            "Khuỷu tay khoá quá căng làm đau khớp.",
        ),
    ),
    ex(
        CalisthenicsExerciseNames.DIP_NEGATIVE, "Negative Dip", MuscleGroup.TRICEPS, COMPOUND, BEGINNER, "Xà kép",
        muscles = listOf("Tay sau" to 45, "Ngực" to 35, "Vai trước" to 20), sets = 3..4, reps = 3..6, rest = 90,
        steps = listOf(
            "Lên tư thế chống thẳng tay trên xà kép.",
            "Người hơi ngả trước, hạ chậm trong 3–5 giây tới khi vai ngang khuỷu tay.",
            "Đặt chân xuống, lên lại tư thế chống và lặp lại.",
        ),
        mistakes = listOf(
            "Hạ quá sâu khi vai trước đang đau.",
            "Khuỷu tay bung rộng ra hai bên.",
        ),
    ),
    ex(
        CalisthenicsExerciseNames.DIP_STRAIGHT_BAR, "Straight Bar Dip", MuscleGroup.TRICEPS, COMPOUND, ADVANCED, "Xà đơn",
        muscles = listOf("Tay sau" to 45, "Ngực" to 35, "Vai trước" to 20), sets = 3..4, reps = 5..10, rest = 90,
        steps = listOf(
            "Chống thẳng tay phía trên xà đơn, xà ở ngang hông, chân hơi ra trước.",
            "Gập khuỷu tay, hạ ngực về phía xà tới khi xà chạm gần bụng trên.",
            "Đẩy thẳng tay về vị trí đầu, giữ thân chắc.",
        ),
        mistakes = listOf(
            "Người bật ra sau khỏi xà — chân đưa trước để cân bằng.",
            "Hạ quá nhanh, dồn lực vào vai trước.",
        ),
    ),
    ex(
        CalisthenicsExerciseNames.HS_ELEVATED_PIKE, "Feet-Elevated Pike Push-Up", MuscleGroup.DELTOIDS, COMPOUND, INTERMEDIATE, "Ghế/bục",
        muscles = listOf("Vai" to 60, "Tay sau" to 30, "Ngực" to 10), sets = 3..4, reps = 5..10, rest = 90,
        steps = listOf(
            "Gác mũi chân lên ghế, đi tay lại gần để hông cao, thân trên gần thẳng đứng.",
            "Gập khuỷu tay, hạ đỉnh đầu về điểm trước hai bàn tay một chút.",
            "Đẩy sàn về tay thẳng, giữ hông cao suốt set.",
        ),
        mistakes = listOf(
            "Khuỷu tay bung rộng ngang vai.",
            "Ghế trơn hoặc không chắc — đặt sát tường.",
        ),
    ),
    ex(
        CalisthenicsExerciseNames.HS_WALL_HOLD, "Wall Handstand Hold", MuscleGroup.DELTOIDS, ISOLATION, INTERMEDIATE, "Không thiết bị",
        muscles = listOf("Vai" to 55, "Bụng" to 25, "Tay sau" to 20), sets = 3..3, reps = 1..1, rest = 90,
        steps = listOf(
            "Quay lưng vào tường, chống tay cách tường một gang, đi chân lên tường từng bước (hoặc đá lên).",
            "Tay thẳng, đẩy vai lên về phía tai, siết bụng và mông cho người thẳng.",
            "Giữ 20–45 giây, rồi đi chân xuống từ từ.",
        ),
        mistakes = listOf(
            "Võng lưng thành hình quả chuối.",
            "Tập trên sàn trơn hoặc gần đồ vật cứng.",
        ),
    ),
    ex(
        CalisthenicsExerciseNames.HS_WALL_PUSHUP, "Wall Handstand Push-Up", MuscleGroup.DELTOIDS, COMPOUND, ADVANCED, "Không thiết bị",
        muscles = listOf("Vai" to 60, "Tay sau" to 30, "Cầu vai" to 10), sets = 3..4, reps = 2..6, rest = 120,
        steps = listOf(
            "Lên trồng chuối dựa tường, tay rộng hơn vai một chút; kê gối hoặc khăn gấp dưới đầu.",
            "Hạ chậm tới khi đỉnh đầu chạm nhẹ đệm, khuỷu tay hơi khép về trước.",
            "Đẩy thẳng tay về đầu. Chưa lên được thì chỉ hạ một phần quãng.",
        ),
        mistakes = listOf(
            "Thả rơi đầu xuống sàn — luôn có đệm và hạ có kiểm soát.",
            "Ép cổ khi đầu chạm đệm.",
        ),
    ),
    ex(
        CalisthenicsExerciseNames.HS_FREESTANDING, "Freestanding Handstand", MuscleGroup.DELTOIDS, ISOLATION, ADVANCED, "Không thiết bị",
        muscles = listOf("Vai" to 50, "Bụng" to 30, "Cẳng tay" to 20), sets = 3..5, reps = 1..1, rest = 90,
        steps = listOf(
            "Chọn chỗ trống, nền phẳng không trơn. Học cách thoát trước: xoay hông, bước một chân xuống.",
            "Đá nhẹ lên trồng chuối, tay thẳng, người thẳng một đường.",
            "Giữ thăng bằng bằng các ngón tay ấn sàn. Giữ 5–15 giây, tăng dần.",
        ),
        mistakes = listOf(
            "Đá quá mạnh rồi ngã ngửa — tập cách thoát cho tới khi thành phản xạ.",
            "Gập vai, đầu rụt ra sau.",
        ),
    ),
)

private val legsAndCore: List<ExerciseEntity> = listOf(
    ex(
        CalisthenicsExerciseNames.PISTOL_BOX, "Box Pistol Squat", MuscleGroup.LEGS, COMPOUND, INTERMEDIATE, "Ghế",
        muscles = listOf("Đùi trước" to 55, "Mông" to 35, "Bắp chân" to 10), sets = 3..3, reps = 5..8, rest = 90,
        steps = listOf(
            "Đứng trước ghế bằng một chân, chân kia duỗi thẳng ra trước, hai tay đưa trước để cân bằng.",
            "Ngồi chậm xuống ghế bằng chân trụ, gót chân bám sàn.",
            "Đứng lên bằng một chân, không đung đưa. Ghế thấp dần khi khoẻ hơn.",
        ),
        mistakes = listOf(
            "Đầu gối đổ vào trong — giữ gối cùng hướng mũi chân.",
            "Thả phịch xuống ghế thay vì ngồi xuống có kiểm soát.",
        ),
    ),
    ex(
        CalisthenicsExerciseNames.PISTOL_ASSISTED, "Assisted Pistol Squat", MuscleGroup.LEGS, COMPOUND, INTERMEDIATE, "Không thiết bị",
        muscles = listOf("Đùi trước" to 55, "Mông" to 35, "Bắp chân" to 10), sets = 3..3, reps = 5..8, rest = 90,
        steps = listOf(
            "Đứng một chân cạnh cột, khung cửa hoặc xà thấp, một tay bám nhẹ.",
            "Ngồi xuống hết cỡ bằng chân trụ, chân kia duỗi thẳng ra trước.",
            "Đứng lên chủ yếu bằng chân, tay chỉ đỡ phần thiếu.",
        ),
        mistakes = listOf(
            "Kéo tay quá nhiều, chân không làm việc.",
            "Gót chân nhấc khỏi sàn ở đáy.",
        ),
    ),
    ex(
        CalisthenicsExerciseNames.PISTOL, "Pistol Squat", MuscleGroup.LEGS, COMPOUND, ADVANCED, "Không thiết bị",
        muscles = listOf("Đùi trước" to 55, "Mông" to 30, "Bụng" to 15), sets = 3..3, reps = 3..8, rest = 120,
        steps = listOf(
            "Đứng một chân, chân kia duỗi thẳng ra trước, tay đưa trước ngang vai.",
            "Ngồi xuống chậm tới khi đùi sau chạm bắp chân, gót chân vẫn bám sàn.",
            "Đứng lên không bám, thân hơi đổ trước để giữ thăng bằng. Đổi chân.",
        ),
        mistakes = listOf(
            "Gối đổ vào trong hoặc gối đau nhói — quay lại bậc có hỗ trợ.",
            "Bật nảy ở đáy.",
        ),
    ),
    ex(
        CalisthenicsExerciseNames.CORE_TUCK_L_SIT, "Tuck L-Sit", MuscleGroup.ABS, ISOLATION, INTERMEDIATE, "Xà kép",
        muscles = listOf("Bụng" to 50, "Háng" to 25, "Tay sau" to 25), sets = 3..3, reps = 1..1, rest = 60,
        steps = listOf(
            "Chống thẳng tay trên xà kép thấp (hoặc hai ghế chắc), vai đẩy xuống.",
            "Co hai gối lên sát ngực, nhấc chân khỏi sàn.",
            "Giữ 10–20 giây, lưng không gù quá, thở đều.",
        ),
        mistakes = listOf(
            "Vai rụt lên tai.",
            "Ghế kê không chắc chắn.",
        ),
    ),
    ex(
        CalisthenicsExerciseNames.CORE_L_SIT, "L-Sit", MuscleGroup.ABS, ISOLATION, ADVANCED, "Xà kép",
        muscles = listOf("Bụng" to 50, "Háng" to 30, "Tay sau" to 20), sets = 3..3, reps = 1..1, rest = 60,
        steps = listOf(
            "Chống thẳng tay trên xà kép thấp, vai đẩy xuống.",
            "Duỗi thẳng hai chân ra trước, ngang hông, mũi chân duỗi.",
            "Giữ 10–20 giây. Chưa giữ được thì duỗi một chân, chân kia co.",
        ),
        mistakes = listOf(
            "Gập gối để chân không chạm sàn — co hẳn về L-sit co gối còn hơn.",
            "Nín thở.",
        ),
    ),
)

private val levers: List<ExerciseEntity> = listOf(
    ex(
        CalisthenicsExerciseNames.FL_TUCK, "Tuck Front Lever", MuscleGroup.BACK, ISOLATION, ADVANCED, "Xà đơn",
        muscles = listOf("Xô" to 50, "Bụng" to 30, "Lưng giữa" to 20), sets = 3..5, reps = 1..1, rest = 90,
        steps = listOf(
            "Treo người, tay thẳng, nắm úp rộng bằng vai.",
            "Kéo bả vai xuống, đẩy tay thẳng về phía hông, co gối sát ngực, lật người tới khi lưng song song mặt đất.",
            "Giữ 5–15 giây, rồi hạ chân xuống có kiểm soát.",
        ),
        mistakes = listOf(
            "Gập khuỷu tay để giữ.",
            "Hông thấp hơn vai.",
        ),
    ),
    ex(
        CalisthenicsExerciseNames.FL_ADVANCED_TUCK, "Advanced Tuck Front Lever", MuscleGroup.BACK, ISOLATION, ADVANCED, "Xà đơn",
        muscles = listOf("Xô" to 50, "Bụng" to 30, "Lưng giữa" to 20), sets = 3..5, reps = 1..1, rest = 90,
        steps = listOf(
            "Từ front lever co gối, duỗi phẳng lưng, đùi mở ra xa ngực (gối vẫn gập).",
            "Giữ tay thẳng, hông ngang vai, lưng song song mặt đất.",
            "Giữ 5–10 giây.",
        ),
        mistakes = listOf(
            "Lưng cong tròn lại như front lever co gối.",
            "Gập khuỷu tay.",
        ),
    ),
    ex(
        CalisthenicsExerciseNames.FL_ONE_LEG, "One-Leg Front Lever", MuscleGroup.BACK, ISOLATION, ADVANCED, "Xà đơn",
        muscles = listOf("Xô" to 50, "Bụng" to 30, "Lưng giữa" to 20), sets = 3..5, reps = 1..1, rest = 120,
        steps = listOf(
            "Từ front lever co gối duỗi lưng, duỗi thẳng một chân ra, chân kia vẫn co.",
            "Giữ người một đường từ vai tới gót chân duỗi.",
            "Giữ 3–8 giây, đổi chân duỗi giữa các set.",
        ),
        mistakes = listOf(
            "Hông tụt xuống khi duỗi chân.",
            "Tập quá dày — gân tay cần nghỉ 48 giờ.",
        ),
    ),
)
