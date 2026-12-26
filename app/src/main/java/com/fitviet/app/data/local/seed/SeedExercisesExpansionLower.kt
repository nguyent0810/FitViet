package com.fitviet.app.data.local.seed

import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.domain.ExerciseDifficulty.BEGINNER
import com.fitviet.app.domain.ExerciseDifficulty.INTERMEDIATE
import com.fitviet.app.domain.MovementType.COMPOUND
import com.fitviet.app.domain.MovementType.ISOLATION
import com.fitviet.app.domain.MuscleGroup

/** Second half of [SeedExercisesExpansion]: legs, glutes, core, cardio, mobility, functional. */
internal fun lowerBodyAndCore(): List<ExerciseEntity> = legs + glutes + core + cardioMobilityFunctional

private val legs: List<ExerciseEntity> = listOf(
    ex(
        SeedExerciseNames.LEGS_HACK_SQUAT, "Machine Hack Squat", MuscleGroup.LEGS, COMPOUND, INTERMEDIATE, "Máy tập",
        muscles = listOf("Đùi trước" to 65, "Mông" to 25, "Đùi sau" to 10), sets = 3..4, reps = 8..12, rest = 120,
        steps = listOf(
            "Đứng vào máy, lưng và vai tựa sát đệm, bàn chân rộng bằng vai đặt giữa bàn đạp.",
            "Mở chốt an toàn, hạ người bằng cách gập gối tới khi đùi song song bàn đạp.",
            "Đạp cả bàn chân để đẩy người lên, không khóa cứng gối ở trên.",
            "Kết thúc hiệp thì cài lại chốt.",
        ),
        mistakes = listOf(
            "Nhấc gót khỏi bàn đạp.",
            "Để gối chụm vào trong khi đẩy lên.",
        ),
    ),
    ex(
        SeedExerciseNames.LEGS_SMITH_SQUAT, "Smith Machine Squat", MuscleGroup.LEGS, COMPOUND, BEGINNER, "Máy Smith",
        muscles = listOf("Đùi trước" to 55, "Mông" to 30, "Đùi sau" to 15), sets = 3..4, reps = 8..12, rest = 90,
        steps = listOf(
            "Đặt thanh lên cầu vai, bàn chân đặt hơi lên trước thanh một chút, rộng bằng vai.",
            "Xoay cổ tay mở chốt, siết bụng, ngực ưỡn.",
            "Ngồi xuống tới khi đùi song song sàn, gối hướng theo mũi chân.",
            "Đạp chân đứng lên, thở ra.",
        ),
        mistakes = listOf(
            "Đứng chân ngay dưới thanh khiến gối đẩy quá xa và lưng gập.",
            "Không cài chốt an toàn ở độ cao thấp hơn điểm sâu nhất.",
        ),
    ),
    ex(
        SeedExerciseNames.LEGS_BULGARIAN_SPLIT_SQUAT, "Dumbbell Bulgarian Split Squat", MuscleGroup.LEGS, COMPOUND, INTERMEDIATE, "Tạ đơn + ghế",
        muscles = listOf("Đùi trước" to 50, "Mông" to 40, "Đùi sau" to 10), sets = 3..3, reps = 8..12, rest = 90,
        steps = listOf(
            "Đứng quay lưng vào ghế, gác mu bàn chân sau lên ghế, mỗi tay một tạ đơn.",
            "Chân trước bước xa khoảng 60–80 cm, thân thẳng.",
            "Hạ người thẳng xuống tới khi đùi trước song song sàn.",
            "Đạp gót chân trước đứng lên. Tập hết số lần rồi đổi chân.",
        ),
        mistakes = listOf(
            "Đứng quá gần ghế khiến gối trước đẩy quá xa mũi chân.",
            "Dồn lực vào chân sau.",
        ),
    ),
    ex(
        SeedExerciseNames.LEGS_BODYWEIGHT_SQUAT, "Bodyweight Squat", MuscleGroup.LEGS, COMPOUND, BEGINNER, "Không thiết bị",
        muscles = listOf("Đùi trước" to 55, "Mông" to 35, "Đùi sau" to 10), sets = 3..4, reps = 15..20, rest = 45,
        steps = listOf(
            "Đứng rộng bằng vai, mũi chân hơi xoay ra, tay duỗi ra trước giữ thăng bằng.",
            "Đẩy hông ra sau và ngồi xuống như ngồi ghế, ngực ưỡn.",
            "Xuống tới khi đùi song song sàn hoặc thấp hơn nếu thoải mái.",
            "Đạp cả bàn chân đứng lên, siết mông ở trên.",
        ),
        mistakes = listOf(
            "Nhấc gót chân.",
            "Gối chụm vào trong khi đứng lên.",
        ),
    ),
    ex(
        SeedExerciseNames.LEGS_JUMP_SQUAT, "Jump Squat", MuscleGroup.LEGS, COMPOUND, INTERMEDIATE, "Không thiết bị",
        muscles = listOf("Đùi trước" to 50, "Mông" to 30, "Bắp chân" to 20), sets = 3..4, reps = 10..15, rest = 60,
        steps = listOf(
            "Đứng rộng bằng vai, ngồi xuống squat nửa chừng.",
            "Bật mạnh lên khỏi mặt đất, vung tay lên trợ lực.",
            "Tiếp đất nhẹ bằng nửa trước bàn chân rồi cả bàn chân, chùng gối hấp thụ lực.",
            "Ngồi xuống luôn cho lần bật tiếp theo.",
        ),
        mistakes = listOf(
            "Tiếp đất cứng chân, thẳng gối.",
            "Gối chụm vào khi tiếp đất.",
        ),
    ),
    ex(
        SeedExerciseNames.LEGS_BODYWEIGHT_REVERSE_LUNGE, "Bodyweight Reverse Lunge", MuscleGroup.LEGS, COMPOUND, BEGINNER, "Không thiết bị",
        muscles = listOf("Đùi trước" to 50, "Mông" to 40, "Đùi sau" to 10), sets = 3..3, reps = 10..12, rest = 45,
        steps = listOf(
            "Đứng thẳng, tay chống hông.",
            "Bước một chân ra sau, hạ người tới khi hai gối gập khoảng 90 độ.",
            "Đạp gót chân trước để đứng lên, thu chân về.",
            "Đổi chân luân phiên; mỗi chân tính một lần.",
        ),
        mistakes = listOf(
            "Gối sau đập xuống sàn.",
            "Thân đổ về trước.",
        ),
    ),
    ex(
        SeedExerciseNames.LEGS_DB_REVERSE_LUNGE, "Dumbbell Reverse Lunge", MuscleGroup.LEGS, COMPOUND, BEGINNER, "Tạ đơn",
        muscles = listOf("Đùi trước" to 50, "Mông" to 40, "Đùi sau" to 10), sets = 3..3, reps = 8..12, rest = 75,
        steps = listOf(
            "Đứng thẳng, mỗi tay một tạ đơn buông hai bên.",
            "Bước một chân ra sau, hạ gối sau xuống gần sàn.",
            "Đạp gót chân trước để đứng lên, thu chân về.",
            "Đổi chân luân phiên.",
        ),
        mistakes = listOf(
            "Bước quá ngắn khiến gối trước dồn ép.",
            "Lắc người sang hai bên.",
        ),
    ),
    ex(
        SeedExerciseNames.LEGS_WALKING_LUNGE, "Dumbbell Walking Lunge", MuscleGroup.LEGS, COMPOUND, INTERMEDIATE, "Tạ đơn",
        muscles = listOf("Đùi trước" to 45, "Mông" to 40, "Đùi sau" to 15), sets = 3..3, reps = 10..12, rest = 90,
        steps = listOf(
            "Cầm tạ đơn hai bên, đứng ở đầu một khoảng trống dài.",
            "Bước dài về trước, hạ người tới khi gối sau gần chạm sàn.",
            "Đạp chân trước đứng lên và bước chân sau lên luôn thành bước tiếp theo.",
            "Mỗi bước là một lần.",
        ),
        mistakes = listOf(
            "Bước quá ngắn, gối trước vượt xa mũi chân.",
            "Nhìn xuống chân, gù lưng.",
        ),
    ),
    ex(
        SeedExerciseNames.LEGS_DB_SQUAT, "Dumbbell Squat", MuscleGroup.LEGS, COMPOUND, BEGINNER, "Tạ đơn",
        muscles = listOf("Đùi trước" to 55, "Mông" to 35, "Đùi sau" to 10), sets = 3..4, reps = 10..15, rest = 75,
        steps = listOf(
            "Đứng rộng bằng vai, mỗi tay một tạ đơn buông hai bên.",
            "Đẩy hông ra sau, ngồi xuống tới khi đùi song song sàn, lưng thẳng.",
            "Đạp chân đứng lên, thở ra.",
        ),
        mistakes = listOf(
            "Gập lưng về trước.",
            "Chỉ ngồi xuống một phần tư.",
        ),
    ),
    ex(
        SeedExerciseNames.LEGS_DB_ROMANIAN_DEADLIFT, "Dumbbell Romanian Deadlift", MuscleGroup.LEGS, COMPOUND, BEGINNER, "Tạ đơn",
        muscles = listOf("Đùi sau" to 50, "Mông" to 35, "Lưng dưới" to 15), sets = 3..4, reps = 10..12, rest = 90,
        steps = listOf(
            "Đứng rộng bằng hông, hai tạ đơn trước đùi, gối hơi chùng.",
            "Đẩy hông ra sau, tạ trượt dọc đùi xuống ống chân, lưng thẳng.",
            "Dừng khi đùi sau căng (thường ngang giữa ống chân).",
            "Siết mông, đẩy hông lên trước để đứng thẳng.",
        ),
        mistakes = listOf(
            "Gập gối nhiều, biến thành deadlift thường.",
            "Cong lưng để hạ tạ thấp hơn.",
        ),
    ),
    ex(
        SeedExerciseNames.LEGS_WALL_SIT, "Wall Sit", MuscleGroup.LEGS, ISOLATION, BEGINNER, "Không thiết bị",
        muscles = listOf("Đùi trước" to 75, "Mông" to 25), sets = 3..3, reps = 1..1, rest = 45,
        steps = listOf(
            "Đứng tựa lưng vào tường, bàn chân cách tường khoảng 50 cm.",
            "Trượt lưng xuống tới khi đùi song song sàn, gối gập 90 độ.",
            "Giữ 30–60 giây, thở đều.",
        ),
        mistakes = listOf(
            "Gối vượt quá mũi chân.",
            "Chống tay lên đùi.",
        ),
    ),
    ex(
        SeedExerciseNames.LEGS_STANDING_LEG_CURL, "Standing Leg Curl", MuscleGroup.LEGS, ISOLATION, BEGINNER, "Máy tập",
        muscles = listOf("Đùi sau" to 85, "Bắp chân" to 15), sets = 3..3, reps = 10..15, rest = 60,
        steps = listOf(
            "Đứng vào máy, đệm chân đặt ngay trên gót chân sau, tay bám tay cầm.",
            "Gập gối kéo gót về phía mông.",
            "Siết đùi sau 1 giây, hạ chậm. Tập hết rồi đổi chân.",
        ),
        mistakes = listOf(
            "Ưỡn lưng, đẩy hông ra trước để kéo.",
            "Thả chân rơi nhanh.",
        ),
    ),
    ex(
        SeedExerciseNames.LEGS_NARROW_LEG_PRESS, "Narrow-Stance Leg Press", MuscleGroup.LEGS, COMPOUND, BEGINNER, "Máy đạp đùi",
        muscles = listOf("Đùi trước" to 75, "Mông" to 15, "Đùi sau" to 10), sets = 3..4, reps = 10..12, rest = 90,
        steps = listOf(
            "Ngồi máy đạp đùi, đặt hai bàn chân hẹp (cách nhau khoảng một nắm tay) ở giữa bàn đạp.",
            "Mở chốt, hạ bàn đạp tới khi gối gập khoảng 90 độ.",
            "Đạp bàn đạp lên, không khóa cứng gối.",
        ),
        mistakes = listOf(
            "Hạ quá sâu khiến mông cuộn khỏi đệm.",
            "Đẩy bằng mũi chân, gót bị nhấc.",
        ),
    ),
    ex(
        SeedExerciseNames.LEGS_LEG_PRESS_CALF_RAISE, "Leg Press Calf Raise", MuscleGroup.LEGS, ISOLATION, BEGINNER, "Máy đạp đùi",
        muscles = listOf("Bắp chân" to 100), sets = 3..4, reps = 12..20, rest = 45,
        steps = listOf(
            "Ngồi máy đạp đùi, đặt nửa trước bàn chân ở mép dưới bàn đạp, chân gần thẳng.",
            "Không mở chốt an toàn nếu máy cho phép, chỉ dùng cổ chân.",
            "Đẩy mũi chân để duỗi cổ chân hết mức, giữ 1 giây.",
            "Hạ gót về chậm để bắp chân giãn hết.",
        ),
        mistakes = listOf(
            "Gập duỗi gối thay vì chỉ dùng cổ chân.",
            "Nảy nhanh ở đáy, không giãn hết tầm.",
        ),
    ),
    ex(
        SeedExerciseNames.LEGS_DB_CALF_RAISE, "Standing Dumbbell Calf Raise", MuscleGroup.LEGS, ISOLATION, BEGINNER, "Tạ đơn",
        muscles = listOf("Bắp chân" to 100), sets = 3..4, reps = 12..20, rest = 45,
        steps = listOf(
            "Đứng mũi chân trên bậc hoặc đĩa tạ, mỗi tay một tạ đơn (hoặc một tay bám tường).",
            "Nhón gót lên cao nhất có thể, giữ 1 giây.",
            "Hạ gót xuống thấp hơn bậc để giãn bắp chân.",
        ),
        mistakes = listOf(
            "Nhún nhanh, không giữ ở đỉnh.",
            "Gập gối để đẩy.",
        ),
    ),
    ex(
        SeedExerciseNames.LEGS_SINGLE_LEG_CALF_RAISE, "Single-Leg Calf Raise", MuscleGroup.LEGS, ISOLATION, BEGINNER, "Không thiết bị",
        muscles = listOf("Bắp chân" to 100), sets = 3..3, reps = 12..20, rest = 30,
        steps = listOf(
            "Đứng một chân trên bậc thang, tay bám tường hoặc lan can.",
            "Nhón gót lên hết mức, giữ 1 giây.",
            "Hạ gót xuống thấp hơn bậc, tập hết rồi đổi chân.",
        ),
        mistakes = listOf(
            "Dùng tay kéo người lên.",
            "Chỉ nhón nửa chừng.",
        ),
    ),
    ex(
        SeedExerciseNames.LEGS_DB_STEP_UP, "Dumbbell Step-Up", MuscleGroup.LEGS, COMPOUND, BEGINNER, "Tạ đơn + ghế",
        muscles = listOf("Đùi trước" to 50, "Mông" to 40, "Đùi sau" to 10), sets = 3..3, reps = 8..12, rest = 75,
        steps = listOf(
            "Đứng trước ghế hoặc bục cao ngang gối, mỗi tay một tạ đơn.",
            "Đặt cả bàn chân lên bục, đạp gót để bước lên đứng thẳng.",
            "Bước xuống có kiểm soát bằng chân kia. Tập hết rồi đổi chân.",
        ),
        mistakes = listOf(
            "Bật chân dưới để đẩy người lên.",
            "Bục quá cao khiến lưng gập.",
        ),
    ),
    ex(
        SeedExerciseNames.LEGS_LATERAL_LUNGE, "Lateral Lunge", MuscleGroup.LEGS, COMPOUND, BEGINNER, "Không thiết bị",
        muscles = listOf("Đùi trước" to 40, "Mông" to 35, "Háng" to 25), sets = 3..3, reps = 8..12, rest = 45,
        steps = listOf(
            "Đứng rộng hai bàn chân gấp đôi vai, mũi chân hướng thẳng.",
            "Dồn trọng tâm sang một bên, gập gối bên đó và đẩy hông ra sau, chân kia duỗi thẳng.",
            "Đạp chân để về giữa, đổi bên.",
        ),
        mistakes = listOf(
            "Gối gập chụm vào trong.",
            "Nhấc gót chân đang gập.",
        ),
    ),
    ex(
        SeedExerciseNames.LEGS_DB_SUMO_SQUAT, "Dumbbell Sumo Squat", MuscleGroup.LEGS, COMPOUND, BEGINNER, "Tạ đơn",
        muscles = listOf("Đùi trước" to 40, "Mông" to 35, "Háng" to 25), sets = 3..4, reps = 10..15, rest = 75,
        steps = listOf(
            "Đứng rộng chân, mũi chân xoay ra ngoài khoảng 45 độ, hai tay ôm một tạ đơn buông giữa hai chân.",
            "Ngồi thẳng xuống, gối mở theo hướng mũi chân, lưng thẳng.",
            "Đạp gót đứng lên, siết mông.",
        ),
        mistakes = listOf(
            "Gối chụm vào trong.",
            "Gập thân đổ về trước.",
        ),
    ),
)

private val glutes: List<ExerciseEntity> = listOf(
    ex(
        SeedExerciseNames.GLUTE_DB_HIP_THRUST, "Dumbbell Hip Thrust", MuscleGroup.GLUTEUS, COMPOUND, BEGINNER, "Tạ đơn + ghế",
        muscles = listOf("Mông" to 70, "Đùi sau" to 20, "Đùi trước" to 10), sets = 3..4, reps = 10..15, rest = 75,
        steps = listOf(
            "Ngồi dưới sàn, lưng trên tựa mép ghế, đặt một tạ đơn lên nếp hông (kê khăn cho êm).",
            "Bàn chân rộng bằng hông, gót gần mông.",
            "Đẩy hông lên tới khi thân thẳng từ vai tới gối, cằm hơi thu.",
            "Siết mông 1–2 giây ở trên, hạ chậm.",
        ),
        mistakes = listOf(
            "Ưỡn lưng dưới thay vì siết mông ở đỉnh.",
            "Bàn chân đặt quá xa làm đùi sau làm thay.",
        ),
    ),
    ex(
        SeedExerciseNames.GLUTE_MACHINE_HIP_THRUST, "Hip Thrust Machine", MuscleGroup.GLUTEUS, COMPOUND, BEGINNER, "Máy tập",
        muscles = listOf("Mông" to 70, "Đùi sau" to 20, "Đùi trước" to 10), sets = 3..4, reps = 10..15, rest = 75,
        steps = listOf(
            "Ngồi vào máy, lưng trên tựa đệm, đai hoặc đệm tì đặt ngang hông.",
            "Bàn chân đặt trên bàn đạp, cẳng chân gần thẳng đứng khi hông lên cao.",
            "Đẩy hông lên hết, siết mông 1–2 giây.",
            "Hạ chậm, không để tạ chạm chồng tạ.",
        ),
        mistakes = listOf(
            "Ngửa cổ ra sau theo hông.",
            "Đẩy bằng mũi chân.",
        ),
    ),
    ex(
        SeedExerciseNames.GLUTE_CABLE_ABDUCTION, "Standing Cable Hip Abduction", MuscleGroup.GLUTEUS, ISOLATION, BEGINNER, "Máy cáp",
        muscles = listOf("Mông" to 100), sets = 3..3, reps = 12..15, rest = 45,
        steps = listOf(
            "Gắn đai cổ chân vào ròng rọc thấp, đeo vào chân xa máy, đứng nghiêng, tay bám máy.",
            "Giữ thân thẳng, đưa chân sang ngang ra xa máy.",
            "Giữ 1 giây, đưa về chậm. Tập hết rồi đổi chân.",
        ),
        mistakes = listOf(
            "Nghiêng thân sang bên để nâng chân cao hơn.",
            "Xoay mũi chân hướng lên trời.",
        ),
    ),
    ex(
        SeedExerciseNames.GLUTE_BAND_LATERAL_WALK, "Banded Lateral Walk", MuscleGroup.GLUTEUS, ISOLATION, BEGINNER, "Dây kháng lực",
        muscles = listOf("Mông" to 85, "Đùi trước" to 15), sets = 3..3, reps = 10..15, rest = 30,
        steps = listOf(
            "Đeo dây kháng lực mini ngay trên gối hoặc cổ chân, đứng chùng gối nửa squat.",
            "Bước ngang một chân, chân kia bước theo, dây luôn căng.",
            "Đi hết số bước rồi đi ngược lại.",
        ),
        mistakes = listOf(
            "Đứng thẳng gối khi bước.",
            "Để hai chân chạm nhau làm dây chùng.",
        ),
    ),
    ex(
        SeedExerciseNames.GLUTE_FIRE_HYDRANT, "Fire Hydrant", MuscleGroup.GLUTEUS, ISOLATION, BEGINNER, "Không thiết bị",
        muscles = listOf("Mông" to 90, "Bụng" to 10), sets = 3..3, reps = 12..15, rest = 30,
        steps = listOf(
            "Quỳ bốn điểm, tay dưới vai, gối dưới hông.",
            "Giữ gối gập 90 độ, nâng một chân sang ngang tới ngang hông.",
            "Hạ chậm, tập hết rồi đổi chân.",
        ),
        mistakes = listOf(
            "Nghiêng cả thân sang bên.",
            "Võng lưng.",
        ),
    ),
    ex(
        SeedExerciseNames.GLUTE_CLAMSHELL, "Clamshell", MuscleGroup.GLUTEUS, ISOLATION, BEGINNER, "Không thiết bị",
        muscles = listOf("Mông" to 100), sets = 3..3, reps = 15..20, rest = 30,
        steps = listOf(
            "Nằm nghiêng, đầu gối co khoảng 45 độ, hai gót chân chạm nhau.",
            "Giữ gót chạm nhau, mở gối trên lên như vỏ sò.",
            "Hạ chậm. Có thể đeo dây kháng lực trên gối để khó hơn.",
        ),
        mistakes = listOf(
            "Xoay hông ra sau để mở gối rộng hơn.",
            "Làm quá nhanh.",
        ),
    ),
    ex(
        SeedExerciseNames.GLUTE_FROG_PUMP, "Frog Pump", MuscleGroup.GLUTEUS, ISOLATION, BEGINNER, "Không thiết bị",
        muscles = listOf("Mông" to 90, "Háng" to 10), sets = 3..3, reps = 20..30, rest = 30,
        steps = listOf(
            "Nằm ngửa, hai lòng bàn chân áp vào nhau, gối mở sang hai bên.",
            "Kéo gót chân gần mông, đẩy hông lên bằng lực mông.",
            "Siết mông ở đỉnh, hạ xuống và lặp lại nhịp đều.",
        ),
        mistakes = listOf(
            "Ưỡn lưng thay vì siết mông.",
            "Gót đặt quá xa mông.",
        ),
    ),
    ex(
        SeedExerciseNames.GLUTE_SINGLE_LEG_RDL, "Single-Leg Dumbbell Romanian Deadlift", MuscleGroup.GLUTEUS, COMPOUND, INTERMEDIATE, "Tạ đơn",
        muscles = listOf("Mông" to 45, "Đùi sau" to 40, "Lưng dưới" to 15), sets = 3..3, reps = 8..10, rest = 75,
        steps = listOf(
            "Đứng một chân, tay đối diện cầm tạ đơn, gối chân trụ hơi chùng.",
            "Gập hông, đưa chân sau duỗi thẳng ra sau, thân và chân sau thành một đường.",
            "Hạ tạ tới giữa ống chân, hông giữ ngang.",
            "Siết mông chân trụ để đứng lên. Tập hết rồi đổi chân.",
        ),
        mistakes = listOf(
            "Xoay hông mở ra ngoài.",
            "Cong lưng để hạ tạ thấp.",
        ),
    ),
    ex(
        SeedExerciseNames.GLUTE_CURTSY_LUNGE, "Curtsy Lunge", MuscleGroup.GLUTEUS, COMPOUND, BEGINNER, "Không thiết bị",
        muscles = listOf("Mông" to 50, "Đùi trước" to 40, "Háng" to 10), sets = 3..3, reps = 10..12, rest = 45,
        steps = listOf(
            "Đứng thẳng, tay chống hông.",
            "Bước một chân chéo ra sau ra phía bên kia, như cúi chào.",
            "Hạ người tới khi đùi trước gần song song sàn.",
            "Đạp chân trước đứng lên, đổi bên.",
        ),
        mistakes = listOf(
            "Gối trước đổ vào trong.",
            "Bước chéo quá xa làm mất thăng bằng.",
        ),
    ),
    ex(
        SeedExerciseNames.GLUTE_45_BACK_EXTENSION, "Glute-Focused 45° Back Extension", MuscleGroup.GLUTEUS, ISOLATION, BEGINNER, "Ghế ưỡn lưng",
        muscles = listOf("Mông" to 60, "Đùi sau" to 25, "Lưng dưới" to 15), sets = 3..3, reps = 12..15, rest = 60,
        steps = listOf(
            "Chỉnh đệm ghế 45 độ ngay dưới nếp hông, mũi chân xoay ra ngoài nhẹ.",
            "Hơi gù lưng trên, tay ôm ngực hoặc ôm đĩa tạ.",
            "Hạ thân xuống bằng cách gập hông, rồi siết mông kéo thân lên thẳng hàng với chân.",
            "Không ưỡn quá đường thẳng.",
        ),
        mistakes = listOf(
            "Đệm đặt quá cao chặn hông.",
            "Ưỡn lưng dưới ở đỉnh.",
        ),
    ),
    ex(
        SeedExerciseNames.GLUTE_SEATED_BAND_ABDUCTION, "Seated Band Hip Abduction", MuscleGroup.GLUTEUS, ISOLATION, BEGINNER, "Dây kháng lực",
        muscles = listOf("Mông" to 100), sets = 3..3, reps = 15..25, rest = 30,
        steps = listOf(
            "Ngồi mép ghế, đeo dây kháng lực mini ngay trên gối, bàn chân rộng bằng hông.",
            "Hơi nghiêng thân về trước, mở hai gối ra ngoài hết mức.",
            "Giữ 1 giây, khép về chậm.",
        ),
        mistakes = listOf(
            "Khép gối quá nhanh để dây kéo về.",
            "Nhấc bàn chân khỏi sàn.",
        ),
    ),
)

private val core: List<ExerciseEntity> = listOf(
    ex(
        SeedExerciseNames.ABS_LYING_LEG_RAISE, "Lying Leg Raise", MuscleGroup.ABS, ISOLATION, BEGINNER, "Không thiết bị",
        muscles = listOf("Bụng" to 80, "Háng" to 20), sets = 3..3, reps = 10..15, rest = 45,
        steps = listOf(
            "Nằm ngửa, hai tay đặt dưới mông hoặc dọc thân, chân duỗi thẳng.",
            "Ép lưng dưới xuống sàn, nâng hai chân lên tới khi vuông góc với sàn.",
            "Hạ chân chậm tới khi gần chạm sàn, lưng vẫn ép sàn.",
        ),
        mistakes = listOf(
            "Lưng dưới cong lên khỏi sàn khi hạ chân.",
            "Hạ chân quá nhanh.",
        ),
    ),
    ex(
        SeedExerciseNames.ABS_BENT_KNEE_HIP_RAISE, "Bent-Knee Hip Raise", MuscleGroup.ABS, ISOLATION, BEGINNER, "Không thiết bị",
        muscles = listOf("Bụng" to 85, "Háng" to 15), sets = 3..3, reps = 12..15, rest = 45,
        steps = listOf(
            "Nằm ngửa, gối co 90 độ, đùi vuông góc sàn, tay dọc thân.",
            "Cuộn hông nhấc mông khỏi sàn, đưa gối về phía ngực.",
            "Hạ hông xuống chậm.",
        ),
        mistakes = listOf(
            "Vung chân tạo đà.",
            "Đẩy tay xuống sàn để nhấc hông.",
        ),
    ),
    ex(
        SeedExerciseNames.ABS_CROSS_BODY_CRUNCH, "Cross-Body Crunch", MuscleGroup.ABS, ISOLATION, BEGINNER, "Không thiết bị",
        muscles = listOf("Bụng" to 60, "Bụng chéo" to 40), sets = 3..3, reps = 12..15, rest = 45,
        steps = listOf(
            "Nằm ngửa, gối co, hai tay chạm nhẹ sau tai.",
            "Cuộn vai lên, xoay thân đưa khuỷu tay về phía gối đối diện, đồng thời co gối đó lên.",
            "Hạ xuống, đổi bên.",
        ),
        mistakes = listOf(
            "Kéo cổ bằng tay.",
            "Chỉ đưa khuỷu tay mà không xoay thân.",
        ),
    ),
    ex(
        SeedExerciseNames.ABS_DB_SIDE_BEND, "Dumbbell Side Bend", MuscleGroup.ABS, ISOLATION, BEGINNER, "Tạ đơn",
        muscles = listOf("Bụng chéo" to 80, "Lưng dưới" to 20), sets = 3..3, reps = 12..15, rest = 45,
        steps = listOf(
            "Đứng thẳng, một tay cầm tạ đơn buông bên hông, tay kia chống hông.",
            "Nghiêng người về phía có tạ, chỉ uốn sang bên.",
            "Dùng cơ bụng bên kia kéo thân thẳng lại. Tập hết rồi đổi bên.",
        ),
        mistakes = listOf(
            "Cầm tạ cả hai tay — hai bên triệt tiêu nhau.",
            "Gập người về trước hoặc ra sau.",
        ),
    ),
    ex(
        SeedExerciseNames.ABS_BALL_CRUNCH, "Stability Ball Crunch", MuscleGroup.ABS, ISOLATION, BEGINNER, "Bóng tập",
        muscles = listOf("Bụng" to 100), sets = 3..3, reps = 12..20, rest = 45,
        steps = listOf(
            "Ngồi lên bóng rồi lăn xuống để lưng dưới tì lên bóng, bàn chân chống sàn.",
            "Tay đặt sau tai hoặc bắt chéo trước ngực.",
            "Cuộn vai lên gập bụng, giữ 1 giây, hạ xuống ôm theo bóng.",
        ),
        mistakes = listOf(
            "Bóng lăn vì chân đặt quá hẹp.",
            "Kéo đầu bằng tay.",
        ),
    ),
    ex(
        SeedExerciseNames.ABS_BALL_KNEE_TUCK, "Stability Ball Knee Tuck", MuscleGroup.ABS, COMPOUND, INTERMEDIATE, "Bóng tập",
        muscles = listOf("Bụng" to 70, "Vai" to 15, "Háng" to 15), sets = 3..3, reps = 10..15, rest = 45,
        steps = listOf(
            "Vào tư thế hít đất, ống chân đặt lên bóng tập.",
            "Siết bụng, co gối kéo bóng về phía ngực.",
            "Duỗi chân đẩy bóng về lại, giữ hông không võng.",
        ),
        mistakes = listOf(
            "Võng lưng khi duỗi chân.",
            "Vai lệch ra sau cổ tay.",
        ),
    ),
    ex(
        SeedExerciseNames.ABS_FLUTTER_KICKS, "Flutter Kicks", MuscleGroup.ABS, ISOLATION, BEGINNER, "Không thiết bị",
        muscles = listOf("Bụng" to 75, "Háng" to 25), sets = 3..3, reps = 20..30, rest = 45,
        steps = listOf(
            "Nằm ngửa, tay dưới mông, nhấc hai chân thẳng cách sàn khoảng 15 cm.",
            "Đá chân lên xuống luân phiên với biên độ nhỏ, nhịp đều.",
            "Mỗi lần một chân đá lên tính một lần.",
        ),
        mistakes = listOf(
            "Lưng dưới cong khỏi sàn.",
            "Nín thở.",
        ),
    ),
    ex(
        SeedExerciseNames.ABS_MOUNTAIN_CLIMBER, "Mountain Climber", MuscleGroup.ABS, COMPOUND, BEGINNER, "Không thiết bị",
        muscles = listOf("Bụng" to 55, "Vai" to 20, "Đùi trước" to 25), sets = 3..4, reps = 20..30, rest = 45,
        steps = listOf(
            "Vào tư thế hít đất, tay ngay dưới vai.",
            "Kéo một gối về phía ngực, rồi đổi chân thật nhanh như đang chạy.",
            "Giữ hông thấp, ngang vai.",
        ),
        mistakes = listOf(
            "Chổng mông cao.",
            "Vai lùi ra sau cổ tay.",
        ),
    ),
    ex(
        SeedExerciseNames.ABS_HOLLOW_HOLD, "Hollow Body Hold", MuscleGroup.ABS, ISOLATION, INTERMEDIATE, "Không thiết bị",
        muscles = listOf("Bụng" to 85, "Háng" to 15), sets = 3..3, reps = 1..1, rest = 45,
        steps = listOf(
            "Nằm ngửa, ép lưng dưới xuống sàn.",
            "Nhấc vai, tay duỗi qua đầu và hai chân thẳng khỏi sàn, người cong như thuyền.",
            "Giữ 20–40 giây. Khó quá thì co gối hoặc để tay dọc thân.",
        ),
        mistakes = listOf(
            "Lưng dưới bật khỏi sàn.",
            "Chân để quá thấp khi bụng chưa đủ khỏe.",
        ),
    ),
    ex(
        SeedExerciseNames.ABS_BIRD_DOG, "Bird Dog", MuscleGroup.ABS, COMPOUND, BEGINNER, "Không thiết bị",
        muscles = listOf("Bụng" to 40, "Lưng dưới" to 35, "Mông" to 25), sets = 3..3, reps = 8..12, rest = 30,
        steps = listOf(
            "Quỳ bốn điểm, tay dưới vai, gối dưới hông, lưng phẳng.",
            "Duỗi thẳng một tay ra trước và chân đối diện ra sau cùng lúc.",
            "Giữ 2 giây, hông không xoay, rồi đổi bên.",
        ),
        mistakes = listOf(
            "Nâng chân quá cao làm võng lưng.",
            "Làm vội, không giữ ở điểm cuối.",
        ),
    ),
    ex(
        SeedExerciseNames.ABS_PALLOF_PRESS, "Cable Pallof Press", MuscleGroup.ABS, ISOLATION, BEGINNER, "Máy cáp",
        muscles = listOf("Bụng chéo" to 60, "Bụng" to 40), sets = 3..3, reps = 10..12, rest = 45,
        steps = listOf(
            "Đặt ròng rọc ngang ngực, đứng nghiêng với máy, hai tay cầm tay cáp sát ngực.",
            "Bước ra xa để cáp căng, chân rộng bằng vai, gối hơi chùng.",
            "Đẩy hai tay thẳng ra trước, không để thân bị kéo xoay về phía máy.",
            "Giữ 2 giây, thu tay về. Tập hết rồi đổi bên.",
        ),
        mistakes = listOf(
            "Để thân xoay theo cáp.",
            "Đứng quá gần máy nên không có lực cản.",
        ),
    ),
    ex(
        SeedExerciseNames.ABS_CABLE_WOODCHOP, "Cable Woodchop", MuscleGroup.ABS, COMPOUND, INTERMEDIATE, "Máy cáp",
        muscles = listOf("Bụng chéo" to 60, "Bụng" to 25, "Vai" to 15), sets = 3..3, reps = 10..12, rest = 45,
        steps = listOf(
            "Đặt ròng rọc cao, đứng nghiêng với máy, hai tay nắm tay cáp phía trên vai gần máy.",
            "Xoay thân kéo cáp chéo xuống qua người về phía gối bên kia, tay gần thẳng.",
            "Xoay theo cả hông và bàn chân sau, rồi đưa cáp về chậm. Đổi bên.",
        ),
        mistakes = listOf(
            "Kéo bằng tay thay vì xoay thân.",
            "Cong lưng khi kéo xuống.",
        ),
    ),
    ex(
        SeedExerciseNames.ABS_CAPTAINS_CHAIR_KNEE_RAISE, "Captain's Chair Knee Raise", MuscleGroup.ABS, ISOLATION, BEGINNER, "Xà kép",
        muscles = listOf("Bụng" to 80, "Háng" to 20), sets = 3..3, reps = 10..15, rest = 60,
        steps = listOf(
            "Tì cẳng tay lên đệm xà kép (ghế captain), lưng tựa vào đệm, chân buông thẳng.",
            "Co gối kéo lên ngực, cuộn nhẹ hông về trước.",
            "Hạ chân chậm, không đung đưa.",
        ),
        mistakes = listOf(
            "Vung chân tạo đà.",
            "Chỉ nâng gối tới ngang hông mà không cuộn hông.",
        ),
    ),
    ex(
        SeedExerciseNames.ABS_PLANK_SHOULDER_TAP, "Plank Shoulder Tap", MuscleGroup.ABS, COMPOUND, BEGINNER, "Không thiết bị",
        muscles = listOf("Bụng" to 60, "Vai" to 25, "Bụng chéo" to 15), sets = 3..3, reps = 16..24, rest = 45,
        steps = listOf(
            "Vào tư thế hít đất tay thẳng, chân rộng hơn hông một chút.",
            "Nhấc một tay chạm vai đối diện, giữ hông không lắc.",
            "Đặt tay xuống, đổi tay.",
        ),
        mistakes = listOf(
            "Lắc hông sang hai bên.",
            "Chân quá khép nên mất thăng bằng.",
        ),
    ),
)

private val cardioMobilityFunctional: List<ExerciseEntity> = listOf(
    ex(
        SeedExerciseNames.CARDIO_BURPEE, "Burpee", MuscleGroup.CARDIO, COMPOUND, INTERMEDIATE, "Không thiết bị",
        muscles = listOf("Đùi trước" to 0, "Ngực" to 0, "Vai" to 0, "Bụng" to 0), sets = 3..5, reps = 8..15, rest = 60,
        showInvolvement = false,
        steps = listOf(
            "Đứng thẳng, ngồi xuống đặt hai tay xuống sàn.",
            "Bật hai chân ra sau vào tư thế hít đất (có thể hít đất một cái).",
            "Bật chân về sát tay, đứng lên và nhảy bật lên, vỗ tay trên đầu.",
            "Mới tập thì bước chân ra sau thay vì bật.",
        ),
        mistakes = listOf(
            "Võng hông ở tư thế hít đất.",
            "Tiếp đất cứng gối.",
        ),
    ),
    ex(
        SeedExerciseNames.CARDIO_JUMPING_JACK, "Jumping Jack", MuscleGroup.CARDIO, COMPOUND, BEGINNER, "Không thiết bị",
        muscles = listOf("Bắp chân" to 0, "Vai" to 0, "Đùi trước" to 0), sets = 3..4, reps = 30..50, rest = 30,
        showInvolvement = false,
        steps = listOf(
            "Đứng thẳng, hai tay dọc thân, chân khép.",
            "Bật dang chân rộng hơn vai đồng thời vung tay lên trên đầu.",
            "Bật về tư thế ban đầu, giữ nhịp đều.",
        ),
        mistakes = listOf(
            "Tiếp đất bằng gót.",
            "Gồng vai, nín thở.",
        ),
    ),
    ex(
        SeedExerciseNames.CARDIO_HIGH_KNEES, "High Knees", MuscleGroup.CARDIO, COMPOUND, BEGINNER, "Không thiết bị",
        muscles = listOf("Đùi trước" to 0, "Bụng" to 0, "Bắp chân" to 0), sets = 3..4, reps = 30..50, rest = 30,
        showInvolvement = false,
        steps = listOf(
            "Chạy tại chỗ, nâng gối lên ngang hông.",
            "Đánh tay nhịp nhàng, tiếp đất bằng nửa trước bàn chân.",
            "Mỗi lần một gối lên tính một lần.",
        ),
        mistakes = listOf(
            "Ngả người ra sau.",
            "Gối nâng thấp dần khi mệt — chậm lại nhưng giữ biên độ.",
        ),
    ),
    ex(
        SeedExerciseNames.CARDIO_INCLINE_WALK, "Incline Treadmill Walk", MuscleGroup.CARDIO, COMPOUND, BEGINNER, "Máy chạy bộ",
        muscles = listOf("Mông" to 0, "Bắp chân" to 0, "Đùi sau" to 0), sets = 1..1, reps = 20..40, rest = 0,
        showInvolvement = false,
        steps = listOf(
            "Chỉnh độ dốc 8–12%, tốc độ 4–5,5 km/h.",
            "Đi bước đều, thân thẳng, tay đánh tự nhiên.",
            "Duy trì 20–40 phút (số lần = số phút), nhịp thở hơi gấp nhưng vẫn nói được.",
        ),
        mistakes = listOf(
            "Bám chặt tay vịn, ngả người ra sau — giảm hẳn tác dụng.",
            "Tăng dốc quá cao ngay buổi đầu.",
        ),
    ),
    ex(
        SeedExerciseNames.CARDIO_BATTLE_ROPE, "Battle Rope Waves", MuscleGroup.CARDIO, COMPOUND, INTERMEDIATE, "Dây thừng tập",
        muscles = listOf("Vai" to 0, "Bụng" to 0, "Tay trước" to 0), sets = 4..6, reps = 20..30, rest = 45,
        showInvolvement = false,
        steps = listOf(
            "Đứng rộng bằng vai, gối chùng, mỗi tay nắm một đầu dây thừng.",
            "Đánh hai tay lên xuống luân phiên tạo sóng liên tục.",
            "Giữ 20–30 giây mỗi hiệp, thân vững, sức đến từ vai và hông.",
        ),
        mistakes = listOf(
            "Đứng thẳng gối.",
            "Chỉ dùng cổ tay nên sóng không tới cuối dây.",
        ),
    ),
    ex(
        SeedExerciseNames.CARDIO_SHADOW_BOXING, "Shadow Boxing", MuscleGroup.CARDIO, COMPOUND, BEGINNER, "Không thiết bị",
        muscles = listOf("Vai" to 0, "Bụng chéo" to 0, "Bắp chân" to 0), sets = 3..5, reps = 60..180, rest = 60,
        showInvolvement = false,
        steps = listOf(
            "Đứng thủ thế, chân trái trước (người thuận tay phải), tay che cằm.",
            "Tung các cú đấm thẳng, móc, kết hợp di chuyển chân nhẹ nhàng.",
            "Mỗi hiệp 1–3 phút (số lần = số giây), nghỉ 1 phút.",
        ),
        mistakes = listOf(
            "Khóa cứng khuỷu tay khi đấm hết tầm.",
            "Hạ tay khỏi cằm sau mỗi cú.",
        ),
    ),
    ex(
        SeedExerciseNames.CARDIO_AIR_BIKE_MACHINE, "Fan Air Bike", MuscleGroup.CARDIO, COMPOUND, INTERMEDIATE, "Xe đạp tập",
        muscles = listOf("Đùi trước" to 0, "Vai" to 0, "Mông" to 0), sets = 4..8, reps = 15..30, rest = 60,
        showInvolvement = false,
        steps = listOf(
            "Chỉnh yên để gối hơi chùng khi bàn đạp ở thấp nhất.",
            "Đạp chân và đẩy kéo tay cầm cùng lúc.",
            "Tập ngắt quãng: 15–30 giây hết sức (số lần = số giây), nghỉ nhẹ 60 giây.",
        ),
        mistakes = listOf(
            "Yên quá thấp gây đau gối.",
            "Chỉ đạp chân, bỏ qua tay.",
        ),
    ),

    ex(
        SeedExerciseNames.STRETCH_HIP_FLEXOR, "Kneeling Hip Flexor Stretch", MuscleGroup.STRETCHING, ISOLATION, BEGINNER, "Không thiết bị",
        muscles = listOf("Háng" to 0, "Đùi trước" to 0), sets = 2..3, reps = 1..1, rest = 15,
        showInvolvement = false,
        steps = listOf(
            "Quỳ một gối trên thảm, chân kia bước lên trước, gối gập 90 độ.",
            "Siết mông bên gối quỳ, đẩy hông nhẹ về trước tới khi căng phía trước hông.",
            "Giữ 30 giây, thở đều, đổi bên.",
        ),
        mistakes = listOf(
            "Ưỡn lưng thay vì đẩy hông.",
            "Gối trước vượt xa mũi chân.",
        ),
    ),
    ex(
        SeedExerciseNames.STRETCH_PIGEON, "Pigeon Pose", MuscleGroup.STRETCHING, ISOLATION, INTERMEDIATE, "Không thiết bị",
        muscles = listOf("Mông" to 0, "Háng" to 0), sets = 2..2, reps = 1..1, rest = 15,
        showInvolvement = false,
        steps = listOf(
            "Từ tư thế chống tay, đưa một gối lên trước đặt sau cổ tay cùng bên, cẳng chân nằm chéo.",
            "Duỗi chân kia thẳng ra sau, hông vuông về phía trước.",
            "Hạ thân về trước tới khi căng mông, giữ 30–60 giây, đổi bên.",
        ),
        mistakes = listOf(
            "Ép quá mức khi gối bị đau — kê gối dưới hông cho đỡ.",
            "Hông lệch sang một bên.",
        ),
    ),
    ex(
        SeedExerciseNames.STRETCH_FIGURE_FOUR, "Lying Figure-4 Glute Stretch", MuscleGroup.STRETCHING, ISOLATION, BEGINNER, "Không thiết bị",
        muscles = listOf("Mông" to 0, "Lưng dưới" to 0), sets = 2..3, reps = 1..1, rest = 15,
        showInvolvement = false,
        steps = listOf(
            "Nằm ngửa, co hai gối, gác cổ chân phải lên gối trái thành số 4.",
            "Ôm sau đùi trái kéo về phía ngực tới khi căng mông phải.",
            "Giữ 30 giây, đổi bên.",
        ),
        mistakes = listOf(
            "Nhấc đầu và vai khỏi sàn.",
            "Kéo giật thay vì giữ đều.",
        ),
    ),
    ex(
        SeedExerciseNames.STRETCH_BUTTERFLY, "Butterfly Stretch", MuscleGroup.STRETCHING, ISOLATION, BEGINNER, "Không thiết bị",
        muscles = listOf("Háng" to 0), sets = 2..3, reps = 1..1, rest = 15,
        showInvolvement = false,
        steps = listOf(
            "Ngồi thẳng lưng, áp hai lòng bàn chân vào nhau, kéo gót gần háng.",
            "Hai tay nắm bàn chân, khuỷu tay ấn nhẹ lên đùi để gối hạ xuống.",
            "Giữ 30 giây, có thể gập thân nhẹ về trước.",
        ),
        mistakes = listOf(
            "Gù lưng.",
            "Nhún gối lên xuống mạnh.",
        ),
    ),
    ex(
        SeedExerciseNames.STRETCH_COBRA, "Cobra Stretch", MuscleGroup.STRETCHING, ISOLATION, BEGINNER, "Không thiết bị",
        muscles = listOf("Bụng" to 0, "Lưng dưới" to 0), sets = 2..3, reps = 1..1, rest = 15,
        showInvolvement = false,
        steps = listOf(
            "Nằm sấp, hai tay đặt dưới vai, chân duỗi thẳng.",
            "Đẩy tay nâng ngực lên, hông vẫn chạm sàn, vai hạ xa tai.",
            "Giữ 20–30 giây, thở đều.",
        ),
        mistakes = listOf(
            "Ngửa cổ quá mức.",
            "Ép lên cao tới mức đau lưng dưới.",
        ),
    ),
    ex(
        SeedExerciseNames.STRETCH_OPEN_BOOK, "Open Book Thoracic Rotation", MuscleGroup.STRETCHING, ISOLATION, BEGINNER, "Không thiết bị",
        muscles = listOf("Lưng giữa" to 0, "Ngực" to 0), sets = 2..2, reps = 8..10, rest = 15,
        showInvolvement = false,
        steps = listOf(
            "Nằm nghiêng, gối co 90 độ chồng lên nhau, hai tay duỗi thẳng ra trước, chồng lên nhau.",
            "Mở tay trên theo vòng cung sang phía sau như mở cuốn sách, mắt nhìn theo tay.",
            "Giữ 2–3 giây, đưa về. Tập hết rồi đổi bên.",
        ),
        mistakes = listOf(
            "Gối bị kéo tách ra, xoay ở lưng dưới thay vì lưng giữa.",
            "Ép tay chạm sàn bằng mọi giá.",
        ),
    ),
    ex(
        SeedExerciseNames.STRETCH_DOORWAY_CHEST, "Doorway Chest Stretch", MuscleGroup.STRETCHING, ISOLATION, BEGINNER, "Không thiết bị",
        muscles = listOf("Ngực" to 0, "Vai" to 0), sets = 2..3, reps = 1..1, rest = 15,
        showInvolvement = false,
        steps = listOf(
            "Đứng ở khung cửa, đặt cẳng tay lên khung, khuỷu tay ngang vai.",
            "Bước một chân lên trước, đẩy ngực nhẹ qua khung cửa tới khi căng ngực.",
            "Giữ 30 giây, đổi bên hoặc làm cả hai tay cùng lúc.",
        ),
        mistakes = listOf(
            "Đặt khuỷu tay cao quá vai gây khó chịu khớp vai.",
            "Ưỡn lưng thay vì mở ngực.",
        ),
    ),
    ex(
        SeedExerciseNames.STRETCH_ANKLE_CIRCLES, "Ankle Circles", MuscleGroup.STRETCHING, ISOLATION, BEGINNER, "Không thiết bị",
        muscles = listOf("Bắp chân" to 0), sets = 1..2, reps = 10..15, rest = 10,
        showInvolvement = false,
        steps = listOf(
            "Đứng một chân (bám tường nếu cần) hoặc ngồi, nhấc chân kia khỏi sàn.",
            "Xoay cổ chân thành vòng tròn rộng, chậm, 10–15 vòng mỗi chiều.",
            "Đổi chân. Hợp khởi động trước buổi chân hoặc chạy bộ.",
        ),
        mistakes = listOf(
            "Xoay quá nhanh, biên độ nhỏ.",
            "Xoay cả cẳng chân thay vì cổ chân.",
        ),
    ),
    ex(
        SeedExerciseNames.STRETCH_KNEE_CIRCLES, "Knee Circles", MuscleGroup.STRETCHING, ISOLATION, BEGINNER, "Không thiết bị",
        muscles = listOf("Đùi trước" to 0, "Bắp chân" to 0), sets = 1..2, reps = 10..15, rest = 10,
        showInvolvement = false,
        steps = listOf(
            "Đứng khép chân, hơi chùng gối, hai tay đặt lên gối.",
            "Xoay gối thành vòng tròn nhỏ theo một chiều, rồi đổi chiều.",
            "Làm nhẹ nhàng để làm ấm khớp gối.",
        ),
        mistakes = listOf(
            "Ấn mạnh tay lên gối.",
            "Xoay khi đang đau gối — hãy dừng lại.",
        ),
    ),
    ex(
        SeedExerciseNames.STRETCH_DEEP_SQUAT_HOLD, "Deep Squat Hold", MuscleGroup.STRETCHING, COMPOUND, BEGINNER, "Không thiết bị",
        muscles = listOf("Háng" to 0, "Bắp chân" to 0, "Lưng dưới" to 0), sets = 2..3, reps = 1..1, rest = 15,
        showInvolvement = false,
        steps = listOf(
            "Đứng rộng hơn vai, mũi chân xoay ra, ngồi xổm xuống thấp nhất có thể.",
            "Chắp tay trước ngực, dùng khuỷu tay đẩy nhẹ gối ra ngoài, ngực ưỡn.",
            "Giữ 30–60 giây. Gót bị nhấc thì kê đĩa tạ mỏng dưới gót.",
        ),
        mistakes = listOf(
            "Gù lưng tròn.",
            "Gối chụm vào trong.",
        ),
    ),
    ex(
        SeedExerciseNames.STRETCH_SHOULDER_DISLOCATE, "Stick Shoulder Dislocates", MuscleGroup.STRETCHING, ISOLATION, BEGINNER, "Gậy hoặc khăn dài",
        muscles = listOf("Vai" to 0, "Ngực" to 0), sets = 2..2, reps = 10..12, rest = 15,
        showInvolvement = false,
        steps = listOf(
            "Đứng thẳng, hai tay nắm gậy hoặc khăn rất rộng, tay duỗi thẳng trước đùi.",
            "Nâng gậy qua đầu và đưa ra sau lưng theo vòng cung, tay vẫn thẳng.",
            "Đưa ngược về trước. Thu hẹp tay dần khi vai linh hoạt hơn.",
        ),
        mistakes = listOf(
            "Nắm quá hẹp nên phải gập khuỷu hoặc ưỡn lưng.",
            "Làm nhanh và giật.",
        ),
    ),
    ex(
        SeedExerciseNames.STRETCH_NECK_SIDE, "Neck Side Stretch", MuscleGroup.STRETCHING, ISOLATION, BEGINNER, "Không thiết bị",
        muscles = listOf("Cầu vai" to 0), sets = 2..2, reps = 1..1, rest = 10,
        showInvolvement = false,
        steps = listOf(
            "Ngồi hoặc đứng thẳng, vai thả lỏng.",
            "Nghiêng đầu sang phải, tay phải đặt nhẹ lên đầu để tăng độ căng, tay trái thả xuôi.",
            "Giữ 20–30 giây, đổi bên. Tốt cho người ngồi máy tính lâu.",
        ),
        mistakes = listOf(
            "Kéo đầu mạnh bằng tay.",
            "Nhún vai bên đang giãn.",
        ),
    ),

    ex(
        SeedExerciseNames.FUNC_KETTLEBELL_SWING, "Kettlebell Swing", MuscleGroup.FUNCTIONAL, COMPOUND, INTERMEDIATE, "Tạ ấm",
        muscles = listOf("Mông" to 0, "Đùi sau" to 0, "Lưng dưới" to 0, "Vai" to 0), sets = 3..5, reps = 12..20, rest = 60,
        showInvolvement = false,
        steps = listOf(
            "Đứng rộng hơn vai, tạ ấm đặt trước mặt, gập hông nắm quai bằng hai tay.",
            "Đẩy tạ ra sau giữa hai chân như chuyền bóng bầu dục.",
            "Bật hông mạnh về trước, siết mông, để tạ văng lên ngang ngực — tay chỉ dẫn, không nâng.",
            "Để tạ rơi về, gập hông đón tạ và lặp lại.",
        ),
        mistakes = listOf(
            "Squat xuống thay vì gập hông.",
            "Dùng tay và vai nâng tạ.",
        ),
    ),
    ex(
        SeedExerciseNames.FUNC_DB_THRUSTER, "Dumbbell Thruster", MuscleGroup.FUNCTIONAL, COMPOUND, INTERMEDIATE, "Tạ đơn",
        muscles = listOf("Đùi trước" to 0, "Vai" to 0, "Mông" to 0, "Tay sau" to 0), sets = 3..4, reps = 10..12, rest = 75,
        showInvolvement = false,
        steps = listOf(
            "Đứng rộng bằng vai, hai tạ đơn đặt ngang vai.",
            "Ngồi xuống squat tới khi đùi song song sàn.",
            "Đứng lên thật mạnh và dùng đà đó đẩy tạ thẳng lên trên đầu.",
            "Hạ tạ về vai và vào lần tiếp theo.",
        ),
        mistakes = listOf(
            "Đứng lên xong mới đẩy — hai pha phải liền mạch.",
            "Ưỡn lưng khi tạ ở trên đầu.",
        ),
    ),
    ex(
        SeedExerciseNames.FUNC_MED_BALL_SLAM, "Medicine Ball Slam", MuscleGroup.FUNCTIONAL, COMPOUND, BEGINNER, "Bóng tạ",
        muscles = listOf("Bụng" to 0, "Vai" to 0, "Xô" to 0), sets = 3..4, reps = 10..15, rest = 60,
        showInvolvement = false,
        steps = listOf(
            "Đứng rộng bằng vai, hai tay giữ bóng tạ (loại không nảy) trước ngực.",
            "Nâng bóng qua đầu, nhón nhẹ, duỗi người.",
            "Siết bụng, đập mạnh bóng xuống sàn trước mũi chân.",
            "Ngồi xuống nhặt bóng, lưng thẳng.",
        ),
        mistakes = listOf(
            "Dùng bóng nảy cao, dễ bật vào mặt.",
            "Cong lưng khi nhặt bóng.",
        ),
    ),
)
