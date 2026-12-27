package com.fitviet.app.data.local.seed

import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.data.local.entity.FoodEntity
import com.fitviet.app.data.local.entity.ProgramEntity
import com.fitviet.app.domain.ExerciseDifficulty
import com.fitviet.app.domain.MealPlanTemplateCodec
import com.fitviet.app.domain.MealPlanTemplateDay
import com.fitviet.app.domain.MovementType
import com.fitviet.app.domain.MuscleGroup
import com.fitviet.app.domain.ProgramPresets

/** Stable lookup keys for exercises the workout flow (Gate 4) and generator reference by name. */
object SeedExerciseNames {
    const val BENCH_PRESS = "Đẩy ngực tạ đòn"
    const val SHOULDER_PRESS = "Đẩy vai tạ đơn"
    const val CABLE_FLY = "Cable fly"
    const val LATERAL_RAISE = "Lateral raise"

    // Gate 9 — library expansion, not referenced by the fixed Gate 4 workout demo plan.
    const val SQUAT = "Squat tạ đòn"
    const val DEADLIFT = "Deadlift tạ đòn"
    const val LAT_PULLDOWN = "Kéo xô cáp tay rộng"
    const val BENT_OVER_ROW = "Row tạ đòn cúi người"
    const val BARBELL_CURL = "Cuốn tay trước tạ đòn"
    const val TRICEPS_PUSHDOWN = "Đẩy cáp tay sau"
    const val LEG_PRESS = "Đạp đùi máy"
    const val LUNGE = "Lunge tạ đơn"
    const val CRUNCH = "Gập bụng"
    const val PUSHUP = "Hít đất"

    // Gate 26 — Gluteus + Forearm library expansion (curated from free-exercise-db, see
    // licenses/exercise-photos/), not referenced by the fixed Gate 4 workout demo plan.
    const val GLUTE_BARBELL_HIP_THRUST = "Đẩy hông tạ đòn"
    const val GLUTE_BARBELL_BRIDGE = "Cầu mông tạ đòn"
    const val GLUTE_KICKBACK = "Đá mông sau"
    const val GLUTE_SINGLE_LEG_BRIDGE = "Cầu mông một chân"
    const val GLUTE_BUTT_LIFT = "Cầu mông cơ bản"
    const val GLUTE_PHYSIOBALL_BRIDGE = "Cầu mông trên bóng tập"
    const val GLUTE_CABLE_KICKBACK = "Đá mông cáp một chân"
    const val GLUTE_PULL_THROUGH = "Kéo cáp qua đùi"
    const val GLUTE_STEP_UP = "Bước lên bục nâng gối"
    const val GLUTE_BAND_HIP_EXTENSION = "Duỗi hông dây kháng lực"
    const val FOREARM_CABLE_WRIST_CURL = "Cuốn cổ tay cáp"
    const val FOREARM_BARBELL_WRIST_CURL_UP = "Cuốn cổ tay tạ đòn ngửa tay"
    const val FOREARM_BARBELL_WRIST_CURL_DOWN = "Cuốn cổ tay tạ đòn úp tay"
    const val FOREARM_DUMBBELL_WRIST_CURL_UP = "Cuốn cổ tay tạ đơn ngửa tay"
    const val FOREARM_DUMBBELL_WRIST_CURL_DOWN = "Cuốn cổ tay tạ đơn úp tay"
    const val FOREARM_WRIST_ROLLER = "Cuốn dây cổ tay"
    const val FOREARM_PLATE_PINCH = "Kẹp đĩa tạ"
    const val FOREARM_FINGER_CURLS = "Cuốn ngón tay tạ đòn"
    const val FOREARM_RICKSHAW_CARRY = "Vác khung đi bộ"

    // Gate 27 — Functional + Cardio library expansion, same curation/sourcing as Gate 26.
    // R2 fix: Vietnamese weightlifting calls the snatch "cử giật" and the clean & jerk "cử đẩy"; the
    // first names had them swapped. Renamed rows keep their id/history, see [FORMER_NAMES].
    const val FUNC_CLEAN_AND_JERK = "Cử đẩy (Clean & Jerk)"
    const val FUNC_CLEAN = "Lật tạ lên ngực (Clean)"
    const val FUNC_SNATCH = "Cử giật (Snatch)"
    const val FUNC_HANG_CLEAN = "Lật tạ từ đùi (Hang Clean)"
    const val FUNC_SLED_PUSH = "Đẩy xe tạ"
    const val FUNC_TIRE_FLIP = "Lật lốp xe"
    const val FUNC_SANDBAG_LOAD = "Vác bao cát lên bục"
    const val FUNC_ATLAS_STONES = "Nâng đá tạ"
    const val FUNC_YOKE_WALK = "Vác giàn yoke đi bộ"
    const val FUNC_FARMERS_WALK = "Vác tạ đi bộ (Farmer's Walk)"
    const val CARDIO_TREADMILL_RUN = "Chạy bộ trên máy"
    const val CARDIO_TREADMILL_WALK = "Đi bộ trên máy"
    const val CARDIO_STATIONARY_BIKE = "Đạp xe tại chỗ"
    const val CARDIO_ELLIPTICAL = "Máy tập elliptical"
    const val CARDIO_ROWING = "Chèo thuyền tại chỗ"
    const val CARDIO_ROPE_JUMPING = "Nhảy dây"
    const val CARDIO_STAIRMASTER = "Máy leo cầu thang"
    const val CARDIO_RECUMBENT_BIKE = "Xe đạp nằm"
    const val CARDIO_TRAIL_RUN = "Chạy/đi bộ đường mòn"
    const val CARDIO_PROWLER_SPRINT = "Chạy nước rút đẩy xe tạ"
    const val CARDIO_STEP_MILL = "Máy leo bậc thang"

    // Gate 28 — Stretching library expansion, same curation/sourcing as Gate 26.
    const val STRETCH_HAMSTRING = "Giãn cơ đùi sau"
    const val STRETCH_QUAD = "Giãn cơ đùi trước"
    const val STRETCH_CALF_WALL = "Giãn bắp chân dựa tường"
    const val STRETCH_STANDING_LATERAL = "Giãn cơ liên sườn đứng"
    const val STRETCH_CHILDS_POSE = "Tư thế em bé"
    const val STRETCH_CAT = "Giãn lưng tư thế mèo"
    const val STRETCH_SHOULDER = "Giãn vai qua ngực"
    const val STRETCH_TRICEPS = "Giãn cơ tay sau"
    const val STRETCH_CHEST_FRONT_SHOULDER = "Giãn ngực và vai trước"
    const val STRETCH_GROIN_BACK = "Giãn háng và lưng"
    const val STRETCH_WORLDS_GREATEST = "Chuỗi giãn cơ toàn thân"
    const val STRETCH_UPPER_BACK = "Giãn lưng trên"
    const val STRETCH_SEATED_CALF = "Giãn bắp chân ngồi"

    // Gate 29 — Biceps + Triceps library expansion, same curation/sourcing as Gate 26.
    const val BICEPS_DUMBBELL_CURL = "Cuốn tay trước tạ đơn"
    const val BICEPS_HAMMER_CURL = "Cuốn tay trước kiểu búa"
    const val BICEPS_CONCENTRATION_CURL = "Cuốn tay trước tập trung"
    const val BICEPS_INCLINE_DUMBBELL_CURL = "Cuốn tay trước ghế nghiêng"
    const val BICEPS_PREACHER_CURL = "Cuốn tay trước ghế Scott"
    const val BICEPS_EZ_BAR_CURL = "Cuốn tay trước thanh EZ"
    const val BICEPS_CABLE_HAMMER_CURL = "Cuốn tay trước cáp kiểu búa"
    const val BICEPS_STANDING_CABLE_CURL = "Cuốn tay trước cáp đứng"
    const val BICEPS_MACHINE_CURL = "Cuốn tay trước trên máy"
    const val BICEPS_ZOTTMAN_CURL = "Cuốn tay trước Zottman"
    const val BICEPS_CLOSE_GRIP_EZ_CURL = "Cuốn tay trước thanh EZ tay hẹp"
    const val BICEPS_REVERSE_BARBELL_CURL = "Cuốn tay trước tạ đòn úp tay"
    const val TRICEPS_ROPE_PUSHDOWN = "Đẩy cáp tay sau dây thừng"
    const val TRICEPS_CLOSE_GRIP_BENCH_PRESS = "Đẩy ngực tạ đòn tay hẹp"
    const val TRICEPS_SKULLCRUSHER = "Ép tạ tay sau nằm"
    const val TRICEPS_OVERHEAD_ROPE_EXTENSION = "Kéo cáp tay sau qua đầu"
    const val TRICEPS_BENCH_DIPS = "Dip tay sau trên ghế"
    const val TRICEPS_DIPS = "Dip tập trung tay sau"
    const val TRICEPS_STANDING_DUMBBELL_EXTENSION = "Đẩy tạ đơn tay sau qua đầu"
    const val TRICEPS_DUMBBELL_KICKBACK = "Đá tạ đơn tay sau"
    const val TRICEPS_LYING_DUMBBELL_EXTENSION = "Ép tạ đơn tay sau nằm"
    const val TRICEPS_CLOSE_GRIP_DUMBBELL_PRESS = "Đẩy ngực tạ đơn tay hẹp"
    const val TRICEPS_MACHINE_EXTENSION = "Đẩy tay sau trên máy"
    const val TRICEPS_DIP_MACHINE = "Dip trên máy"

    // Gate 30 — Deltoids library expansion, same curation/sourcing as Gate 26.
    const val DELT_BARBELL_SHOULDER_PRESS = "Đẩy vai tạ đòn"
    const val DELT_STANDING_MILITARY_PRESS = "Đẩy vai đứng tạ đòn"
    const val DELT_ARNOLD_PRESS = "Đẩy vai tạ đơn kiểu Arnold"
    const val DELT_SEATED_MILITARY_PRESS = "Đẩy vai tạ đòn ngồi ghế không tựa"
    const val DELT_FRONT_DUMBBELL_RAISE = "Nâng tạ đơn trước vai"
    const val DELT_REVERSE_FLYES = "Bay ngược vai sau"
    const val DELT_CABLE_REAR_FLY = "Bay cáp vai sau"
    const val DELT_FACE_PULL = "Kéo cáp về mặt"
    const val DELT_UPRIGHT_ROW = "Kéo tạ đòn thẳng đứng"
    const val DELT_CABLE_SHOULDER_PRESS = "Đẩy vai cáp"
    const val DELT_FRONT_CABLE_RAISE = "Nâng cáp trước vai"
    const val DELT_SEATED_LATERAL_RAISE = "Nâng tạ đơn sang ngang ngồi"
    const val DELT_PUSH_PRESS = "Đẩy vai bật gối (Push Press)"

    // Gate 31 — Abs library expansion, same curation/sourcing as Gate 26.
    const val ABS_SITUP = "Gập bụng toàn thân (Sit-up)"
    const val ABS_REVERSE_CRUNCH = "Gập bụng ngược"
    const val ABS_CABLE_CRUNCH = "Gập bụng cáp quỳ"
    const val ABS_PLANK = "Plank chống khuỷu tay"
    const val ABS_SIDE_BRIDGE = "Plank nghiêng"
    const val ABS_RUSSIAN_TWIST = "Xoay người Nga (Russian Twist)"
    const val ABS_AIR_BIKE = "Đạp xe đạp trên không"
    const val ABS_HANGING_LEG_RAISE = "Nâng chân treo xà"
    const val ABS_AB_ROLLER = "Lăn bánh xe bụng"
    const val ABS_CRUNCH_MACHINE = "Gập bụng trên máy"
    const val ABS_DECLINE_CRUNCH = "Gập bụng ghế dốc"
    const val ABS_DEAD_BUG = "Dead Bug"

    // Gate 32 — Chest library expansion, same curation/sourcing as Gate 26.
    const val CHEST_INCLINE_BARBELL_BENCH_PRESS = "Đẩy ngực tạ đòn ghế nghiêng"
    const val CHEST_DECLINE_BARBELL_BENCH_PRESS = "Đẩy ngực tạ đòn ghế dốc xuống"
    const val CHEST_DUMBBELL_BENCH_PRESS = "Đẩy ngực tạ đơn"
    const val CHEST_INCLINE_DUMBBELL_PRESS = "Đẩy ngực tạ đơn ghế nghiêng"
    const val CHEST_DECLINE_DUMBBELL_PRESS = "Đẩy ngực tạ đơn ghế dốc xuống"
    const val CHEST_DUMBBELL_FLYES = "Bay ngực tạ đơn"
    const val CHEST_INCLINE_DUMBBELL_FLYES = "Bay ngực tạ đơn ghế nghiêng"
    const val CHEST_MACHINE_BENCH_PRESS = "Đẩy ngực trên máy"
    const val CHEST_BUTTERFLY = "Ép ngực trên máy (Butterfly)"
    const val CHEST_DIPS = "Dip tập trung ngực"
    const val CHEST_PUSHUP_WIDE = "Hít đất tay rộng"
    const val CHEST_INCLINE_PUSHUP = "Hít đất nâng cao tay"
    const val CHEST_FLAT_CABLE_FLYES = "Bay ngực cáp nằm"

    // Gate 33 — Back library expansion, same curation/sourcing as Gate 26.
    const val BACK_PULLUPS = "Kéo xà"
    const val BACK_CHINUP = "Kéo xà ngửa tay"
    const val BACK_ONE_ARM_DUMBBELL_ROW = "Row tạ đơn một tay"
    const val BACK_SEATED_CABLE_ROW = "Kéo cáp ngồi"
    const val BACK_T_BAR_ROW = "Row chữ T"
    const val BACK_CLOSE_GRIP_LAT_PULLDOWN = "Kéo xô cáp tay hẹp"
    const val BACK_ONE_ARM_LAT_PULLDOWN = "Kéo xô cáp một tay"
    const val BACK_BARBELL_SHRUG = "Nhún vai tạ đòn"
    const val BACK_DUMBBELL_SHRUG = "Nhún vai tạ đơn"
    const val BACK_HYPEREXTENSION = "Ưỡn lưng trên ghế"
    const val BACK_RACK_PULLS = "Kéo tạ từ giá đỡ (Rack Pull)"
    const val BACK_INVERTED_ROW = "Row treo ngang (Inverted Row)"
    const val BACK_BENT_OVER_ONE_ARM_ROW = "Row tạ đòn một tay cúi người"

    // Gate 34 — Legs library expansion (final gate), same curation/sourcing as Gate 26.
    const val LEGS_FRONT_SQUAT = "Squat trước tạ đòn"
    const val LEGS_GOBLET_SQUAT = "Squat ôm tạ ấm (Goblet Squat)"
    const val LEGS_BARBELL_LUNGE = "Lunge tạ đòn"
    const val LEGS_LEG_EXTENSIONS = "Duỗi đùi trên máy"
    const val LEGS_LYING_LEG_CURL = "Gập đùi sau nằm sấp"
    const val LEGS_SEATED_LEG_CURL = "Gập đùi sau ngồi"
    const val LEGS_ROMANIAN_DEADLIFT = "Deadlift kiểu Romania"
    const val LEGS_SUMO_DEADLIFT = "Deadlift kiểu Sumo"
    const val LEGS_GLUTE_HAM_RAISE = "Nâng người Glute-Ham (GHR)"
    const val LEGS_STANDING_CALF_RAISE = "Nhón gót đứng trên máy"
    const val LEGS_SEATED_CALF_RAISE = "Nhón gót ngồi trên máy"
    const val LEGS_THIGH_ABDUCTOR = "Mở đùi trên máy"
    const val LEGS_THIGH_ADDUCTOR = "Khép đùi trên máy"

    // P1-7 (2026-12-26) — library expansion to ~265 exercises, see [SeedExercisesExpansion].
    // Gaps for a Vietnamese gym user: Smith/selectorized machines, cable and dumbbell variations,
    // glute/leg accessories, bodyweight home work, core, mobility.
    const val CHEST_SMITH_BENCH_PRESS = "Đẩy ngực máy Smith"
    const val CHEST_SMITH_INCLINE_PRESS = "Đẩy ngực dốc lên máy Smith"
    const val CHEST_INCLINE_MACHINE_PRESS = "Đẩy ngực dốc lên trên máy"
    const val CHEST_DUMBBELL_PULLOVER = "Kéo tạ đơn qua đầu (Pullover)"
    const val CHEST_LOW_CABLE_FLY = "Bay ngực cáp từ dưới lên"
    const val CHEST_INCLINE_CABLE_FLY = "Bay ngực cáp ghế nghiêng"
    const val CHEST_DECLINE_PUSHUP = "Hít đất gác chân cao"
    const val CHEST_KNEE_PUSHUP = "Hít đất chống gối"
    const val CHEST_BAND_FLY = "Ép ngực dây kháng lực"
    const val CHEST_DUMBBELL_FLOOR_PRESS = "Đẩy ngực tạ đơn trên sàn"

    const val BACK_STRAIGHT_ARM_PULLDOWN = "Kéo cáp tay thẳng"
    const val BACK_UNDERHAND_PULLDOWN = "Kéo xô cáp ngửa tay"
    const val BACK_SEATED_MACHINE_ROW = "Kéo lưng ngồi trên máy"
    const val BACK_CHEST_SUPPORTED_DB_ROW = "Row tạ đơn tựa ghế nghiêng"
    const val BACK_REVERSE_GRIP_BB_ROW = "Row tạ đòn ngửa tay"
    const val BACK_DUMBBELL_DEADLIFT = "Deadlift tạ đơn"
    const val BACK_GOOD_MORNING = "Good Morning tạ đòn"
    const val BACK_SUPERMAN = "Siêu nhân (Superman)"
    const val BACK_BALL_EXTENSION = "Ưỡn lưng trên bóng tập"
    const val BACK_NEUTRAL_PULLUP = "Kéo xà tay song song"
    const val BACK_CABLE_SHRUG = "Nhún vai cáp"
    const val BACK_BAND_ROW = "Kéo dây kháng lực ngồi"
    const val BACK_PRONE_YTW = "Nâng tay Y-T-W nằm sấp"
    const val BACK_WIDE_GRIP_CABLE_ROW = "Kéo cáp ngồi tay rộng"

    const val LEGS_HACK_SQUAT = "Hack squat trên máy"
    const val LEGS_SMITH_SQUAT = "Squat máy Smith"
    const val LEGS_BULGARIAN_SPLIT_SQUAT = "Squat Bulgaria tạ đơn"
    const val LEGS_BODYWEIGHT_SQUAT = "Squat không tạ"
    const val LEGS_JUMP_SQUAT = "Squat bật nhảy"
    const val LEGS_BODYWEIGHT_REVERSE_LUNGE = "Lunge lùi không tạ"
    const val LEGS_DB_REVERSE_LUNGE = "Lunge lùi tạ đơn"
    const val LEGS_WALKING_LUNGE = "Lunge bước đi tạ đơn"
    const val LEGS_DB_SQUAT = "Squat tạ đơn"
    const val LEGS_DB_ROMANIAN_DEADLIFT = "Deadlift Romania tạ đơn"
    const val LEGS_WALL_SIT = "Ngồi dựa tường"
    const val LEGS_STANDING_LEG_CURL = "Gập đùi sau đứng trên máy"
    const val LEGS_NARROW_LEG_PRESS = "Đạp đùi máy chân hẹp"
    const val LEGS_LEG_PRESS_CALF_RAISE = "Nhón gót trên máy đạp đùi"
    const val LEGS_DB_CALF_RAISE = "Nhón gót tạ đơn"
    const val LEGS_SINGLE_LEG_CALF_RAISE = "Nhón gót một chân"
    const val LEGS_DB_STEP_UP = "Bước lên bục tạ đơn"
    const val LEGS_LATERAL_LUNGE = "Lunge ngang"
    const val LEGS_DB_SUMO_SQUAT = "Squat sumo tạ đơn"

    const val GLUTE_DB_HIP_THRUST = "Đẩy hông tạ đơn"
    const val GLUTE_MACHINE_HIP_THRUST = "Đẩy hông trên máy"
    const val GLUTE_CABLE_ABDUCTION = "Dạng hông cáp đứng"
    const val GLUTE_BAND_LATERAL_WALK = "Bước ngang dây kháng lực"
    const val GLUTE_FIRE_HYDRANT = "Nâng đùi ngang (Fire Hydrant)"
    const val GLUTE_CLAMSHELL = "Mở gối nằm nghiêng (Clamshell)"
    const val GLUTE_FROG_PUMP = "Cầu mông chân ếch (Frog Pump)"
    const val GLUTE_SINGLE_LEG_RDL = "Deadlift một chân tạ đơn"
    const val GLUTE_CURTSY_LUNGE = "Lunge chéo chân (Curtsy)"
    const val GLUTE_45_BACK_EXTENSION = "Ưỡn hông ghế 45 độ (thiên mông)"
    const val GLUTE_SEATED_BAND_ABDUCTION = "Mở đùi dây kháng lực ngồi"

    const val DELT_MACHINE_SHOULDER_PRESS = "Đẩy vai trên máy"
    const val DELT_CABLE_LATERAL_RAISE = "Nâng cáp sang ngang một tay"
    const val DELT_REVERSE_PEC_DECK = "Bay ngược trên máy (vai sau)"
    const val DELT_DB_UPRIGHT_ROW = "Kéo tạ đơn thẳng đứng"
    const val DELT_CABLE_UPRIGHT_ROW = "Kéo cáp thẳng đứng"
    const val DELT_LYING_REAR_RAISE = "Nâng tạ vai sau nằm sấp"
    const val DELT_PIKE_PUSHUP = "Hít đất chữ V (Pike Push-up)"
    const val DELT_BAND_PULL_APART = "Kéo giãn dây kháng lực"
    const val DELT_CABLE_EXTERNAL_ROTATION = "Xoay vai ngoài với cáp"
    const val DELT_BAND_LATERAL_RAISE = "Nâng dây kháng lực sang ngang"

    const val BICEPS_ALTERNATING_DB_CURL = "Cuốn tạ đơn luân phiên"
    const val BICEPS_CROSS_BODY_HAMMER_CURL = "Cuốn búa chéo người"
    const val BICEPS_SPIDER_CURL = "Cuốn tay Spider"
    const val BICEPS_CABLE_PREACHER_CURL = "Cuốn tay ghế Scott với cáp"
    const val BICEPS_HIGH_CABLE_CURL = "Cuốn tay cáp cao"
    const val BICEPS_DB_PREACHER_CURL = "Cuốn tạ đơn ghế Scott một tay"
    const val BICEPS_BAND_CURL = "Cuốn tay dây kháng lực"
    const val BICEPS_DRAG_CURL = "Cuốn tay kéo dọc thân (Drag Curl)"

    const val TRICEPS_DIAMOND_PUSHUP = "Hít đất kim cương"
    const val TRICEPS_SEATED_DB_OVERHEAD = "Đẩy tạ đơn tay sau qua đầu ngồi"
    const val TRICEPS_SINGLE_ARM_CABLE_EXTENSION = "Duỗi cáp tay sau một tay"
    const val TRICEPS_REVERSE_GRIP_PUSHDOWN = "Đẩy cáp tay sau ngửa tay"
    const val TRICEPS_VBAR_PUSHDOWN = "Đẩy cáp tay sau thanh chữ V"
    const val TRICEPS_JM_PRESS = "JM Press"
    const val TRICEPS_BAND_PUSHDOWN = "Đẩy dây kháng lực tay sau"

    const val ABS_LYING_LEG_RAISE = "Nâng chân nằm"
    const val ABS_BENT_KNEE_HIP_RAISE = "Nâng hông gập gối"
    const val ABS_CROSS_BODY_CRUNCH = "Gập bụng chéo"
    const val ABS_DB_SIDE_BEND = "Nghiêng người tạ đơn"
    const val ABS_BALL_CRUNCH = "Gập bụng trên bóng tập"
    const val ABS_BALL_KNEE_TUCK = "Kéo gối trên bóng tập"
    const val ABS_FLUTTER_KICKS = "Đá chân luân phiên (Flutter Kicks)"
    const val ABS_MOUNTAIN_CLIMBER = "Leo núi (Mountain Climber)"
    const val ABS_HOLLOW_HOLD = "Giữ thân thuyền (Hollow Hold)"
    const val ABS_BIRD_DOG = "Bird Dog"
    const val ABS_PALLOF_PRESS = "Pallof Press chống xoay"
    const val ABS_CABLE_WOODCHOP = "Chặt gỗ với cáp (Woodchop)"
    const val ABS_CAPTAINS_CHAIR_KNEE_RAISE = "Nâng gối trên xà kép"
    const val ABS_PLANK_SHOULDER_TAP = "Plank chạm vai"

    const val CARDIO_BURPEE = "Burpee"
    const val CARDIO_JUMPING_JACK = "Bật nhảy dang tay chân (Jumping Jack)"
    const val CARDIO_HIGH_KNEES = "Chạy nâng cao gối"
    const val CARDIO_INCLINE_WALK = "Đi bộ dốc trên máy"
    const val CARDIO_BATTLE_ROPE = "Đánh dây thừng (Battle Rope)"
    const val CARDIO_SHADOW_BOXING = "Đấm gió (Shadow Boxing)"
    const val CARDIO_AIR_BIKE_MACHINE = "Xe đạp gió (Air Bike)"

    const val STRETCH_HIP_FLEXOR = "Giãn cơ gập hông quỳ gối"
    const val STRETCH_PIGEON = "Tư thế bồ câu"
    const val STRETCH_FIGURE_FOUR = "Giãn mông chéo chân nằm"
    const val STRETCH_BUTTERFLY = "Giãn háng ngồi (Butterfly)"
    const val STRETCH_COBRA = "Tư thế rắn hổ mang"
    const val STRETCH_OPEN_BOOK = "Xoay ngực nằm nghiêng (Open Book)"
    const val STRETCH_DOORWAY_CHEST = "Giãn ngực ở khung cửa"
    const val STRETCH_ANKLE_CIRCLES = "Xoay cổ chân"
    const val STRETCH_KNEE_CIRCLES = "Xoay gối"
    const val STRETCH_DEEP_SQUAT_HOLD = "Ngồi xổm sâu giữ tư thế"
    const val STRETCH_SHOULDER_DISLOCATE = "Xoay vai với gậy"
    const val STRETCH_NECK_SIDE = "Giãn cổ nghiêng"

    const val FUNC_KETTLEBELL_SWING = "Vung tạ ấm (Kettlebell Swing)"
    const val FUNC_DB_THRUSTER = "Squat đẩy tạ đơn (Thruster)"
    const val FUNC_MED_BALL_SLAM = "Đập bóng tạ (Ball Slam)"

    const val FOREARM_DEAD_HANG = "Treo xà tĩnh (Dead Hang)"
    const val FOREARM_REVERSE_PLATE_CURL = "Cuốn đĩa tạ úp tay"

    /**
     * Earlier names of renamed Kotlin seeds (current name → names an older version seeded). Seeding
     * matches rows by these names, so a rename updates the existing row (same id, history, uuid)
     * instead of inserting a second one; program files exported before a rename still resolve.
     * Never remove an entry. The catalog asset carries the same names as `formerVi` (ExerciseCatalogTest
     * checks they agree), plus the former names of renamed JSON-only exercises.
     */
    val FORMER_NAMES: Map<String, List<String>> = mapOf(
        FUNC_CLEAN_AND_JERK to listOf("Cử tạ giật đẩy"),
        FUNC_CLEAN to listOf("Cử tạ giật (Clean)"),
        FUNC_SNATCH to listOf("Cử tạ thẳng (Snatch)"),
        FUNC_HANG_CLEAN to listOf("Clean từ đùi (Hang Clean)"),
        DELT_SEATED_MILITARY_PRESS to listOf("Đẩy vai tạ đòn ngồi sau gáy"),
    )

    /** [FORMER_NAMES] inverted: an old name → the current one. */
    val CURRENT_NAME_BY_FORMER: Map<String, String> =
        FORMER_NAMES.flatMap { (current, former) -> former.map { it to current } }.toMap()
}

/** Seed content sourced from `UI Handoff/FitViet Prototype v2.dc.html` (screens 1c, 1d, 1e, 1g, 1i, 2c). */
object SeedData {

    /** P1-8: every built-in program is a [ProgramPresets] parameter set (the first three are the
     * original seed programs, unchanged). [DatabaseSeeder] inserts the ones missing by title. */
    val programs: List<ProgramEntity> = ProgramPresets.all.map { it.toEntity() }

    val exercises = listOf(
        ExerciseEntity(
            nameVi = SeedExerciseNames.BENCH_PRESS,
            nameEn = "Barbell Bench Press",
            gifAsset = "barbell-bench-press.gif",
            primaryMuscle = "Ngực · chính",
            secondaryMuscles = listOf("Vai trước", "Tay sau"),
            // Hand-authored (Gate 44 review follow-up): chest is the prime mover, triceps
            // contribute heavily especially through lockout (more than front delts), front delts
            // assist throughout but less than triceps.
            involvementPercents = listOf(55, 20, 25),
            equipment = "Tạ đòn + ghế",
            instructions = listOf(
                "Nằm trên ghế, mắt dưới thanh đòn, chân đặt chắc xuống sàn.",
                "Nắm đòn rộng hơn vai, siết bả vai, hạ đòn chạm giữa ngực.",
                "Đẩy đòn lên theo đường thẳng, thở ra khi đẩy.",
                "Không nảy đòn trên ngực, giữ cổ tay thẳng.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 4,
            suggestedRepsMin = 8,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 90,
            muscleGroupCode = MuscleGroup.CHEST.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.SHOULDER_PRESS,
            nameEn = "Dumbbell Shoulder Press",
            gifAsset = "db-shoulder-press.gif",
            primaryMuscle = "Vai trước · chính",
            secondaryMuscles = listOf("Vai giữa", "Tay sau"),
            involvementPercents = listOf(55, 23, 22),
            equipment = "Tạ đơn + ghế",
            instructions = listOf(
                "Ngồi thẳng lưng, tạ đơn ngang vai, lòng bàn tay hướng ra trước.",
                "Siết bụng, đẩy tạ thẳng lên trên đầu, thở ra khi đẩy.",
                "Hạ tạ có kiểm soát về vị trí ngang vai, không khóa khuỷu tay khi đẩy hết.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 4,
            suggestedRepsMin = 8,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 90,
            muscleGroupCode = MuscleGroup.DELTOIDS.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        // Superset pair (2c demo): "↓ không nghỉ ↓" between A1/A2, matching the prototype's
        // Cable fly (15kg×12, Ngực) + Lateral raise (8kg×15, Vai giữa). The prototype's 2c canvas
        // only shows the exercise name/weight/reps for these, not a detail screen (1d) like bench
        // press gets — instructions below are written to match its style, not verbatim from spec.
        ExerciseEntity(
            nameVi = SeedExerciseNames.CABLE_FLY,
            nameEn = "Cable Fly",
            gifAsset = "cable-fly.gif",
            primaryMuscle = "Ngực · chính",
            secondaryMuscles = listOf("Vai trước"),
            involvementPercents = listOf(80, 20),
            equipment = "Máy cáp",
            instructions = listOf(
                "Đứng giữa hai cột cáp, tay cầm ngang vai, khuỷu tay hơi gập.",
                "Kéo hai tay vào giữa trước ngực theo đường vòng cung, siết cơ ngực ở điểm cuối.",
                "Trở về từ từ, giữ lực căng ở cáp suốt hiệp.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 12,
            suggestedRepsMax = 15,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.CHEST.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.LATERAL_RAISE,
            nameEn = "Lateral Raise",
            gifAsset = "lateral-raise.gif",
            primaryMuscle = "Vai giữa · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Tạ đơn",
            instructions = listOf(
                "Đứng thẳng, tạ đơn hai bên hông, khuỷu tay hơi gập.",
                "Nâng tạ sang ngang tới độ cao vai, giữ 1 giây ở đỉnh.",
                "Hạ tạ có kiểm soát, không dùng lực đà.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 12,
            suggestedRepsMax = 15,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.DELTOIDS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        // Gate 9 — library expansion covering the muscle groups 1c/1e's original 4 exercises left
        // untouched (legs, back, arms, core). Not part of the fixed Gate 4 workout demo plan; these
        // are reachable via 1c's search and their own 1d detail screen. Instructions below are
        // concise Vietnamese technique summaries (not literal translations) sourced from
        // free-exercise-db, matching the style of the original 4 — see licenses/exercise-photos/.
        ExerciseEntity(
            nameVi = SeedExerciseNames.SQUAT,
            nameEn = "Barbell Squat",
            gifAsset = "barbell-squat.gif",
            primaryMuscle = "Đùi trước · chính",
            secondaryMuscles = listOf("Mông", "Đùi sau", "Bắp chân"),
            // Hand-authored (Gate 44 review follow-up), not the movement-type/count formula:
            // knee-extension-dominant, glutes are the major hip-extension co-mover, hamstrings
            // assist as hip extensors/knee stabilizers, calves are a minor ankle stabilizer.
            involvementPercents = listOf(45, 25, 20, 10),
            equipment = "Tạ đòn + giá đỡ",
            instructions = listOf(
                "Đặt đòn tạ sau gáy trên giá đỡ, bước ra với chân rộng bằng vai, mũi chân hơi mở.",
                "Hít vào, gập gối và hông hạ người xuống, giữ lưng thẳng và đầu gối không vượt quá mũi chân.",
                "Hạ tới khi đùi song song sàn, sau đó đạp gót chân đẩy người lên, thở ra khi đứng dậy.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 4,
            suggestedRepsMin = 6,
            suggestedRepsMax = 10,
            suggestedRestSeconds = 120,
            muscleGroupCode = MuscleGroup.LEGS.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.ADVANCED.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.DEADLIFT,
            nameEn = "Barbell Deadlift",
            gifAsset = "barbell-deadlift.gif",
            primaryMuscle = "Lưng dưới · chính",
            secondaryMuscles = listOf("Mông", "Đùi sau", "Lưng giữa"),
            // Hand-authored (Gate 44 review follow-up): a conventional deadlift's real prime
            // movers are the hip extensors (glutes/hamstrings) working with the erectors as an
            // isometric stabilizer, not a single dominant mover — hence the flatter split here
            // than the formula's 50/17/17/16 would have produced.
            involvementPercents = listOf(30, 30, 25, 15),
            equipment = "Tạ đòn",
            instructions = listOf(
                "Đứng trước đòn tạ, chân rộng bằng vai, cúi người nắm đòn với lưng thẳng, ngực ưỡn.",
                "Đẩy sàn bằng gót chân và duỗi hông để nâng đòn lên, giữ đòn sát người suốt quãng đường.",
                "Ở tư thế đứng thẳng, siết mông và lưng; sau đó hạ đòn có kiểm soát về sàn.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 4,
            suggestedRepsMin = 5,
            suggestedRepsMax = 8,
            suggestedRestSeconds = 150,
            muscleGroupCode = MuscleGroup.BACK.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.ADVANCED.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.LAT_PULLDOWN,
            nameEn = "Wide-Grip Lat Pulldown",
            gifAsset = "lat-pulldown.gif",
            primaryMuscle = "Xô · chính",
            secondaryMuscles = listOf("Tay trước", "Vai"),
            // Hand-authored (Gate 44 review follow-up): lats are the clear prime mover, biceps
            // assist substantially through elbow flexion, shoulders are a minor stabilizer.
            involvementPercents = listOf(65, 25, 10),
            equipment = "Máy cáp",
            instructions = listOf(
                "Ngồi vào máy, nắm thanh kéo rộng hơn vai, ngả người ra sau nhẹ khoảng 30 độ.",
                "Kéo thanh xuống chạm ngực trên, siết xô và kéo vai xuống-ra sau, thở ra khi kéo.",
                "Trở về từ từ đến khi tay duỗi thẳng, cảm nhận xô được kéo giãn.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 4,
            suggestedRepsMin = 8,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 90,
            muscleGroupCode = MuscleGroup.BACK.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.BENT_OVER_ROW,
            nameEn = "Bent Over Barbell Row",
            gifAsset = "bent-over-row.gif",
            primaryMuscle = "Lưng giữa · chính",
            secondaryMuscles = listOf("Tay trước", "Xô", "Vai"),
            // Hand-authored (Gate 44 review follow-up): mid-back and lats share the pulling load
            // heavily in a bent-over row (lats given more than the formula's flat 17% would),
            // biceps assist the pull, rear delts are a minor stabilizer.
            involvementPercents = listOf(40, 20, 30, 10),
            equipment = "Tạ đòn",
            instructions = listOf(
                "Gập gối nhẹ, cúi người từ hông tới khi lưng gần song song sàn, đòn tạ treo trước người.",
                "Giữ lưng thẳng và thân trên cố định, kéo đòn về phía bụng, khuỷu tay sát người.",
                "Siết lưng giữa ở điểm cuối, sau đó hạ đòn có kiểm soát về vị trí ban đầu.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 4,
            suggestedRepsMin = 8,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 90,
            muscleGroupCode = MuscleGroup.BACK.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.BARBELL_CURL,
            nameEn = "Barbell Curl",
            gifAsset = "barbell-curl.gif",
            primaryMuscle = "Tay trước · chính",
            secondaryMuscles = listOf("Cẳng tay"),
            involvementPercents = listOf(80, 20),
            equipment = "Tạ đòn",
            instructions = listOf(
                "Đứng thẳng, nắm đòn rộng bằng vai, lòng bàn tay hướng ra trước, khuỷu tay sát người.",
                "Giữ cánh tay trên cố định, cuốn đòn lên bằng lực tay trước, thở ra khi cuốn.",
                "Siết tay trước ở đỉnh, sau đó hạ đòn có kiểm soát về vị trí ban đầu.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.BICEPS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.TRICEPS_PUSHDOWN,
            nameEn = "Triceps Pushdown",
            gifAsset = "triceps-pushdown.gif",
            primaryMuscle = "Tay sau · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Máy cáp",
            instructions = listOf(
                "Đứng trước máy cáp, nắm thanh chữ V hoặc thanh thẳng, khuỷu tay sát người và cố định.",
                "Đẩy thanh xuống tới khi tay duỗi thẳng, chỉ có cẳng tay di chuyển, thở ra khi đẩy.",
                "Giữ 1 giây ở điểm cuối, sau đó thả lên có kiểm soát về vị trí ban đầu.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 15,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.TRICEPS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.LEG_PRESS,
            nameEn = "Leg Press",
            gifAsset = "leg-press.gif",
            primaryMuscle = "Đùi trước · chính",
            secondaryMuscles = listOf("Mông", "Đùi sau", "Bắp chân"),
            involvementPercents = listOf(50, 17, 17, 16),
            equipment = "Máy đạp đùi",
            instructions = listOf(
                "Ngồi vào máy, đặt chân lên bệ đạp rộng bằng vai, tháo chốt an toàn.",
                "Hít vào, hạ bệ đạp có kiểm soát tới khi đùi và cẳng chân tạo góc 90 độ.",
                "Đạp bệ trở về vị trí ban đầu bằng gót chân, không khóa thẳng gối, thở ra khi đạp.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 4,
            suggestedRepsMin = 10,
            suggestedRepsMax = 15,
            suggestedRestSeconds = 90,
            muscleGroupCode = MuscleGroup.LEGS.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.LUNGE,
            nameEn = "Dumbbell Lunges",
            gifAsset = "dumbbell-lunges.gif",
            primaryMuscle = "Đùi trước · chính",
            secondaryMuscles = listOf("Mông", "Đùi sau", "Bắp chân"),
            involvementPercents = listOf(50, 17, 17, 16),
            equipment = "Tạ đơn",
            instructions = listOf(
                "Đứng thẳng, mỗi tay cầm một tạ đơn, thân trên giữ thẳng.",
                "Bước một chân lên trước khoảng 60cm, hạ người xuống, đầu gối trước không vượt mũi chân.",
                "Đạp gót chân trước để trở về vị trí đứng, đổi chân sau khi hoàn thành số lần quy định.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 75,
            muscleGroupCode = MuscleGroup.LEGS.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.CRUNCH,
            nameEn = "Crunches",
            gifAsset = "crunches.gif",
            primaryMuscle = "Bụng · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Không thiết bị",
            instructions = listOf(
                "Nằm ngửa, gối gập, hai tay đặt nhẹ hai bên đầu, không đan tay sau gáy.",
                "Ép lưng dưới xuống sàn, cuộn vai lên khỏi sàn khoảng 10cm, siết bụng và thở ra.",
                "Giữ 1 giây ở điểm cuối, sau đó hạ xuống chậm rãi có kiểm soát.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 15,
            suggestedRepsMax = 20,
            suggestedRestSeconds = 45,
            muscleGroupCode = MuscleGroup.ABS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.PUSHUP,
            nameEn = "Pushups",
            gifAsset = "pushups.gif",
            primaryMuscle = "Ngực · chính",
            secondaryMuscles = listOf("Vai", "Tay sau"),
            involvementPercents = listOf(55, 23, 22),
            equipment = "Không thiết bị",
            instructions = listOf(
                "Chống hai tay xuống sàn rộng bằng vai, thân người thẳng từ đầu đến gót chân.",
                "Hít vào, hạ người xuống tới khi ngực gần chạm sàn, khuỷu tay hướng chéo ra sau.",
                "Đẩy người lên trở lại vị trí ban đầu, siết ngực và thở ra khi đẩy.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 15,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.CHEST.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        // Gate 26 — Gluteus + Forearm library expansion, curated from free-exercise-db (same
        // source/license as the original photos, see licenses/exercise-photos/). Instructions are
        // concise Vietnamese technique summaries, not literal translations, matching the style of
        // the original 14.
        ExerciseEntity(
            nameVi = SeedExerciseNames.GLUTE_BARBELL_HIP_THRUST,
            nameEn = "Barbell Hip Thrust",
            gifAsset = "barbell-hip-thrust.gif",
            primaryMuscle = "Mông · chính",
            secondaryMuscles = listOf("Đùi sau", "Bắp chân"),
            // Hand-authored (Gate 44 review follow-up): hip thrusts are the most glute-isolated
            // compound movement in this library — glutes dominate far more than the formula's
            // 55% would suggest, hamstrings assist, calves are a minor stabilizer.
            involvementPercents = listOf(70, 25, 5),
            equipment = "Tạ đòn + ghế",
            instructions = listOf(
                "Ngồi trên sàn, lưng trên tựa vào mép ghế, đặt thanh đòn tạ ngang qua hông (lót đệm để giảm đau).",
                "Đạp gót chân xuống sàn, đẩy hông lên cao hết mức, siết chặt mông ở đỉnh chuyển động.",
                "Hạ hông xuống có kiểm soát về vị trí ban đầu, không để lưng dưới chạm sàn.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 4,
            suggestedRepsMin = 8,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 90,
            muscleGroupCode = MuscleGroup.GLUTEUS.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.GLUTE_BARBELL_BRIDGE,
            nameEn = "Barbell Glute Bridge",
            gifAsset = "barbell-glute-bridge.gif",
            primaryMuscle = "Mông · chính",
            secondaryMuscles = listOf("Đùi sau", "Bắp chân"),
            involvementPercents = listOf(55, 23, 22),
            equipment = "Tạ đòn",
            instructions = listOf(
                "Nằm ngửa trên sàn, đặt thanh đòn tạ ngang hông, gối gập, hai bàn chân đặt phẳng.",
                "Đạp gót chân, đẩy hông lên cao, siết mông ở đỉnh chuyển động, giữ 1 giây.",
                "Hạ hông xuống có kiểm soát về vị trí ban đầu.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 4,
            suggestedRepsMin = 10,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 75,
            muscleGroupCode = MuscleGroup.GLUTEUS.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.GLUTE_KICKBACK,
            nameEn = "Glute Kickback",
            gifAsset = "glute-kickback.gif",
            primaryMuscle = "Mông · chính",
            secondaryMuscles = listOf("Đùi sau"),
            involvementPercents = listOf(65, 35),
            equipment = "Không thiết bị",
            instructions = listOf(
                "Quỳ trên sàn, hai tay chống thẳng dưới vai, gối tạo góc 90 độ, lưng thẳng.",
                "Siết mông, đá một chân ra sau lên ngang lưng, giữ 1 giây ở đỉnh, thở ra khi đá.",
                "Hạ chân về vị trí ban đầu, đổi bên sau khi hoàn thành số lần quy định.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 12,
            suggestedRepsMax = 15,
            suggestedRestSeconds = 45,
            muscleGroupCode = MuscleGroup.GLUTEUS.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.GLUTE_SINGLE_LEG_BRIDGE,
            nameEn = "Single Leg Glute Bridge",
            gifAsset = "single-leg-glute-bridge.gif",
            primaryMuscle = "Mông · chính",
            secondaryMuscles = listOf("Đùi sau"),
            involvementPercents = listOf(80, 20),
            equipment = "Không thiết bị",
            instructions = listOf(
                "Nằm ngửa, gối gập, bàn chân phẳng trên sàn, co một chân lên sát ngực.",
                "Đạp gót chân trụ, đẩy hông lên cao hết mức, siết mông ở đỉnh.",
                "Hạ hông xuống có kiểm soát, đổi chân sau khi hoàn thành số lần quy định.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 45,
            muscleGroupCode = MuscleGroup.GLUTEUS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.GLUTE_BUTT_LIFT,
            nameEn = "Butt Lift (Bridge)",
            gifAsset = "butt-lift-bridge.gif",
            primaryMuscle = "Mông · chính",
            secondaryMuscles = listOf("Đùi sau"),
            involvementPercents = listOf(80, 20),
            equipment = "Không thiết bị",
            instructions = listOf(
                "Nằm ngửa, hai tay xuôi hai bên, gối gập, hai bàn chân rộng bằng vai.",
                "Đạp gót chân, nâng hông lên khỏi sàn, giữ lưng thẳng, thở ra khi nâng, giữ 1 giây ở đỉnh.",
                "Hạ hông xuống từ từ về vị trí ban đầu, hít vào khi hạ.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 12,
            suggestedRepsMax = 15,
            suggestedRestSeconds = 45,
            muscleGroupCode = MuscleGroup.GLUTEUS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.GLUTE_PHYSIOBALL_BRIDGE,
            nameEn = "Physioball Hip Bridge",
            gifAsset = "physioball-hip-bridge.gif",
            primaryMuscle = "Mông · chính",
            secondaryMuscles = listOf("Đùi sau"),
            involvementPercents = listOf(65, 35),
            equipment = "Bóng tập",
            instructions = listOf(
                "Tựa vùng vai lên bóng tập, hông không chạm sàn, hai bàn chân đặt phẳng rộng bằng vai.",
                "Dùng lực mông và đùi sau đẩy hông lên cao, giữ thăng bằng trên bóng.",
                "Giữ 1 giây ở đỉnh, sau đó hạ hông về vị trí ban đầu có kiểm soát.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 12,
            suggestedRepsMax = 15,
            suggestedRestSeconds = 45,
            muscleGroupCode = MuscleGroup.GLUTEUS.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.GLUTE_CABLE_KICKBACK,
            nameEn = "One-Legged Cable Kickback",
            gifAsset = "one-legged-cable-kickback.gif",
            primaryMuscle = "Mông · chính",
            secondaryMuscles = listOf("Đùi sau"),
            involvementPercents = listOf(80, 20),
            equipment = "Máy cáp",
            instructions = listOf(
                "Gắn dây cáp vào cổ chân, đứng đối diện máy cách khoảng 60cm, hai tay bám khung máy để giữ thăng bằng.",
                "Siết bụng, đá chân ra sau theo đường vòng cung tới hết tầm, siết mông và giữ 1 giây ở đỉnh.",
                "Đưa chân về vị trí ban đầu có kiểm soát, hoàn thành đủ số lần rồi đổi chân.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 12,
            suggestedRepsMax = 15,
            suggestedRestSeconds = 45,
            muscleGroupCode = MuscleGroup.GLUTEUS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.GLUTE_PULL_THROUGH,
            nameEn = "Pull Through",
            gifAsset = "pull-through.gif",
            primaryMuscle = "Mông · chính",
            secondaryMuscles = listOf("Đùi sau", "Lưng dưới"),
            involvementPercents = listOf(55, 23, 22),
            equipment = "Máy cáp",
            instructions = listOf(
                "Đứng quay lưng vào máy cáp thấp, hai chân đứng rộng hai bên dây cáp, nắm dây giữa hai chân.",
                "Gập hông, đưa tay ra sau càng xa càng tốt, gối hơi gập, giữ tay thẳng.",
                "Đẩy hông về trước để đứng thẳng dậy, lực chủ yếu đến từ hông, không dùng vai kéo.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 12,
            suggestedRepsMax = 15,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.GLUTEUS.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.GLUTE_STEP_UP,
            nameEn = "Step-up with Knee Raise",
            gifAsset = "step-up-with-knee-raise.gif",
            primaryMuscle = "Mông · chính",
            secondaryMuscles = listOf("Đùi sau", "Đùi trước"),
            involvementPercents = listOf(55, 23, 22),
            equipment = "Bục/ghế",
            instructions = listOf(
                "Đứng đối diện bục hoặc ghế có độ cao phù hợp, hai chân chụm.",
                "Bước một chân lên bục, đạp qua hông và gối chân trước để đứng thẳng lên, đồng thời nâng gối chân sau lên cao.",
                "Bước xuống trở lại vị trí ban đầu, đổi chân sau khi hoàn thành số lần quy định.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.GLUTEUS.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.GLUTE_BAND_HIP_EXTENSION,
            nameEn = "Hip Extension with Bands",
            gifAsset = "hip-extension-with-bands.gif",
            primaryMuscle = "Mông · chính",
            secondaryMuscles = listOf("Đùi sau"),
            involvementPercents = listOf(65, 35),
            equipment = "Dây kháng lực",
            instructions = listOf(
                "Cố định một đầu dây kháng lực vào cột thấp, đầu kia buộc vào cổ chân, đứng đối diện điểm cố định và bám cột để giữ thăng bằng.",
                "Giữ đầu và ngực thẳng, đưa chân có dây ra sau càng xa càng tốt, giữ gối thẳng.",
                "Đưa chân trở về vị trí ban đầu có kiểm soát, hoàn thành đủ số lần rồi đổi chân.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 15,
            suggestedRepsMax = 15,
            suggestedRestSeconds = 45,
            muscleGroupCode = MuscleGroup.GLUTEUS.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.FOREARM_CABLE_WRIST_CURL,
            nameEn = "Cable Wrist Curl",
            gifAsset = "cable-wrist-curl.gif",
            primaryMuscle = "Cẳng tay · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Máy cáp",
            instructions = listOf(
                "Ngồi trước máy cáp thấp gắn thanh thẳng, nắm thanh với lòng bàn tay ngửa lên, cẳng tay tựa lên đùi, cổ tay thả lỏng qua khỏi gối.",
                "Cuốn cổ tay lên cao hết mức, siết và giữ 1 giây, thở ra khi cuốn.",
                "Hạ cổ tay xuống có kiểm soát về vị trí ban đầu, chỉ cổ tay chuyển động, cẳng tay giữ cố định.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 15,
            suggestedRepsMax = 20,
            suggestedRestSeconds = 45,
            muscleGroupCode = MuscleGroup.FOREARM.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.FOREARM_BARBELL_WRIST_CURL_UP,
            nameEn = "Palms-Up Barbell Wrist Curl Over A Bench",
            gifAsset = "palms-up-barbell-wrist-curl.gif",
            primaryMuscle = "Cẳng tay · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Tạ đòn + ghế",
            instructions = listOf(
                "Quỳ trước ghế phẳng, nắm thanh đòn tạ với lòng bàn tay ngửa lên, đặt cẳng tay tựa lên ghế, cổ tay thả lỏng qua mép ghế.",
                "Cuốn cổ tay lên cao hết mức và thở ra, giữ cẳng tay cố định.",
                "Hạ cổ tay xuống có kiểm soát về vị trí ban đầu, hít vào khi hạ.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 15,
            suggestedRepsMax = 20,
            suggestedRestSeconds = 45,
            muscleGroupCode = MuscleGroup.FOREARM.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.FOREARM_BARBELL_WRIST_CURL_DOWN,
            nameEn = "Palms-Down Wrist Curl Over A Bench",
            gifAsset = "palms-down-wrist-curl.gif",
            primaryMuscle = "Cẳng tay · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Tạ đòn + ghế",
            instructions = listOf(
                "Quỳ trước ghế phẳng, nắm thanh đòn tạ với lòng bàn tay úp xuống, đặt cẳng tay tựa lên ghế, cổ tay thả lỏng qua mép ghế.",
                "Cuốn cổ tay lên cao hết mức và thở ra, giữ cẳng tay cố định.",
                "Hạ cổ tay xuống có kiểm soát về vị trí ban đầu, hít vào khi hạ.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 15,
            suggestedRepsMax = 20,
            suggestedRestSeconds = 45,
            muscleGroupCode = MuscleGroup.FOREARM.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.FOREARM_DUMBBELL_WRIST_CURL_UP,
            nameEn = "Seated Dumbbell Palms-Up Wrist Curl",
            gifAsset = "seated-dumbbell-palms-up-wrist-curl.gif",
            primaryMuscle = "Cẳng tay · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Tạ đơn + ghế",
            instructions = listOf(
                "Ngồi trên mép ghế, hai tay cầm tạ đơn với lòng bàn tay ngửa lên, cẳng tay tựa lên đùi, cổ tay thả lỏng qua đầu gối.",
                "Cuốn cổ tay lên cao hết mức và thở ra, giữ cẳng tay cố định.",
                "Hạ cổ tay xuống có kiểm soát về vị trí ban đầu, hít vào khi hạ.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 15,
            suggestedRepsMax = 20,
            suggestedRestSeconds = 45,
            muscleGroupCode = MuscleGroup.FOREARM.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.FOREARM_DUMBBELL_WRIST_CURL_DOWN,
            nameEn = "Seated Dumbbell Palms-Down Wrist Curl",
            gifAsset = "seated-dumbbell-palms-down-wrist-curl.gif",
            primaryMuscle = "Cẳng tay · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Tạ đơn + ghế",
            instructions = listOf(
                "Ngồi trên mép ghế, hai tay cầm tạ đơn với lòng bàn tay úp xuống, cẳng tay tựa lên đùi, cổ tay thả lỏng qua đầu gối.",
                "Cuốn cổ tay lên cao hết mức và thở ra, giữ cẳng tay cố định.",
                "Hạ cổ tay xuống có kiểm soát về vị trí ban đầu, hít vào khi hạ.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 15,
            suggestedRepsMax = 20,
            suggestedRestSeconds = 45,
            muscleGroupCode = MuscleGroup.FOREARM.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.FOREARM_WRIST_ROLLER,
            nameEn = "Wrist Roller",
            gifAsset = "wrist-roller.gif",
            primaryMuscle = "Cẳng tay · chính",
            secondaryMuscles = listOf("Vai"),
            involvementPercents = listOf(80, 20),
            equipment = "Dụng cụ cuốn cổ tay",
            instructions = listOf(
                "Đứng thẳng, hai tay cầm thanh cuốn với lòng bàn tay úp xuống, nâng hai tay duỗi thẳng song song sàn.",
                "Xoay cổ tay luân phiên để cuốn dây, kéo tạ lên tới thanh.",
                "Từ từ xoay ngược chiều để hạ tạ xuống có kiểm soát về vị trí ban đầu.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 8,
            suggestedRepsMax = 10,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.FOREARM.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.FOREARM_PLATE_PINCH,
            nameEn = "Plate Pinch",
            gifAsset = "plate-pinch.gif",
            primaryMuscle = "Cẳng tay · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Đĩa tạ",
            instructions = listOf(
                "Chọn hai đĩa tạ mặt trơn, úp mặt trơn ra ngoài, ghép lại với nhau.",
                "Dùng ngón tay và ngón cái kẹp chặt hai đĩa tạ, nhấc lên khỏi sàn.",
                "Giữ tư thế kẹp càng lâu càng tốt, sau đó đổi tay.",
            ),
            // A hold-style exercise — reps model "1 lần giữ" (one full hold), same simplification
            // as GLUTE-adjacent carry-style movements below; the schema has no duration field.
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 1,
            suggestedRepsMax = 1,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.FOREARM.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.FOREARM_FINGER_CURLS,
            nameEn = "Finger Curls",
            gifAsset = "finger-curls.gif",
            primaryMuscle = "Cẳng tay · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Tạ đòn",
            instructions = listOf(
                "Đứng thẳng, hai tay cầm thanh đòn tạ với lòng bàn tay ngửa lên, rộng bằng vai.",
                "Hạ thanh tạ xuống bằng cách duỗi các ngón tay, để tạ lăn xuống lòng bàn tay, chỉ giữ bằng đốt ngón cuối.",
                "Cuốn tạ lên cao hết mức bằng cách nắm chặt các ngón tay lại, thở ra khi cuốn, giữ 1 giây ở đỉnh.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 15,
            suggestedRepsMax = 20,
            suggestedRestSeconds = 45,
            muscleGroupCode = MuscleGroup.FOREARM.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.FOREARM_RICKSHAW_CARRY,
            nameEn = "Rickshaw Carry",
            gifAsset = "rickshaw-carry.gif",
            primaryMuscle = "Cẳng tay · chính",
            secondaryMuscles = listOf("Bụng", "Mông", "Đùi sau", "Lưng dưới"),
            involvementPercents = listOf(45, 14, 14, 14, 13),
            equipment = "Khung kéo tạ",
            instructions = listOf(
                "Đứng giữa khung tạ đã có tải trọng phù hợp, nắm chặt hai tay cầm.",
                "Đạp gót chân để nhấc khung lên, giữ ngực và đầu thẳng, lưng không cong.",
                "Bước đi nhanh và có kiểm soát tới điểm đích, sau đó hạ khung xuống sàn.",
            ),
            // Carry-style exercise — reps model "1 lượt đi" (one full carry), same simplification
            // as Plate Pinch above.
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 1,
            suggestedRepsMax = 1,
            suggestedRestSeconds = 90,
            muscleGroupCode = MuscleGroup.FOREARM.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        // Gate 27 — Functional + Cardio library expansion, same curation/sourcing as Gate 26.
        ExerciseEntity(
            nameVi = SeedExerciseNames.FUNC_CLEAN_AND_JERK,
            nameEn = "Clean and Jerk",
            gifAsset = "clean-and-jerk.gif",
            primaryMuscle = "Toàn thân · chính",
            secondaryMuscles = listOf("Vai", "Đùi trước", "Mông", "Lưng dưới"),
            involvementPercents = emptyList(),
            equipment = "Tạ đòn",
            instructions = listOf(
                "Đứng trước thanh đòn tạ sát ống chân, nắm tạ rộng hơn vai, hạ hông thấp, lưng thẳng, ngực ưỡn.",
                "Kéo tạ qua đầu gối rồi bung mạnh hông-gối-cổ chân tạo lực bật, kéo tạ lên cao và thu người xuống nhận tạ ở tư thế squat trước, tạ tựa trên vai.",
                "Đứng thẳng dậy, hạ nhẹ gối rồi bật đẩy tạ qua đầu, tách chân để nhận tạ, cuối cùng đứng thẳng khóa tay hoàn thành động tác.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 5,
            suggestedRepsMin = 1,
            suggestedRepsMax = 3,
            suggestedRestSeconds = 180,
            muscleGroupCode = MuscleGroup.FUNCTIONAL.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.ADVANCED.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.FUNC_CLEAN,
            nameEn = "Clean",
            gifAsset = "clean.gif",
            primaryMuscle = "Đùi sau · chính",
            secondaryMuscles = listOf("Mông", "Lưng dưới", "Vai", "Cẳng tay"),
            involvementPercents = emptyList(),
            equipment = "Tạ đòn",
            instructions = listOf(
                "Đứng trước thanh đòn tạ sát ống chân, nắm tạ rộng hơn vai, hạ hông thấp, lưng thẳng.",
                "Kéo tạ qua đầu gối, bung mạnh hông-gối-cổ chân tạo lực bật để tăng tốc tạ lên cao.",
                "Thu người xuống nhanh, nhận tạ trên vai ở tư thế squat trước, sau đó đứng thẳng dậy hoàn thành động tác.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 5,
            suggestedRepsMin = 2,
            suggestedRepsMax = 3,
            suggestedRestSeconds = 150,
            muscleGroupCode = MuscleGroup.FUNCTIONAL.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.FUNC_SNATCH,
            nameEn = "Snatch",
            gifAsset = "snatch.gif",
            primaryMuscle = "Đùi trước · chính",
            secondaryMuscles = listOf("Tay trước", "Mông", "Đùi sau", "Lưng dưới", "Vai"),
            involvementPercents = emptyList(),
            equipment = "Tạ đòn",
            instructions = listOf(
                "Đứng chân rộng bằng vai, nắm tạ rộng hơn vai, hạ hông xuống như ngồi ghế, lưng thẳng.",
                "Đẩy sàn bằng chân, kéo tạ sát người lên cao, khi tạ ngang đùi thì bung mạnh hông để tạo lực bật tối đa.",
                "Nhanh chóng thu người xuống dưới tạ, khóa thẳng tay đỡ tạ qua đầu ở tư thế squat, sau đó đứng thẳng dậy.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 5,
            suggestedRepsMin = 1,
            suggestedRepsMax = 3,
            suggestedRestSeconds = 180,
            muscleGroupCode = MuscleGroup.FUNCTIONAL.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.FUNC_HANG_CLEAN,
            nameEn = "Hang Clean",
            gifAsset = "hang-clean.gif",
            primaryMuscle = "Đùi trước · chính",
            secondaryMuscles = listOf("Bắp chân", "Cẳng tay", "Mông", "Đùi sau", "Lưng dưới", "Vai"),
            involvementPercents = emptyList(),
            equipment = "Tạ đòn",
            instructions = listOf(
                "Đứng thẳng, nắm tạ rộng bằng vai, hạ tạ xuống ngang giữa đùi, lưng thẳng và hơi ngả trước.",
                "Bung mạnh hông, gối và cổ chân để đẩy tạ lên cao, đồng thời nhún vai về phía tai.",
                "Thu người xuống nhanh, nhận tạ trên vai, sau đó đứng thẳng dậy hoàn thành động tác.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 4,
            suggestedRepsMin = 3,
            suggestedRepsMax = 5,
            suggestedRestSeconds = 120,
            muscleGroupCode = MuscleGroup.FUNCTIONAL.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.FUNC_SLED_PUSH,
            nameEn = "Sled Push",
            gifAsset = "sled-push.gif",
            primaryMuscle = "Đùi trước · chính",
            secondaryMuscles = listOf("Bắp chân", "Ngực", "Mông", "Đùi sau", "Tay sau"),
            involvementPercents = emptyList(),
            equipment = "Xe đẩy tạ",
            instructions = listOf(
                "Đặt mức tạ phù hợp lên xe đẩy, vào tư thế thấp, hai tay nắm chặt tay cầm, tay duỗi thẳng.",
                "Nghiêng người về phía xe, đẩy đi nhanh hết mức có thể, tập trung lực từ hông và gối.",
                "Giữ nhịp bước đều và liên tục cho tới hết quãng đường quy định.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 4,
            suggestedRepsMin = 1,
            suggestedRepsMax = 1,
            suggestedRestSeconds = 90,
            muscleGroupCode = MuscleGroup.FUNCTIONAL.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.FUNC_TIRE_FLIP,
            nameEn = "Tire Flip",
            gifAsset = "tire-flip.gif",
            primaryMuscle = "Đùi trước · chính",
            secondaryMuscles = listOf("Bắp chân", "Ngực", "Cẳng tay", "Mông", "Đùi sau", "Lưng dưới", "Vai", "Tay sau"),
            involvementPercents = emptyList(),
            equipment = "Lốp xe tải",
            instructions = listOf(
                "Nắm chặt mép dưới lốp xe, đứng chân sau rộng, ngực áp sát lốp.",
                "Bung mạnh hông-gối-cổ chân để nâng lốp lên, đẩy tạ qua điểm cân bằng.",
                "Khi lốp nghiêng khoảng 45 độ, bước tới đẩy gối vào lốp và đẩy hẳn lốp lật sang bên kia.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 4,
            suggestedRepsMin = 3,
            suggestedRepsMax = 5,
            suggestedRestSeconds = 90,
            muscleGroupCode = MuscleGroup.FUNCTIONAL.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.FUNC_SANDBAG_LOAD,
            nameEn = "Sandbag Load",
            gifAsset = "sandbag-load.gif",
            primaryMuscle = "Đùi trước · chính",
            secondaryMuscles = listOf("Bụng", "Tay trước", "Bắp chân", "Cẳng tay", "Mông", "Đùi sau", "Lưng dưới", "Vai"),
            involvementPercents = emptyList(),
            equipment = "Bao cát",
            instructions = listOf(
                "Ôm bao cát sát người, luồn tay xuống dưới càng sâu càng tốt.",
                "Bung hông và gối để nhấc bao cát lên cao dần, giữ bao sát thân.",
                "Di chuyển nhanh tới bục, nâng bao cát đặt lên bục, sau đó quay lại lấy bao tiếp theo.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 4,
            suggestedRepsMin = 5,
            suggestedRepsMax = 8,
            suggestedRestSeconds = 90,
            muscleGroupCode = MuscleGroup.FUNCTIONAL.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.FUNC_ATLAS_STONES,
            nameEn = "Atlas Stones",
            gifAsset = "atlas-stones.gif",
            primaryMuscle = "Lưng dưới · chính",
            secondaryMuscles = listOf("Bụng", "Tay trước", "Bắp chân", "Cẳng tay", "Mông", "Đùi sau", "Đùi trước"),
            involvementPercents = emptyList(),
            equipment = "Đá tạ",
            instructions = listOf(
                "Đứng trên đá tạ đặt giữa hai chân, gập hông ôm vòng tay quanh đá, luồn ngón tay xuống dưới đáy.",
                "Kéo đá sát vào thân, đạp gót chân để nhấc đá rời khỏi sàn, khi đá qua gối thì ngồi ra sau đỡ đá lên đùi.",
                "Hạ thấp người, nâng đá lên ngực rồi đứng thẳng dậy, đẩy đá lên cao đặt lên bục.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 5,
            suggestedRepsMin = 1,
            suggestedRepsMax = 1,
            suggestedRestSeconds = 150,
            muscleGroupCode = MuscleGroup.FUNCTIONAL.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.ADVANCED.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.FUNC_YOKE_WALK,
            nameEn = "Yoke Walk",
            gifAsset = "yoke-walk.gif",
            primaryMuscle = "Đùi trước · chính",
            secondaryMuscles = listOf("Bụng", "Bắp chân", "Mông", "Đùi sau", "Lưng dưới"),
            involvementPercents = emptyList(),
            equipment = "Giàn yoke",
            instructions = listOf(
                "Đứng dưới giàn yoke, đặt khung lên sau vai, đầu nhìn thẳng, lưng ưỡn.",
                "Đạp gót chân để nhấc giàn lên khỏi giá đỡ, giữ thăng bằng bằng cách bám hai bên khung.",
                "Bước đi nhanh với bước ngắn, dứt khoát cho tới hết quãng đường quy định.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 4,
            suggestedRepsMin = 1,
            suggestedRepsMax = 1,
            suggestedRestSeconds = 90,
            muscleGroupCode = MuscleGroup.FUNCTIONAL.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.FUNC_FARMERS_WALK,
            nameEn = "Farmer's Walk",
            gifAsset = "farmers-walk.gif",
            primaryMuscle = "Cẳng tay · chính",
            secondaryMuscles = listOf("Bụng", "Mông", "Đùi sau", "Lưng dưới", "Đùi trước"),
            involvementPercents = emptyList(),
            equipment = "Tạ cầm tay nặng",
            instructions = listOf(
                "Đứng giữa hai tạ nặng (tạ đơn, tạ ấm, hoặc thanh cầm chuyên dụng).",
                "Nắm chặt tay cầm, đạp gót chân nhấc tạ lên, giữ lưng thẳng và đầu hướng thẳng.",
                "Bước đi nhanh với bước ngắn, đều nhịp thở, cho tới hết quãng đường quy định.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 4,
            suggestedRepsMin = 1,
            suggestedRepsMax = 1,
            suggestedRestSeconds = 90,
            muscleGroupCode = MuscleGroup.FUNCTIONAL.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.CARDIO_TREADMILL_RUN,
            nameEn = "Running, Treadmill",
            gifAsset = "treadmill-run.gif",
            primaryMuscle = "Đùi trước · chính",
            secondaryMuscles = listOf("Bắp chân", "Mông", "Đùi sau"),
            involvementPercents = emptyList(),
            equipment = "Máy chạy bộ",
            instructions = listOf(
                "Bước lên máy, chọn chế độ chạy phù hợp hoặc chỉnh tốc độ/độ dốc thủ công.",
                "Giữ tư thế thẳng lưng, chạy với sải chân tự nhiên, chỉ bám tay vịn khi cần thiết.",
                "Duy trì tốc độ ổn định trong suốt thời gian tập, giảm tốc độ dần trước khi kết thúc.",
            ),
            suggestedSetsMin = 1,
            suggestedSetsMax = 1,
            suggestedRepsMin = 1,
            suggestedRepsMax = 1,
            suggestedRestSeconds = 30,
            muscleGroupCode = MuscleGroup.CARDIO.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.CARDIO_TREADMILL_WALK,
            nameEn = "Walking, Treadmill",
            gifAsset = "treadmill-walk.gif",
            primaryMuscle = "Đùi trước · chính",
            secondaryMuscles = listOf("Bắp chân", "Mông", "Đùi sau"),
            involvementPercents = emptyList(),
            equipment = "Máy chạy bộ",
            instructions = listOf(
                "Bước lên máy, chọn chế độ đi bộ phù hợp hoặc chỉnh tốc độ/độ dốc thủ công.",
                "Đi với nhịp độ nhanh vừa phải, không đi quá chậm, giữ lưng thẳng.",
                "Duy trì tốc độ ổn định trong suốt thời gian tập, chỉ bám tay vịn khi cần thiết.",
            ),
            suggestedSetsMin = 1,
            suggestedSetsMax = 1,
            suggestedRepsMin = 1,
            suggestedRepsMax = 1,
            suggestedRestSeconds = 30,
            muscleGroupCode = MuscleGroup.CARDIO.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.CARDIO_STATIONARY_BIKE,
            nameEn = "Bicycling, Stationary",
            gifAsset = "stationary-bike.gif",
            primaryMuscle = "Đùi trước · chính",
            secondaryMuscles = listOf("Bắp chân", "Mông", "Đùi sau"),
            involvementPercents = emptyList(),
            equipment = "Xe đạp tập",
            instructions = listOf(
                "Ngồi lên xe, chỉnh yên xe vừa với chiều cao cơ thể.",
                "Chọn chế độ tập hoặc mức kháng lực phù hợp, bắt đầu đạp đều nhịp.",
                "Duy trì tốc độ đạp ổn định trong suốt thời gian tập, tăng dần kháng lực nếu muốn tăng độ khó.",
            ),
            suggestedSetsMin = 1,
            suggestedSetsMax = 1,
            suggestedRepsMin = 1,
            suggestedRepsMax = 1,
            suggestedRestSeconds = 30,
            muscleGroupCode = MuscleGroup.CARDIO.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.CARDIO_ELLIPTICAL,
            nameEn = "Elliptical Trainer",
            gifAsset = "elliptical-trainer.gif",
            primaryMuscle = "Đùi trước · chính",
            secondaryMuscles = listOf("Bắp chân", "Mông", "Đùi sau"),
            involvementPercents = emptyList(),
            equipment = "Máy elliptical",
            instructions = listOf(
                "Bước lên máy, đặt chân vào bàn đạp, chọn chế độ tập phù hợp.",
                "Đẩy tay cầm và đạp chân theo nhịp bầu dục tự nhiên, giữ lưng thẳng.",
                "Duy trì nhịp độ ổn định trong suốt thời gian tập, có thể chỉnh độ dốc để tăng độ khó.",
            ),
            suggestedSetsMin = 1,
            suggestedSetsMax = 1,
            suggestedRepsMin = 1,
            suggestedRepsMax = 1,
            suggestedRestSeconds = 30,
            muscleGroupCode = MuscleGroup.CARDIO.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.CARDIO_ROWING,
            nameEn = "Rowing, Stationary",
            gifAsset = "rowing-stationary.gif",
            primaryMuscle = "Đùi trước · chính",
            secondaryMuscles = listOf("Tay trước", "Bắp chân", "Mông", "Đùi sau", "Lưng giữa"),
            involvementPercents = emptyList(),
            equipment = "Máy chèo thuyền",
            instructions = listOf(
                "Ngồi lên máy, đặt chân vào bàn đạp và cố định dây đai, gập người ra trước nắm tay cầm.",
                "Đẩy chân duỗi thẳng, sau đó kéo tay cầm về phía bụng trên, siết vai ra sau.",
                "Duỗi thẳng tay, gập gối, đưa người về trước để bắt đầu nhịp kéo tiếp theo.",
            ),
            suggestedSetsMin = 1,
            suggestedSetsMax = 1,
            suggestedRepsMin = 1,
            suggestedRepsMax = 1,
            suggestedRestSeconds = 30,
            muscleGroupCode = MuscleGroup.CARDIO.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.CARDIO_ROPE_JUMPING,
            nameEn = "Rope Jumping",
            gifAsset = "rope-jumping.gif",
            primaryMuscle = "Đùi trước · chính",
            secondaryMuscles = listOf("Bắp chân", "Đùi sau"),
            involvementPercents = emptyList(),
            equipment = "Dây nhảy",
            instructions = listOf(
                "Cầm mỗi tay một đầu dây, đặt dây phía sau gót chân.",
                "Vung tay quay dây qua đầu ra phía trước, bật nhảy nhẹ qua dây khi dây chạm đất.",
                "Giữ nhịp quay và nhảy đều đặn, có thể đổi tốc độ để tăng độ khó.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 5,
            suggestedRepsMin = 30,
            suggestedRepsMax = 60,
            suggestedRestSeconds = 45,
            muscleGroupCode = MuscleGroup.CARDIO.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.CARDIO_STAIRMASTER,
            nameEn = "Stairmaster",
            gifAsset = "stairmaster.gif",
            primaryMuscle = "Đùi trước · chính",
            secondaryMuscles = listOf("Bắp chân", "Mông", "Đùi sau"),
            involvementPercents = emptyList(),
            equipment = "Máy leo cầu thang",
            instructions = listOf(
                "Bước lên máy, chọn chế độ tập phù hợp.",
                "Bước chân lên xuống đều nhịp, đạp bàn đạp xuống nhưng không chạm sàn, bám tay vịn nhẹ để giữ thăng bằng.",
                "Duy trì nhịp độ ổn định trong suốt thời gian tập.",
            ),
            suggestedSetsMin = 1,
            suggestedSetsMax = 1,
            suggestedRepsMin = 1,
            suggestedRepsMax = 1,
            suggestedRestSeconds = 30,
            muscleGroupCode = MuscleGroup.CARDIO.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.CARDIO_RECUMBENT_BIKE,
            nameEn = "Recumbent Bike",
            gifAsset = "recumbent-bike.gif",
            primaryMuscle = "Đùi trước · chính",
            secondaryMuscles = listOf("Bắp chân", "Mông", "Đùi sau"),
            involvementPercents = emptyList(),
            equipment = "Xe đạp nằm",
            instructions = listOf(
                "Ngồi vào xe, chỉnh ghế phù hợp với chiều dài chân.",
                "Chọn chế độ tập hoặc mức kháng lực phù hợp, bắt đầu đạp đều nhịp.",
                "Duy trì tốc độ đạp ổn định trong suốt thời gian tập.",
            ),
            suggestedSetsMin = 1,
            suggestedSetsMax = 1,
            suggestedRepsMin = 1,
            suggestedRepsMax = 1,
            suggestedRestSeconds = 30,
            muscleGroupCode = MuscleGroup.CARDIO.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.CARDIO_TRAIL_RUN,
            nameEn = "Trail Running/Walking",
            gifAsset = "trail-running-walking.gif",
            primaryMuscle = "Đùi trước · chính",
            secondaryMuscles = listOf("Bắp chân", "Mông", "Đùi sau"),
            involvementPercents = emptyList(),
            equipment = "Không thiết bị",
            instructions = listOf(
                "Chọn giày phù hợp với địa hình, khởi động kỹ trước khi bắt đầu.",
                "Chạy hoặc đi với nhịp độ phù hợp với độ dốc, bước ngắn và gập gối khi xuống dốc để giảm áp lực.",
                "Duy trì nhịp thở đều, giảm tốc độ nếu địa hình trơn trượt hoặc gồ ghề.",
            ),
            suggestedSetsMin = 1,
            suggestedSetsMax = 1,
            suggestedRepsMin = 1,
            suggestedRepsMax = 1,
            suggestedRestSeconds = 30,
            muscleGroupCode = MuscleGroup.CARDIO.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.CARDIO_PROWLER_SPRINT,
            nameEn = "Prowler Sprint",
            gifAsset = "prowler-sprint.gif",
            primaryMuscle = "Đùi sau · chính",
            secondaryMuscles = listOf("Bắp chân", "Ngực", "Mông", "Đùi trước", "Vai"),
            involvementPercents = emptyList(),
            equipment = "Xe đẩy tạ",
            instructions = listOf(
                "Đặt mức tạ phù hợp lên xe đẩy, chọn tay cầm cao hoặc thấp tùy ý.",
                "Nghiêng người về phía xe, tay duỗi thẳng bám chặt tay cầm.",
                "Đẩy nhanh hết sức với bước chân ngắn, dứt khoát trên quãng đường ngắn.",
            ),
            suggestedSetsMin = 4,
            suggestedSetsMax = 6,
            suggestedRepsMin = 1,
            suggestedRepsMax = 1,
            suggestedRestSeconds = 90,
            muscleGroupCode = MuscleGroup.CARDIO.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.CARDIO_STEP_MILL,
            nameEn = "Step Mill",
            gifAsset = "step-mill.gif",
            primaryMuscle = "Đùi trước · chính",
            secondaryMuscles = listOf("Bắp chân", "Mông", "Đùi sau"),
            involvementPercents = emptyList(),
            equipment = "Máy leo cầu thang",
            instructions = listOf(
                "Bước lên máy, chọn chế độ tập phù hợp, chú ý không vấp khi bậc thang di chuyển.",
                "Leo bậc thang đều nhịp, bám nhẹ tay vịn để giữ thăng bằng.",
                "Duy trì nhịp độ ổn định trong suốt thời gian tập.",
            ),
            suggestedSetsMin = 1,
            suggestedSetsMax = 1,
            suggestedRepsMin = 1,
            suggestedRepsMax = 1,
            suggestedRestSeconds = 30,
            muscleGroupCode = MuscleGroup.CARDIO.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        // Gate 28 — Stretching library expansion, same curation/sourcing as Gate 26. Static holds
        // model sets as "số lần lặp" and reps=1 as "1 lần giữ", same simplification as Gate 26/27's
        // hold-style entries — the schema has no duration field.
        ExerciseEntity(
            nameVi = SeedExerciseNames.STRETCH_HAMSTRING,
            nameEn = "Hamstring Stretch",
            gifAsset = "hamstring-stretch.gif",
            primaryMuscle = "Đùi sau · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = emptyList(),
            equipment = "Dây/khăn hỗ trợ",
            instructions = listOf(
                "Nằm ngửa, nâng một chân thẳng lên tạo góc 90 độ ở hông, chân còn lại duỗi thẳng trên sàn.",
                "Vòng dây hoặc khăn qua lòng bàn chân, kéo nhẹ để tạo lực căng ở đùi sau và bắp chân.",
                "Giữ 10-30 giây, thở đều, sau đó đổi chân.",
            ),
            suggestedSetsMin = 2,
            suggestedSetsMax = 3,
            suggestedRepsMin = 1,
            suggestedRepsMax = 1,
            suggestedRestSeconds = 15,
            muscleGroupCode = MuscleGroup.STRETCHING.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.STRETCH_QUAD,
            nameEn = "Quad Stretch",
            gifAsset = "quad-stretch.gif",
            primaryMuscle = "Đùi trước · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = emptyList(),
            equipment = "Dây/khăn hỗ trợ",
            instructions = listOf(
                "Nằm nghiêng một bên, gập gối chân trên ra sau, vòng dây hoặc khăn qua mu bàn chân.",
                "Kéo nhẹ dây qua vai để tăng độ căng ở đùi trước, giữ hông không bị xoay.",
                "Giữ 10-20 giây, sau đó đổi bên.",
            ),
            suggestedSetsMin = 2,
            suggestedSetsMax = 3,
            suggestedRepsMin = 1,
            suggestedRepsMax = 1,
            suggestedRestSeconds = 15,
            muscleGroupCode = MuscleGroup.STRETCHING.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.STRETCH_CALF_WALL,
            nameEn = "Calf Stretch Hands Against Wall",
            gifAsset = "calf-stretch-wall.gif",
            primaryMuscle = "Bắp chân · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = emptyList(),
            equipment = "Không thiết bị",
            instructions = listOf(
                "Đứng đối diện tường, một chân bước lên trước, chân sau duỗi thẳng.",
                "Nghiêng người về trước, hai tay chống vào tường, giữ gót chân sau chạm sàn.",
                "Giữ 10-20 giây, cảm nhận căng ở bắp chân sau, sau đó đổi bên.",
            ),
            suggestedSetsMin = 2,
            suggestedSetsMax = 3,
            suggestedRepsMin = 1,
            suggestedRepsMax = 1,
            suggestedRestSeconds = 15,
            muscleGroupCode = MuscleGroup.STRETCHING.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.STRETCH_STANDING_LATERAL,
            nameEn = "Standing Lateral Stretch",
            gifAsset = "standing-lateral-stretch.gif",
            primaryMuscle = "Bụng · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = emptyList(),
            equipment = "Không thiết bị",
            instructions = listOf(
                "Đứng hai chân rộng hơn hông, gối hơi chùng, tay phải đặt lên hông phải.",
                "Giơ tay trái thẳng lên cao, nghiêng người sang phải, giữ trọng lượng đều hai chân.",
                "Giữ 10-20 giây, cảm nhận căng dọc thân bên trái, sau đó đổi bên.",
            ),
            suggestedSetsMin = 2,
            suggestedSetsMax = 3,
            suggestedRepsMin = 1,
            suggestedRepsMax = 1,
            suggestedRestSeconds = 15,
            muscleGroupCode = MuscleGroup.STRETCHING.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.STRETCH_CHILDS_POSE,
            nameEn = "Child's Pose",
            gifAsset = "childs-pose.gif",
            primaryMuscle = "Lưng dưới · chính",
            secondaryMuscles = listOf("Mông", "Lưng giữa"),
            involvementPercents = emptyList(),
            equipment = "Không thiết bị",
            instructions = listOf(
                "Quỳ trên sàn, hai tay chống phía trước, từ từ hạ mông ngồi lên gót chân.",
                "Để tay trượt dài trên sàn, gập người ra trước tối đa để giãn toàn bộ cột sống.",
                "Thả lỏng vai, trán chạm sàn, hít thở sâu và giữ tư thế 20-30 giây.",
            ),
            suggestedSetsMin = 2,
            suggestedSetsMax = 2,
            suggestedRepsMin = 1,
            suggestedRepsMax = 1,
            suggestedRestSeconds = 15,
            muscleGroupCode = MuscleGroup.STRETCHING.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.STRETCH_CAT,
            nameEn = "Cat Stretch",
            gifAsset = "cat-stretch.gif",
            primaryMuscle = "Lưng dưới · chính",
            secondaryMuscles = listOf("Lưng giữa", "Cầu vai"),
            involvementPercents = emptyList(),
            equipment = "Không thiết bị",
            instructions = listOf(
                "Quỳ bốn điểm trên sàn (tay và gối), lưng thẳng tự nhiên.",
                "Hóp bụng, cong lưng lên cao, cúi đầu nhìn xuống rốn.",
                "Giữ 15 giây, thở đều, sau đó thả lỏng về vị trí ban đầu.",
            ),
            suggestedSetsMin = 2,
            suggestedSetsMax = 3,
            suggestedRepsMin = 1,
            suggestedRepsMax = 1,
            suggestedRestSeconds = 15,
            muscleGroupCode = MuscleGroup.STRETCHING.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.STRETCH_SHOULDER,
            nameEn = "Shoulder Stretch",
            gifAsset = "shoulder-stretch.gif",
            primaryMuscle = "Vai · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = emptyList(),
            equipment = "Không thiết bị",
            instructions = listOf(
                "Đứng hoặc ngồi thẳng lưng, đưa tay trái ngang qua trước ngực.",
                "Dùng tay phải giữ nhẹ khuỷu tay trái, kéo về phía ngực để tăng độ căng ở vai.",
                "Giữ 10-20 giây, sau đó đổi bên.",
            ),
            suggestedSetsMin = 2,
            suggestedSetsMax = 3,
            suggestedRepsMin = 1,
            suggestedRepsMax = 1,
            suggestedRestSeconds = 15,
            muscleGroupCode = MuscleGroup.STRETCHING.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.STRETCH_TRICEPS,
            nameEn = "Triceps Stretch",
            gifAsset = "triceps-stretch.gif",
            primaryMuscle = "Tay sau · chính",
            secondaryMuscles = listOf("Xô"),
            involvementPercents = emptyList(),
            equipment = "Không thiết bị",
            instructions = listOf(
                "Đứng hoặc ngồi thẳng lưng, đưa một tay ra sau đầu, khuỷu tay hướng lên trần.",
                "Dùng tay còn lại giữ nhẹ khuỷu tay, kéo về phía sau đầu để tăng độ căng ở tay sau.",
                "Giữ 10-20 giây, sau đó đổi bên.",
            ),
            suggestedSetsMin = 2,
            suggestedSetsMax = 3,
            suggestedRepsMin = 1,
            suggestedRepsMax = 1,
            suggestedRestSeconds = 15,
            muscleGroupCode = MuscleGroup.STRETCHING.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.STRETCH_CHEST_FRONT_SHOULDER,
            nameEn = "Chest And Front Of Shoulder Stretch",
            gifAsset = "chest-front-shoulder-stretch.gif",
            primaryMuscle = "Ngực · chính",
            secondaryMuscles = listOf("Vai"),
            involvementPercents = emptyList(),
            equipment = "Gậy hoặc khăn dài",
            instructions = listOf(
                "Đứng thẳng, hai tay cầm một cây gậy hoặc khăn dài, rộng hơn vai, lòng bàn tay úp xuống.",
                "Từ từ nâng gậy lên cao rồi đưa ra sau đầu, giữ tay thẳng hết mức có thể.",
                "Giữ 15-20 giây ở vị trí căng nhất, thở đều, sau đó đưa gậy trở về phía trước.",
            ),
            suggestedSetsMin = 2,
            suggestedSetsMax = 3,
            suggestedRepsMin = 1,
            suggestedRepsMax = 1,
            suggestedRestSeconds = 15,
            muscleGroupCode = MuscleGroup.STRETCHING.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.STRETCH_GROIN_BACK,
            nameEn = "Groin and Back Stretch",
            gifAsset = "groin-back-stretch.gif",
            primaryMuscle = "Háng · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = emptyList(),
            equipment = "Không thiết bị",
            instructions = listOf(
                "Ngồi trên sàn, gập gối, hai bàn chân chạm nhau.",
                "Đan tay sau đầu, cúi gập người xuống đưa khuỷu tay chạm vào đùi trong.",
                "Trở về vị trí ngồi thẳng, lưng thẳng, đầu hướng lên, lặp lại đủ số lần.",
            ),
            suggestedSetsMin = 2,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 20,
            suggestedRestSeconds = 30,
            muscleGroupCode = MuscleGroup.STRETCHING.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.STRETCH_WORLDS_GREATEST,
            nameEn = "World's Greatest Stretch",
            gifAsset = "worlds-greatest-stretch.gif",
            primaryMuscle = "Đùi sau · chính",
            secondaryMuscles = listOf("Bắp chân", "Mông", "Đùi trước"),
            involvementPercents = emptyList(),
            equipment = "Không thiết bị",
            instructions = listOf(
                "Bước một chân lên trước thành tư thế lunge sâu, chân sau duỗi thẳng trên mũi chân, giữ 10-20 giây.",
                "Đặt tay cùng bên chân trước xuống sàn cạnh gót chân, tay còn lại chống sàn hỗ trợ thăng bằng.",
                "Đặt hai tay hai bên chân trước, nhấc mũi chân trước lên và duỗi thẳng gối để tăng căng đùi sau, giữ 10-20 giây rồi đổi bên.",
            ),
            suggestedSetsMin = 2,
            suggestedSetsMax = 2,
            suggestedRepsMin = 1,
            suggestedRepsMax = 1,
            suggestedRestSeconds = 15,
            muscleGroupCode = MuscleGroup.STRETCHING.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.STRETCH_UPPER_BACK,
            nameEn = "Upper Back Stretch",
            gifAsset = "upper-back-stretch.gif",
            primaryMuscle = "Lưng giữa · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = emptyList(),
            equipment = "Không thiết bị",
            instructions = listOf(
                "Đứng hoặc ngồi thẳng lưng, đan các ngón tay vào nhau, ngón cái hướng xuống.",
                "Đưa hai tay ra phía trước, tròn vai và đẩy hai bả vai ra xa nhau.",
                "Giữ 10-20 giây, cảm nhận căng ở lưng trên, thở đều.",
            ),
            suggestedSetsMin = 2,
            suggestedSetsMax = 3,
            suggestedRepsMin = 1,
            suggestedRepsMax = 1,
            suggestedRestSeconds = 15,
            muscleGroupCode = MuscleGroup.STRETCHING.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.STRETCH_SEATED_CALF,
            nameEn = "Seated Calf Stretch",
            gifAsset = "seated-calf-stretch.gif",
            primaryMuscle = "Bắp chân · chính",
            secondaryMuscles = listOf("Đùi sau", "Lưng dưới"),
            involvementPercents = emptyList(),
            equipment = "Dây/khăn hỗ trợ",
            instructions = listOf(
                "Ngồi thẳng lưng trên thảm tập, gập một gối, bàn chân đặt trên sàn để giữ thăng bằng.",
                "Duỗi thẳng chân còn lại, gập bàn chân về phía cẳng chân.",
                "Dùng dây hoặc khăn vòng qua mũi chân, kéo nhẹ về phía người, giữ 10-20 giây rồi đổi bên.",
            ),
            suggestedSetsMin = 2,
            suggestedSetsMax = 3,
            suggestedRepsMin = 1,
            suggestedRepsMax = 1,
            suggestedRestSeconds = 15,
            muscleGroupCode = MuscleGroup.STRETCHING.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        // Gate 29 — Biceps + Triceps library expansion, same curation/sourcing as Gate 26.
        ExerciseEntity(
            nameVi = SeedExerciseNames.BICEPS_DUMBBELL_CURL,
            nameEn = "Dumbbell Bicep Curl",
            gifAsset = "dumbbell-bicep-curl.gif",
            primaryMuscle = "Tay trước · chính",
            secondaryMuscles = listOf("Cẳng tay"),
            involvementPercents = listOf(80, 20),
            equipment = "Tạ đơn",
            instructions = listOf(
                "Đứng thẳng, hai tay cầm tạ đơn dọc thân, khuỷu tay sát người, lòng bàn tay hướng ra trước.",
                "Cuốn tạ lên vai bằng lực tay trước, giữ khuỷu tay cố định, thở ra khi cuốn, giữ 1 giây ở đỉnh.",
                "Hạ tạ xuống có kiểm soát về vị trí ban đầu, hít vào khi hạ.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.BICEPS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.BICEPS_HAMMER_CURL,
            nameEn = "Hammer Curls",
            gifAsset = "hammer-curls.gif",
            primaryMuscle = "Tay trước · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Tạ đơn",
            instructions = listOf(
                "Đứng thẳng, hai tay cầm tạ đơn dọc thân, lòng bàn tay hướng vào người (grip trung tính).",
                "Giữ khuỷu tay cố định, cuốn tạ lên vai, thở ra khi cuốn, giữ 1 giây ở đỉnh.",
                "Hạ tạ xuống có kiểm soát về vị trí ban đầu.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.BICEPS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.BICEPS_CONCENTRATION_CURL,
            nameEn = "Concentration Curls",
            gifAsset = "concentration-curls.gif",
            primaryMuscle = "Tay trước · chính",
            secondaryMuscles = listOf("Cẳng tay"),
            involvementPercents = listOf(80, 20),
            equipment = "Tạ đơn + ghế",
            instructions = listOf(
                "Ngồi trên ghế, chân mở rộng, tựa khuỷu tay vào mặt trong đùi cùng bên, cầm tạ đơn thả lỏng.",
                "Cuốn tạ lên vai bằng lực tay trước, giữ khuỷu tay tì chặt vào đùi, thở ra khi cuốn.",
                "Hạ tạ xuống có kiểm soát, hoàn thành đủ số lần rồi đổi tay.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.BICEPS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.BICEPS_INCLINE_DUMBBELL_CURL,
            nameEn = "Incline Dumbbell Curl",
            gifAsset = "incline-dumbbell-curl.gif",
            primaryMuscle = "Tay trước · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Tạ đơn + ghế nghiêng",
            instructions = listOf(
                "Ngồi tựa lưng vào ghế nghiêng, hai tay cầm tạ đơn thả thẳng xuống, lòng bàn tay hướng ra trước.",
                "Giữ bắp tay trên cố định, cuốn tạ lên vai, thở ra khi cuốn, giữ 1 giây ở đỉnh.",
                "Hạ tạ xuống có kiểm soát về vị trí ban đầu.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.BICEPS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.BICEPS_PREACHER_CURL,
            nameEn = "Preacher Curl",
            gifAsset = "preacher-curl.gif",
            primaryMuscle = "Tay trước · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Ghế Scott + thanh EZ",
            instructions = listOf(
                "Ngồi vào ghế Scott, tựa bắp tay trên và ngực vào đệm, cầm thanh EZ ngang vai.",
                "Hạ thanh xuống từ từ tới khi tay duỗi gần thẳng, hít vào khi hạ.",
                "Cuốn thanh lên vai bằng lực tay trước, thở ra khi cuốn, siết chặt và giữ 1 giây ở đỉnh.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.BICEPS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.BICEPS_EZ_BAR_CURL,
            nameEn = "EZ-Bar Curl",
            gifAsset = "ez-bar-curl.gif",
            primaryMuscle = "Tay trước · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Thanh EZ",
            instructions = listOf(
                "Đứng thẳng, hai tay cầm thanh EZ ở vị trí tay cầm ngoài, khuỷu tay sát người.",
                "Cuốn thanh lên vai bằng lực tay trước, giữ bắp tay trên cố định, thở ra khi cuốn.",
                "Hạ thanh xuống có kiểm soát về vị trí ban đầu, hít vào khi hạ.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.BICEPS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.BICEPS_CABLE_HAMMER_CURL,
            nameEn = "Cable Hammer Curls - Rope Attachment",
            gifAsset = "cable-hammer-curls.gif",
            primaryMuscle = "Tay trước · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Máy cáp + dây thừng",
            instructions = listOf(
                "Gắn dây thừng vào ròng rọc thấp, đứng cách máy khoảng 30cm, nắm dây với lòng bàn tay hướng vào nhau.",
                "Giữ khuỷu tay sát người và cố định, cuốn dây lên tới khi tay trước chạm cẳng tay, thở ra khi cuốn.",
                "Giữ 1 giây ở đỉnh, sau đó hạ dây xuống có kiểm soát về vị trí ban đầu.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.BICEPS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.BICEPS_STANDING_CABLE_CURL,
            nameEn = "Standing Biceps Cable Curl",
            gifAsset = "standing-biceps-cable-curl.gif",
            primaryMuscle = "Tay trước · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Máy cáp",
            instructions = listOf(
                "Đứng thẳng, cầm thanh cáp nối với ròng rọc thấp, rộng bằng vai, lòng bàn tay ngửa lên.",
                "Giữ bắp tay trên cố định, cuốn thanh lên vai, thở ra khi cuốn, giữ 1 giây ở đỉnh.",
                "Hạ thanh xuống có kiểm soát về vị trí ban đầu.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.BICEPS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.BICEPS_MACHINE_CURL,
            nameEn = "Machine Bicep Curl",
            gifAsset = "machine-bicep-curl.gif",
            primaryMuscle = "Tay trước · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Máy tập",
            instructions = listOf(
                "Chỉnh ghế phù hợp, tựa bắp tay trên vào đệm, nắm chặt tay cầm.",
                "Gập khuỷu tay để kéo cẳng tay về phía bắp tay trên, thở ra khi cuốn.",
                "Giữ 1 giây ở đỉnh, sau đó thả về có kiểm soát, không để tạ chạm hẳn điểm dừng giữa các lần.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.BICEPS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.BICEPS_ZOTTMAN_CURL,
            nameEn = "Zottman Curl",
            gifAsset = "zottman-curl.gif",
            primaryMuscle = "Tay trước · chính",
            secondaryMuscles = listOf("Cẳng tay"),
            involvementPercents = listOf(80, 20),
            equipment = "Tạ đơn",
            instructions = listOf(
                "Đứng thẳng, hai tay cầm tạ đơn dọc thân, lòng bàn tay hướng vào nhau.",
                "Cuốn tạ lên vai với lòng bàn tay ngửa dần lên, tới đỉnh thì xoay cổ tay úp xuống.",
                "Hạ tạ xuống chậm với lòng bàn tay úp, gần cuối thì xoay lại về vị trí ban đầu.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 8,
            suggestedRepsMax = 10,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.BICEPS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.BICEPS_CLOSE_GRIP_EZ_CURL,
            nameEn = "Close-Grip EZ Bar Curl",
            gifAsset = "close-grip-ez-bar-curl.gif",
            primaryMuscle = "Tay trước · chính",
            secondaryMuscles = listOf("Cẳng tay"),
            involvementPercents = listOf(80, 20),
            equipment = "Thanh EZ",
            instructions = listOf(
                "Đứng thẳng, hai tay cầm thanh EZ ở vị trí tay cầm trong hẹp, khuỷu tay sát người.",
                "Cuốn thanh lên vai bằng lực tay trước, thở ra khi cuốn, giữ 1 giây ở đỉnh.",
                "Hạ thanh xuống có kiểm soát về vị trí ban đầu, hít vào khi hạ.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.BICEPS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.BICEPS_REVERSE_BARBELL_CURL,
            nameEn = "Reverse Barbell Curl",
            gifAsset = "reverse-barbell-curl.gif",
            primaryMuscle = "Tay trước · chính",
            secondaryMuscles = listOf("Cẳng tay"),
            involvementPercents = listOf(80, 20),
            equipment = "Tạ đòn",
            instructions = listOf(
                "Đứng thẳng, hai tay cầm tạ đòn rộng bằng vai, lòng bàn tay úp xuống, khuỷu tay sát người.",
                "Cuốn tạ lên vai bằng lực tay trước, thở ra khi cuốn, giữ 1 giây ở đỉnh.",
                "Hạ tạ xuống có kiểm soát về vị trí ban đầu, hít vào khi hạ.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.BICEPS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.TRICEPS_ROPE_PUSHDOWN,
            nameEn = "Triceps Pushdown - Rope Attachment",
            gifAsset = "triceps-rope-pushdown.gif",
            primaryMuscle = "Tay sau · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Máy cáp + dây thừng",
            instructions = listOf(
                "Gắn dây thừng vào ròng rọc cao, đứng thẳng người hơi ngả nhẹ về trước, giữ bắp tay trên sát người.",
                "Đẩy dây xuống bằng lực tay sau tới khi tay duỗi thẳng, thở ra khi đẩy, giữ bắp tay trên cố định.",
                "Giữ 1 giây ở đáy, sau đó đưa dây lên có kiểm soát về vị trí ban đầu.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 15,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.TRICEPS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.TRICEPS_CLOSE_GRIP_BENCH_PRESS,
            nameEn = "Close-Grip Barbell Bench Press",
            gifAsset = "close-grip-barbell-bench-press.gif",
            primaryMuscle = "Tay sau · chính",
            secondaryMuscles = listOf("Ngực", "Vai"),
            involvementPercents = listOf(55, 23, 22),
            equipment = "Tạ đòn + ghế",
            instructions = listOf(
                "Nằm trên ghế, nắm đòn tạ rộng bằng vai, nâng đòn khỏi giá, tay duỗi thẳng phía trên ngực.",
                "Hạ đòn xuống chạm giữa ngực, giữ khuỷu tay sát người suốt chuyển động, hít vào khi hạ.",
                "Đẩy đòn lên bằng lực tay sau về vị trí ban đầu, thở ra khi đẩy, khóa tay ở đỉnh.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 4,
            suggestedRepsMin = 8,
            suggestedRepsMax = 10,
            suggestedRestSeconds = 90,
            muscleGroupCode = MuscleGroup.TRICEPS.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.TRICEPS_SKULLCRUSHER,
            nameEn = "EZ-Bar Skullcrusher",
            gifAsset = "ez-bar-skullcrusher.gif",
            primaryMuscle = "Tay sau · chính",
            secondaryMuscles = listOf("Cẳng tay"),
            involvementPercents = listOf(80, 20),
            equipment = "Thanh EZ + ghế",
            instructions = listOf(
                "Nằm trên ghế, nắm thanh EZ tay hẹp, đưa tay thẳng vuông góc sàn phía trên trán.",
                "Giữ bắp tay trên cố định, hạ thanh xuống gần trán bằng cách gập khuỷu tay, hít vào khi hạ.",
                "Duỗi thẳng khuỷu tay đưa thanh về vị trí ban đầu, thở ra khi đẩy.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.TRICEPS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.TRICEPS_OVERHEAD_ROPE_EXTENSION,
            nameEn = "Triceps Overhead Extension with Rope",
            gifAsset = "triceps-overhead-rope-extension.gif",
            primaryMuscle = "Tay sau · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Máy cáp + dây thừng",
            instructions = listOf(
                "Gắn dây thừng vào ròng rọc thấp, quay lưng vào máy, đưa hai tay cầm dây ra sau đầu, khuỷu tay hướng lên.",
                "Giữ bắp tay trên cố định, duỗi thẳng khuỷu tay đưa tay lên cao, thở ra khi đẩy.",
                "Siết chặt tay sau ở đỉnh, sau đó hạ tạ xuống có kiểm soát về vị trí ban đầu.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.TRICEPS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.TRICEPS_BENCH_DIPS,
            nameEn = "Bench Dips",
            gifAsset = "bench-dips.gif",
            primaryMuscle = "Tay sau · chính",
            secondaryMuscles = listOf("Ngực", "Vai"),
            involvementPercents = listOf(55, 23, 22),
            equipment = "Ghế",
            instructions = listOf(
                "Ngồi trên mép ghế, hai tay chống xuống mép ghế rộng bằng vai, chân duỗi thẳng ra trước.",
                "Hạ người xuống bằng cách gập khuỷu tay tới khi cánh tay và cẳng tay tạo góc gần 90 độ, hít vào khi hạ.",
                "Đẩy người lên về vị trí ban đầu bằng lực tay sau, thở ra khi đẩy.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 15,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.TRICEPS.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.TRICEPS_DIPS,
            nameEn = "Dips - Triceps Version",
            gifAsset = "dips-triceps-version.gif",
            primaryMuscle = "Tay sau · chính",
            secondaryMuscles = listOf("Ngực", "Vai"),
            involvementPercents = listOf(55, 23, 22),
            equipment = "Xà kép",
            instructions = listOf(
                "Chống thẳng người trên xà kép, tay gần khóa thẳng, thân trên giữ thẳng đứng.",
                "Hạ người xuống từ từ, khuỷu tay sát người, tới khi tạo góc 90 độ, hít vào khi hạ.",
                "Đẩy người lên về vị trí ban đầu bằng lực tay sau, thở ra khi đẩy.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 8,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 90,
            muscleGroupCode = MuscleGroup.TRICEPS.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.TRICEPS_STANDING_DUMBBELL_EXTENSION,
            nameEn = "Standing Dumbbell Triceps Extension",
            gifAsset = "standing-dumbbell-triceps-extension.gif",
            primaryMuscle = "Tay sau · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Tạ đơn",
            instructions = listOf(
                "Đứng thẳng, hai tay nâng một tạ đơn qua đầu, tay duỗi thẳng, lòng bàn tay hướng lên.",
                "Giữ khuỷu tay sát đầu, hạ tạ xuống sau gáy bằng cách gập khuỷu tay, hít vào khi hạ.",
                "Duỗi thẳng khuỷu tay nâng tạ về vị trí ban đầu, thở ra khi đẩy.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.TRICEPS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.TRICEPS_DUMBBELL_KICKBACK,
            nameEn = "Tricep Dumbbell Kickback",
            gifAsset = "tricep-dumbbell-kickback.gif",
            primaryMuscle = "Tay sau · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Tạ đơn",
            instructions = listOf(
                "Gập người về trước, lưng thẳng, hai tay cầm tạ đơn, bắp tay trên song song sàn, khuỷu tay gập 90 độ.",
                "Giữ bắp tay trên cố định, duỗi thẳng khuỷu tay đưa tạ ra sau, thở ra khi đẩy.",
                "Giữ 1 giây ở đỉnh, sau đó hạ tạ xuống có kiểm soát về vị trí ban đầu.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 15,
            suggestedRestSeconds = 45,
            muscleGroupCode = MuscleGroup.TRICEPS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.TRICEPS_LYING_DUMBBELL_EXTENSION,
            nameEn = "Lying Dumbbell Tricep Extension",
            gifAsset = "lying-dumbbell-tricep-extension.gif",
            primaryMuscle = "Tay sau · chính",
            secondaryMuscles = listOf("Ngực", "Vai"),
            involvementPercents = listOf(80, 10, 10),
            equipment = "Tạ đơn + ghế",
            instructions = listOf(
                "Nằm trên ghế, hai tay cầm tạ đơn duỗi thẳng vuông góc sàn phía trên ngực.",
                "Giữ bắp tay trên cố định, hạ tạ xuống gần hai bên tai bằng cách gập khuỷu tay, hít vào khi hạ.",
                "Duỗi thẳng khuỷu tay nâng tạ về vị trí ban đầu, thở ra khi đẩy.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.TRICEPS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.TRICEPS_CLOSE_GRIP_DUMBBELL_PRESS,
            nameEn = "Close-Grip Dumbbell Press",
            gifAsset = "close-grip-dumbbell-press.gif",
            primaryMuscle = "Tay sau · chính",
            secondaryMuscles = listOf("Ngực", "Vai"),
            involvementPercents = listOf(55, 23, 22),
            equipment = "Tạ đơn + ghế",
            instructions = listOf(
                "Nằm trên ghế, hai tay ép sát cầm chung một tạ đơn dựng đứng phía trên ngực, tay duỗi thẳng.",
                "Hạ tạ xuống chạm ngực, giữ hai tay ép sát nhau suốt chuyển động, hít vào khi hạ.",
                "Đẩy tạ lên về vị trí ban đầu bằng lực tay sau, thở ra khi đẩy.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.TRICEPS.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.TRICEPS_MACHINE_EXTENSION,
            nameEn = "Machine Triceps Extension",
            gifAsset = "machine-triceps-extension.gif",
            primaryMuscle = "Tay sau · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Máy tập",
            instructions = listOf(
                "Chỉnh ghế phù hợp, tựa bắp tay trên vào đệm, nắm chặt tay cầm.",
                "Duỗi thẳng khuỷu tay đẩy cẳng tay ra xa bắp tay trên, thở ra khi đẩy.",
                "Giữ 1 giây ở đỉnh, sau đó thả về có kiểm soát, không để tạ chạm hẳn điểm dừng giữa các lần.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.TRICEPS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.TRICEPS_DIP_MACHINE,
            nameEn = "Dip Machine",
            gifAsset = "dip-machine.gif",
            primaryMuscle = "Tay sau · chính",
            secondaryMuscles = listOf("Ngực", "Vai"),
            involvementPercents = listOf(55, 23, 22),
            equipment = "Máy tập",
            instructions = listOf(
                "Ngồi vào máy, chọn mức tạ, nắm chặt tay cầm, khuỷu tay ép sát người tạo góc 90 độ.",
                "Siết chặt tay sau, đẩy tay xuống dưới cho tới gần thẳng, thở ra khi đẩy.",
                "Đưa tay trở lại vị trí ban đầu có kiểm soát, hít vào khi thả.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 15,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.TRICEPS.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        // Gate 30 — Deltoids library expansion, same curation/sourcing as Gate 26.
        ExerciseEntity(
            nameVi = SeedExerciseNames.DELT_BARBELL_SHOULDER_PRESS,
            nameEn = "Barbell Shoulder Press",
            gifAsset = "barbell-shoulder-press.gif",
            primaryMuscle = "Vai · chính",
            secondaryMuscles = listOf("Ngực", "Tay sau"),
            // Hand-authored (Gate 44 review follow-up): an overhead press is deltoid-dominant;
            // triceps contribute meaningfully through lockout, upper chest assists only modestly
            // in the initial drive.
            involvementPercents = listOf(55, 15, 30),
            equipment = "Tạ đòn",
            instructions = listOf(
                "Ngồi trên ghế có tựa lưng, nắm tạ đòn rộng hơn vai, lòng bàn tay hướng ra trước.",
                "Nâng tạ lên trên đầu, khóa thẳng tay, giữ ở vị trí ngang vai và hơi phía trước đầu.",
                "Hạ tạ xuống ngang vai có kiểm soát, hít vào khi hạ, sau đó đẩy lên lại, thở ra khi đẩy.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 4,
            suggestedRepsMin = 8,
            suggestedRepsMax = 10,
            suggestedRestSeconds = 90,
            muscleGroupCode = MuscleGroup.DELTOIDS.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.DELT_STANDING_MILITARY_PRESS,
            nameEn = "Standing Military Press",
            gifAsset = "standing-military-press.gif",
            primaryMuscle = "Vai · chính",
            secondaryMuscles = listOf("Tay sau"),
            involvementPercents = listOf(65, 35),
            equipment = "Tạ đòn",
            instructions = listOf(
                "Đứng thẳng, nắm tạ đòn rộng hơn vai, đặt tạ ngang xương đòn, chân rộng bằng vai.",
                "Đẩy tạ lên trên đầu, khóa thẳng tay, giữ ở vị trí ngang vai và hơi phía trước đầu.",
                "Hạ tạ xuống xương đòn có kiểm soát, hít vào khi hạ, thở ra khi đẩy lên.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 4,
            suggestedRepsMin = 8,
            suggestedRepsMax = 10,
            suggestedRestSeconds = 90,
            muscleGroupCode = MuscleGroup.DELTOIDS.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.DELT_ARNOLD_PRESS,
            nameEn = "Arnold Dumbbell Press",
            gifAsset = "arnold-dumbbell-press.gif",
            primaryMuscle = "Vai · chính",
            secondaryMuscles = listOf("Tay sau"),
            involvementPercents = listOf(65, 35),
            equipment = "Tạ đơn + ghế",
            instructions = listOf(
                "Ngồi tựa lưng, hai tay cầm tạ đơn ngang ngực trên, lòng bàn tay hướng vào người, khuỷu tay gập.",
                "Đẩy tạ lên trong khi xoay cổ tay để lòng bàn tay hướng ra trước, duỗi thẳng tay trên đầu.",
                "Hạ tạ xuống có kiểm soát, xoay cổ tay ngược lại về vị trí ban đầu.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 8,
            suggestedRepsMax = 10,
            suggestedRestSeconds = 90,
            muscleGroupCode = MuscleGroup.DELTOIDS.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.DELT_SEATED_MILITARY_PRESS,
            nameEn = "Seated Barbell Military Press",
            gifAsset = "seated-barbell-military-press.gif",
            primaryMuscle = "Vai · chính",
            secondaryMuscles = listOf("Tay sau"),
            involvementPercents = listOf(65, 35),
            equipment = "Tạ đòn + ghế",
            // R2 fix: a FRONT press on a bench without back support (strict, the trunk holds the
            // posture), which tells it apart from DELT_BARBELL_SHOULDER_PRESS (backrest). It used to
            // be a behind-the-neck press; behind-the-neck loading is deliberately not in the library.
            instructions = listOf(
                "Ngồi thẳng trên ghế phẳng không tựa lưng, nắm tạ đòn rộng hơn vai một chút, đòn đặt ngang xương đòn trước mặt.",
                "Siết bụng, giữ thân trên thẳng đứng, đẩy tạ thẳng lên trên đầu tới khi khóa thẳng tay.",
                "Hạ tạ về trước mặt ngang xương đòn có kiểm soát, không hạ ra sau gáy.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 8,
            suggestedRepsMax = 10,
            suggestedRestSeconds = 90,
            muscleGroupCode = MuscleGroup.DELTOIDS.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.DELT_FRONT_DUMBBELL_RAISE,
            nameEn = "Front Dumbbell Raise",
            gifAsset = "front-dumbbell-raise.gif",
            primaryMuscle = "Vai · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Tạ đơn",
            instructions = listOf(
                "Đứng thẳng, hai tay cầm tạ đơn trước đùi, lòng bàn tay hướng vào đùi.",
                "Nâng một tay lên phía trước tới ngang vai, khuỷu tay hơi gập, lòng bàn tay hướng xuống, thở ra khi nâng.",
                "Hạ tay xuống có kiểm soát trong khi nâng tay còn lại, luân phiên hai bên.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.DELTOIDS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.DELT_REVERSE_FLYES,
            nameEn = "Reverse Flyes",
            gifAsset = "reverse-flyes.gif",
            primaryMuscle = "Vai · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Tạ đơn + ghế nghiêng",
            instructions = listOf(
                "Nằm sấp trên ghế nghiêng, ngực tựa vào đệm, hai tay cầm tạ đơn duỗi thẳng xuống dưới.",
                "Giữ khuỷu tay hơi gập, mở hai tay ra hai bên theo đường vòng cung tới khi song song sàn, siết bả vai.",
                "Hạ tạ xuống có kiểm soát về vị trí ban đầu.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 12,
            suggestedRepsMax = 15,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.DELTOIDS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.DELT_CABLE_REAR_FLY,
            nameEn = "Cable Rear Delt Fly",
            gifAsset = "cable-rear-delt-fly.gif",
            primaryMuscle = "Vai · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Máy cáp",
            instructions = listOf(
                "Chỉnh ròng rọc ngang đầu, bắt chéo tay nắm dây cáp đối diện (tay phải nắm dây trái, tay trái nắm dây phải).",
                "Kéo hai tay ra sau và sang ngang, giữ tay thẳng, siết bả vai lại với nhau.",
                "Giữ 1 giây ở cuối chuyển động, sau đó đưa tay về vị trí ban đầu có kiểm soát.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 12,
            suggestedRepsMax = 15,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.DELTOIDS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.DELT_FACE_PULL,
            nameEn = "Face Pull",
            gifAsset = "face-pull.gif",
            primaryMuscle = "Vai · chính",
            secondaryMuscles = listOf("Lưng giữa"),
            involvementPercents = listOf(65, 35),
            equipment = "Máy cáp + dây thừng",
            instructions = listOf(
                "Đứng đối diện ròng rọc cao gắn dây thừng, nắm hai đầu dây, tay duỗi thẳng phía trước.",
                "Kéo dây về phía mặt, tách hai tay ra khi kéo, giữ bắp tay trên song song sàn, thở ra khi kéo.",
                "Giữ 1 giây, sau đó đưa dây về vị trí ban đầu có kiểm soát.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 12,
            suggestedRepsMax = 15,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.DELTOIDS.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.DELT_UPRIGHT_ROW,
            nameEn = "Upright Barbell Row",
            gifAsset = "upright-barbell-row.gif",
            primaryMuscle = "Vai · chính",
            secondaryMuscles = listOf("Cầu vai"),
            involvementPercents = listOf(65, 35),
            equipment = "Tạ đòn",
            instructions = listOf(
                "Đứng thẳng, nắm tạ đòn hẹp hơn vai một chút, tạ tựa trước đùi, tay duỗi thẳng.",
                "Kéo tạ lên dọc thân bằng lực vai, khuỷu tay hướng lên và ra ngoài, kéo tới gần cằm, thở ra khi kéo.",
                "Hạ tạ xuống có kiểm soát về vị trí ban đầu, hít vào khi hạ.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.DELTOIDS.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.DELT_CABLE_SHOULDER_PRESS,
            nameEn = "Cable Shoulder Press",
            gifAsset = "cable-shoulder-press.gif",
            primaryMuscle = "Vai · chính",
            secondaryMuscles = listOf("Tay sau"),
            involvementPercents = listOf(65, 35),
            equipment = "Máy cáp",
            instructions = listOf(
                "Đứng giữa hai cột cáp thấp, nắm tay cầm ngang vai, lòng bàn tay hướng ra trước.",
                "Giữ đầu và ngực thẳng, đẩy tay cầm lên thẳng qua đầu, thở ra khi đẩy.",
                "Hạ tay cầm xuống có kiểm soát về vị trí ban đầu, hít vào khi hạ.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.DELTOIDS.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.DELT_FRONT_CABLE_RAISE,
            nameEn = "Front Cable Raise",
            gifAsset = "front-cable-raise.gif",
            primaryMuscle = "Vai · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Máy cáp",
            instructions = listOf(
                "Đứng quay lưng vào máy cáp thấp, nắm tay cầm một tay trước đùi, lòng bàn tay hướng vào đùi.",
                "Nâng tay lên phía trước tới ngang vai, khuỷu tay hơi gập, thở ra khi nâng.",
                "Hạ tay xuống có kiểm soát, hoàn thành đủ số lần rồi đổi tay.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.DELTOIDS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.DELT_SEATED_LATERAL_RAISE,
            nameEn = "Seated Side Lateral Raise",
            gifAsset = "seated-side-lateral-raise.gif",
            primaryMuscle = "Vai · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Tạ đơn + ghế",
            instructions = listOf(
                "Ngồi trên ghế, hai tay cầm tạ đơn thả thẳng hai bên, lòng bàn tay hướng vào người.",
                "Nâng tạ sang ngang tới ngang vai, khuỷu tay hơi gập, thở ra khi nâng, giữ 1 giây ở đỉnh.",
                "Hạ tạ xuống có kiểm soát về vị trí ban đầu, hít vào khi hạ.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 12,
            suggestedRepsMax = 15,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.DELTOIDS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        // Source dataset had no instructions text for this entry (empty array) — written from
        // standard technique knowledge rather than translated, same as Gate 28's two thin-source
        // stretches.
        ExerciseEntity(
            nameVi = SeedExerciseNames.DELT_PUSH_PRESS,
            nameEn = "Push Press",
            gifAsset = "push-press.gif",
            primaryMuscle = "Vai · chính",
            secondaryMuscles = listOf("Đùi trước", "Tay sau"),
            involvementPercents = listOf(55, 23, 22),
            equipment = "Tạ đòn",
            instructions = listOf(
                "Đứng thẳng, đặt tạ đòn ngang vai trước, chân rộng bằng vai, khuỷu tay hướng ra trước.",
                "Hơi chùng gối rồi bật mạnh chân để tạo lực đà, đồng thời đẩy tạ thẳng lên qua đầu.",
                "Khóa thẳng tay ở đỉnh, sau đó hạ tạ xuống có kiểm soát về vị trí ngang vai.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 5,
            suggestedRepsMax = 6,
            suggestedRestSeconds = 120,
            muscleGroupCode = MuscleGroup.DELTOIDS.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.ADVANCED.name,
        ),
        // Gate 31 — Abs library expansion, same curation/sourcing as Gate 26.
        ExerciseEntity(
            nameVi = SeedExerciseNames.ABS_SITUP,
            nameEn = "Sit-Up",
            gifAsset = "situp.gif",
            primaryMuscle = "Bụng · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Không thiết bị",
            instructions = listOf(
                "Nằm ngửa, gối gập, cố định bàn chân dưới vật nặng hoặc nhờ người giữ, hai tay đặt nhẹ hai bên đầu, không đan tay kéo cổ.",
                "Nâng thân trên lên tạo hình chữ V với đùi, thở ra khi nâng, giữ 1 giây ở đỉnh.",
                "Hạ thân trên xuống có kiểm soát về vị trí ban đầu, hít vào khi hạ.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 15,
            suggestedRepsMax = 20,
            suggestedRestSeconds = 45,
            muscleGroupCode = MuscleGroup.ABS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.ABS_REVERSE_CRUNCH,
            nameEn = "Reverse Crunch",
            gifAsset = "reverse-crunch.gif",
            primaryMuscle = "Bụng · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Không thiết bị",
            instructions = listOf(
                "Nằm ngửa, hai tay xuôi hai bên lòng bàn tay úp sàn, nâng chân lên vuông góc sàn, đùi thẳng đứng.",
                "Cuộn xương chậu lên, kéo gối về ngực, nâng hông khỏi sàn, thở ra khi cuộn.",
                "Hạ hông và chân về vị trí ban đầu có kiểm soát, hít vào khi hạ.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 15,
            suggestedRepsMax = 20,
            suggestedRestSeconds = 45,
            muscleGroupCode = MuscleGroup.ABS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.ABS_CABLE_CRUNCH,
            nameEn = "Cable Crunch",
            gifAsset = "cable-crunch.gif",
            primaryMuscle = "Bụng · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Máy cáp + dây thừng",
            instructions = listOf(
                "Quỳ dưới ròng rọc cao gắn dây thừng, nắm dây kéo xuống hai bên mặt.",
                "Gập eo để cuộn người xuống, khuỷu tay hướng về giữa đùi, siết bụng, thở ra khi gập.",
                "Trở về vị trí ban đầu có kiểm soát, hít vào khi duỗi, giữ hông cố định suốt chuyển động.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 12,
            suggestedRepsMax = 15,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.ABS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.ABS_PLANK,
            nameEn = "Plank",
            gifAsset = "plank.gif",
            primaryMuscle = "Bụng · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Không thiết bị",
            instructions = listOf(
                "Chống người trên sàn bằng mũi chân và cẳng tay, khuỷu tay ngay dưới vai.",
                "Giữ thân người thẳng từ đầu đến gót chân, siết chặt bụng.",
                "Giữ tư thế càng lâu càng tốt, thở đều, không để hông võng hoặc nhô cao.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 1,
            suggestedRepsMax = 1,
            suggestedRestSeconds = 30,
            muscleGroupCode = MuscleGroup.ABS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        // Source dataset had no instructions text for this entry (empty array) — written from
        // standard technique knowledge, same as DELT_PUSH_PRESS above.
        ExerciseEntity(
            nameVi = SeedExerciseNames.ABS_SIDE_BRIDGE,
            nameEn = "Side Bridge",
            gifAsset = "side-bridge.gif",
            primaryMuscle = "Bụng · chính",
            secondaryMuscles = listOf("Vai"),
            involvementPercents = listOf(80, 20),
            equipment = "Không thiết bị",
            instructions = listOf(
                "Nằm nghiêng, chống người lên bằng cẳng tay và mép ngoài bàn chân, khuỷu tay ngay dưới vai.",
                "Nâng hông lên khỏi sàn tạo thành đường thẳng từ đầu đến chân, siết chặt bụng.",
                "Giữ tư thế càng lâu càng tốt, thở đều, sau đó đổi bên.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 1,
            suggestedRepsMax = 1,
            suggestedRestSeconds = 30,
            muscleGroupCode = MuscleGroup.ABS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.ABS_RUSSIAN_TWIST,
            nameEn = "Russian Twist",
            gifAsset = "russian-twist.gif",
            primaryMuscle = "Bụng · chính",
            secondaryMuscles = listOf("Lưng dưới"),
            involvementPercents = listOf(65, 35),
            equipment = "Không thiết bị",
            instructions = listOf(
                "Ngồi trên sàn, gối gập, nâng thân trên tạo góc V với đùi, hai tay đan vào nhau duỗi thẳng trước ngực.",
                "Xoay thân trên sang phải tới khi tay song song sàn, thở ra khi xoay.",
                "Xoay về giữa rồi sang trái, luân phiên hai bên đủ số lần quy định.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 15,
            suggestedRepsMax = 20,
            suggestedRestSeconds = 45,
            muscleGroupCode = MuscleGroup.ABS.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.ABS_AIR_BIKE,
            nameEn = "Bicycle Crunch",
            gifAsset = "air-bike.gif",
            primaryMuscle = "Bụng · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Không thiết bị",
            instructions = listOf(
                "Nằm ngửa, lưng dưới ép sát sàn, hai tay đặt nhẹ sau đầu, nâng vai lên khỏi sàn.",
                "Nâng gối lên vuông góc sàn, đạp chân theo nhịp xe đạp, đưa khuỷu tay chạm gối đối diện.",
                "Luân phiên hai bên liên tục, thở ra mỗi lần chạm khuỷu tay vào gối.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 20,
            suggestedRepsMax = 30,
            suggestedRestSeconds = 45,
            muscleGroupCode = MuscleGroup.ABS.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.ABS_HANGING_LEG_RAISE,
            nameEn = "Hanging Leg Raise",
            gifAsset = "hanging-leg-raise.gif",
            primaryMuscle = "Bụng · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Xà đơn",
            instructions = listOf(
                "Treo người trên xà đơn, hai tay duỗi thẳng, chân duỗi thẳng xuống dưới.",
                "Nâng hai chân lên tới khi thân tạo góc 90 độ với chân, thở ra khi nâng, giữ 1 giây ở đỉnh.",
                "Hạ chân xuống có kiểm soát về vị trí ban đầu, hít vào khi hạ.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 8,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.ABS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.ADVANCED.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.ABS_AB_ROLLER,
            nameEn = "Ab Roller",
            gifAsset = "ab-roller.gif",
            primaryMuscle = "Bụng · chính",
            secondaryMuscles = listOf("Vai"),
            involvementPercents = listOf(65, 35),
            equipment = "Bánh xe tập bụng",
            instructions = listOf(
                "Quỳ trên sàn, hai tay cầm bánh xe tập bụng, đặt trước gối.",
                "Lăn bánh xe về trước từ từ, duỗi thẳng người hết mức có thể mà không chạm sàn, hít vào khi lăn.",
                "Kéo người trở lại vị trí ban đầu bằng lực bụng, siết chặt bụng suốt chuyển động, thở ra khi kéo về.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 8,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.ABS.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.ABS_CRUNCH_MACHINE,
            nameEn = "Ab Crunch Machine",
            gifAsset = "ab-crunch-machine.gif",
            primaryMuscle = "Bụng · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Máy tập",
            instructions = listOf(
                "Ngồi vào máy, đặt chân dưới đệm giữ, nắm tay cầm phía trên, khuỷu tay tựa đệm góc 90 độ.",
                "Gập người xuống bằng lực bụng trong khi nâng nhẹ chân lên, thở ra khi gập.",
                "Trở về vị trí ban đầu có kiểm soát, hít vào khi duỗi.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 12,
            suggestedRepsMax = 15,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.ABS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.ABS_DECLINE_CRUNCH,
            nameEn = "Decline Crunch",
            gifAsset = "decline-crunch.gif",
            primaryMuscle = "Bụng · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Ghế dốc",
            instructions = listOf(
                "Cố định chân ở cuối ghế dốc, nằm xuống, hai tay đặt nhẹ hai bên đầu, không đan sau gáy.",
                "Ép lưng dưới xuống ghế, cuộn vai lên khỏi ghế khoảng 10cm, siết bụng và thở ra.",
                "Giữ 1 giây ở đỉnh, sau đó hạ xuống chậm rãi có kiểm soát về vị trí ban đầu.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 15,
            suggestedRepsMax = 20,
            suggestedRestSeconds = 45,
            muscleGroupCode = MuscleGroup.ABS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.ABS_DEAD_BUG,
            nameEn = "Dead Bug",
            gifAsset = "dead-bug.gif",
            primaryMuscle = "Bụng · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Không thiết bị",
            instructions = listOf(
                "Nằm ngửa, hai tay duỗi thẳng lên trần, gối và hông gập 90 độ.",
                "Ép lưng dưới sát sàn, siết bụng, sau đó duỗi thẳng một chân gần chạm sàn trong khi giữ lưng không võng.",
                "Thu chân về vị trí ban đầu, luân phiên đổi chân, giữ lưng dưới ép sàn suốt chuyển động.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 45,
            muscleGroupCode = MuscleGroup.ABS.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        // Gate 32 — Chest library expansion, same curation/sourcing as Gate 26.
        ExerciseEntity(
            nameVi = SeedExerciseNames.CHEST_INCLINE_BARBELL_BENCH_PRESS,
            nameEn = "Barbell Incline Bench Press - Medium Grip",
            gifAsset = "incline-barbell-bench-press.gif",
            primaryMuscle = "Ngực · chính",
            secondaryMuscles = listOf("Vai", "Tay sau"),
            involvementPercents = listOf(55, 23, 22),
            equipment = "Tạ đòn + ghế nghiêng",
            instructions = listOf(
                "Nằm trên ghế nghiêng, nắm đòn tạ rộng vừa phải tạo góc 90 độ ở khuỷu tay, nâng đòn khỏi giá.",
                "Hạ đòn xuống chạm ngực trên có kiểm soát, hít vào khi hạ.",
                "Đẩy đòn lên bằng lực ngực về vị trí ban đầu, thở ra khi đẩy, siết ngực ở đỉnh.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 4,
            suggestedRepsMin = 8,
            suggestedRepsMax = 10,
            suggestedRestSeconds = 90,
            muscleGroupCode = MuscleGroup.CHEST.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.CHEST_DECLINE_BARBELL_BENCH_PRESS,
            nameEn = "Decline Barbell Bench Press",
            gifAsset = "decline-barbell-bench-press.gif",
            primaryMuscle = "Ngực · chính",
            secondaryMuscles = listOf("Vai", "Tay sau"),
            involvementPercents = listOf(55, 23, 22),
            equipment = "Tạ đòn + ghế dốc",
            instructions = listOf(
                "Cố định chân ở cuối ghế dốc, nằm xuống, nắm đòn tạ rộng vừa phải, nâng đòn khỏi giá.",
                "Hạ đòn xuống chạm ngực dưới có kiểm soát, hít vào khi hạ.",
                "Đẩy đòn lên bằng lực ngực về vị trí ban đầu, thở ra khi đẩy, siết ngực ở đỉnh.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 8,
            suggestedRepsMax = 10,
            suggestedRestSeconds = 90,
            muscleGroupCode = MuscleGroup.CHEST.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.CHEST_DUMBBELL_BENCH_PRESS,
            nameEn = "Dumbbell Bench Press",
            gifAsset = "dumbbell-bench-press.gif",
            primaryMuscle = "Ngực · chính",
            secondaryMuscles = listOf("Vai", "Tay sau"),
            involvementPercents = listOf(55, 23, 22),
            equipment = "Tạ đơn + ghế",
            instructions = listOf(
                "Nằm trên ghế, hai tay cầm tạ đơn ngang ngực, lòng bàn tay hướng ra trước, khuỷu tay tạo góc 90 độ.",
                "Đẩy tạ lên bằng lực ngực tới khi tay duỗi thẳng, thở ra khi đẩy, siết ngực ở đỉnh.",
                "Hạ tạ xuống có kiểm soát về vị trí ban đầu, hít vào khi hạ.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 4,
            suggestedRepsMin = 8,
            suggestedRepsMax = 10,
            suggestedRestSeconds = 90,
            muscleGroupCode = MuscleGroup.CHEST.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.CHEST_INCLINE_DUMBBELL_PRESS,
            nameEn = "Incline Dumbbell Press",
            gifAsset = "incline-dumbbell-press.gif",
            primaryMuscle = "Ngực · chính",
            secondaryMuscles = listOf("Vai", "Tay sau"),
            involvementPercents = listOf(55, 23, 22),
            equipment = "Tạ đơn + ghế nghiêng",
            instructions = listOf(
                "Nằm trên ghế nghiêng, hai tay cầm tạ đơn ngang vai, lòng bàn tay hướng ra trước.",
                "Đẩy tạ lên bằng lực ngực tới khi tay duỗi thẳng, thở ra khi đẩy, siết ngực ở đỉnh.",
                "Hạ tạ xuống có kiểm soát về vị trí ban đầu, hít vào khi hạ.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 8,
            suggestedRepsMax = 10,
            suggestedRestSeconds = 90,
            muscleGroupCode = MuscleGroup.CHEST.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.CHEST_DECLINE_DUMBBELL_PRESS,
            nameEn = "Decline Dumbbell Bench Press",
            gifAsset = "decline-dumbbell-bench-press.gif",
            primaryMuscle = "Ngực · chính",
            secondaryMuscles = listOf("Vai", "Tay sau"),
            involvementPercents = listOf(55, 23, 22),
            equipment = "Tạ đơn + ghế dốc",
            instructions = listOf(
                "Cố định chân ở cuối ghế dốc, nằm xuống, hai tay cầm tạ đơn ngang vai, lòng bàn tay hướng ra trước.",
                "Hạ tạ xuống hai bên ngực có kiểm soát, hít vào khi hạ, cẳng tay giữ vuông góc sàn.",
                "Đẩy tạ lên bằng lực ngực về vị trí ban đầu, thở ra khi đẩy, siết ngực ở đỉnh.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 8,
            suggestedRepsMax = 10,
            suggestedRestSeconds = 90,
            muscleGroupCode = MuscleGroup.CHEST.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.CHEST_DUMBBELL_FLYES,
            nameEn = "Dumbbell Flyes",
            gifAsset = "dumbbell-flyes.gif",
            primaryMuscle = "Ngực · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Tạ đơn + ghế",
            instructions = listOf(
                "Nằm trên ghế, hai tay cầm tạ đơn nâng thẳng trên ngực, lòng bàn tay hướng vào nhau, khuỷu tay hơi gập.",
                "Hạ tạ ra hai bên theo đường vòng cung tới khi cảm nhận căng ở ngực, hít vào khi hạ, chỉ chuyển động ở vai.",
                "Khép tay về vị trí ban đầu bằng lực ngực, siết ngực và thở ra khi khép.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.CHEST.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.CHEST_INCLINE_DUMBBELL_FLYES,
            nameEn = "Incline Dumbbell Flyes",
            gifAsset = "incline-dumbbell-flyes.gif",
            primaryMuscle = "Ngực · chính",
            secondaryMuscles = listOf("Vai"),
            involvementPercents = listOf(65, 35),
            equipment = "Tạ đơn + ghế nghiêng",
            instructions = listOf(
                "Nằm trên ghế nghiêng dưới 30 độ, hai tay cầm tạ đơn nâng thẳng trên đầu, khuỷu tay hơi gập.",
                "Hạ tạ ra hai bên theo đường vòng cung, xoay cổ tay để lòng bàn tay hướng vào nhau ở cuối, hít vào khi hạ.",
                "Khép tay về vị trí ban đầu, xoay cổ tay ngược lại, siết ngực và thở ra khi khép.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.CHEST.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.CHEST_MACHINE_BENCH_PRESS,
            nameEn = "Machine Bench Press",
            gifAsset = "machine-bench-press.gif",
            primaryMuscle = "Ngực · chính",
            secondaryMuscles = listOf("Vai", "Tay sau"),
            involvementPercents = listOf(55, 23, 22),
            equipment = "Máy tập",
            instructions = listOf(
                "Ngồi vào máy, chọn mức tạ, nắm tay cầm với lòng bàn tay úp xuống, khuỷu tay ngang vai.",
                "Đẩy tay cầm ra xa bằng lực ngực, thở ra khi đẩy, siết ngực ở đỉnh.",
                "Đưa tay cầm về vị trí ban đầu có kiểm soát, hít vào khi thu về.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.CHEST.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.CHEST_BUTTERFLY,
            nameEn = "Butterfly",
            gifAsset = "butterfly.gif",
            primaryMuscle = "Ngực · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Máy tập",
            instructions = listOf(
                "Ngồi vào máy, lưng tựa phẳng vào đệm, nắm tay cầm với bắp tay trên song song sàn.",
                "Ép hai tay cầm vào nhau, siết chặt ngực ở giữa, thở ra khi ép.",
                "Đưa tay cầm trở lại vị trí ban đầu chậm rãi, hít vào khi mở ra.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.CHEST.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.CHEST_DIPS,
            nameEn = "Dips - Chest Version",
            gifAsset = "dips-chest-version.gif",
            primaryMuscle = "Ngực · chính",
            secondaryMuscles = listOf("Vai", "Tay sau"),
            involvementPercents = listOf(55, 23, 22),
            equipment = "Xà kép",
            instructions = listOf(
                "Chống thẳng người trên xà kép, tay khóa thẳng, thân người nghiêng về trước khoảng 30 độ.",
                "Hạ người xuống từ từ, khuỷu tay mở nhẹ ra ngoài, tới khi cảm nhận căng ở ngực, hít vào khi hạ.",
                "Đẩy người lên về vị trí ban đầu bằng lực ngực, siết ngực ở đỉnh, thở ra khi đẩy.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 8,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 90,
            muscleGroupCode = MuscleGroup.CHEST.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.CHEST_PUSHUP_WIDE,
            nameEn = "Push-Up Wide",
            gifAsset = "pushup-wide.gif",
            primaryMuscle = "Ngực · chính",
            secondaryMuscles = listOf("Bụng", "Vai", "Tay sau"),
            involvementPercents = listOf(50, 17, 17, 16),
            equipment = "Không thiết bị",
            instructions = listOf(
                "Chống hai tay rộng hơn vai, thân người thẳng từ đầu đến gót chân, khuỷu tay duỗi thẳng.",
                "Hạ ngực xuống gần sàn bằng cách gập khuỷu tay, hít vào khi hạ, giữ hông không võng.",
                "Đẩy người lên về vị trí ban đầu bằng lực ngực, thở ra khi đẩy.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 12,
            suggestedRepsMax = 15,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.CHEST.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.CHEST_INCLINE_PUSHUP,
            nameEn = "Incline Push-Up",
            gifAsset = "incline-pushup.gif",
            primaryMuscle = "Ngực · chính",
            secondaryMuscles = listOf("Vai", "Tay sau"),
            involvementPercents = listOf(55, 23, 22),
            equipment = "Ghế/bục",
            instructions = listOf(
                "Đứng đối diện ghế hoặc bục chắc chắn, đặt hai tay lên mép rộng hơn vai một chút.",
                "Bước chân ra sau, giữ thân người thẳng, hạ ngực xuống gần mép ghế bằng cách gập khuỷu tay.",
                "Đẩy người lên về vị trí ban đầu bằng lực ngực, thở ra khi đẩy.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 12,
            suggestedRepsMax = 15,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.CHEST.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.CHEST_FLAT_CABLE_FLYES,
            nameEn = "Flat Bench Cable Flyes",
            gifAsset = "flat-bench-cable-flyes.gif",
            primaryMuscle = "Ngực · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Máy cáp + ghế",
            instructions = listOf(
                "Đặt ghế phẳng giữa hai ròng rọc thấp, nằm lên ghế sao cho ngực ngang hàng với ròng rọc.",
                "Nắm hai tay cầm, mở tay ra hai bên với khuỷu tay hơi gập, cẳng tay song song sàn.",
                "Khép hai tay lại theo đường vòng cung phía trên ngực, siết ngực và thở ra khi khép.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.CHEST.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        // Gate 33 — Back library expansion, same curation/sourcing as Gate 26.
        ExerciseEntity(
            nameVi = SeedExerciseNames.BACK_PULLUPS,
            nameEn = "Pullups",
            gifAsset = "pullups.gif",
            primaryMuscle = "Xô · chính",
            secondaryMuscles = listOf("Tay trước", "Lưng giữa"),
            // Hand-authored (Gate 44 review follow-up): lats dominate the vertical pull, biceps
            // assist substantially, mid-back contributes at the top of the pull but less than
            // the lats/biceps here.
            involvementPercents = listOf(60, 25, 15),
            equipment = "Xà đơn",
            instructions = listOf(
                "Nắm xà rộng hơn vai, lòng bàn tay hướng ra trước, treo người với tay duỗi thẳng, ngực ưỡn.",
                "Kéo người lên tới khi cằm qua xà, siết xô và lưng, thở ra khi kéo.",
                "Hạ người xuống có kiểm soát về vị trí ban đầu, hít vào khi hạ.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 6,
            suggestedRepsMax = 10,
            suggestedRestSeconds = 90,
            muscleGroupCode = MuscleGroup.BACK.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.BACK_CHINUP,
            nameEn = "Chin-Up",
            gifAsset = "chinup.gif",
            primaryMuscle = "Xô · chính",
            secondaryMuscles = listOf("Tay trước", "Cẳng tay", "Lưng giữa"),
            involvementPercents = listOf(50, 17, 17, 16),
            equipment = "Xà đơn",
            instructions = listOf(
                "Nắm xà hẹp hơn vai, lòng bàn tay hướng vào người, treo người với tay duỗi thẳng.",
                "Kéo người lên tới khi đầu ngang xà, khuỷu tay sát người, thở ra khi kéo.",
                "Hạ người xuống có kiểm soát về vị trí ban đầu, hít vào khi hạ.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 6,
            suggestedRepsMax = 10,
            suggestedRestSeconds = 90,
            muscleGroupCode = MuscleGroup.BACK.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.BACK_ONE_ARM_DUMBBELL_ROW,
            nameEn = "One-Arm Dumbbell Row",
            gifAsset = "one-arm-dumbbell-row.gif",
            primaryMuscle = "Xô · chính",
            secondaryMuscles = listOf("Tay trước", "Vai"),
            involvementPercents = listOf(55, 23, 22),
            equipment = "Tạ đơn + ghế",
            instructions = listOf(
                "Đặt một gối và một tay lên ghế phẳng, lưng thẳng song song sàn, tay còn lại cầm tạ đơn thả thẳng.",
                "Kéo tạ lên sát hông, khuỷu tay hướng lên trần, giữ thân người cố định, thở ra khi kéo.",
                "Hạ tạ xuống có kiểm soát về vị trí ban đầu, hoàn thành đủ số lần rồi đổi tay.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.BACK.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.BACK_SEATED_CABLE_ROW,
            nameEn = "Seated Cable Rows",
            gifAsset = "seated-cable-rows.gif",
            primaryMuscle = "Xô · chính",
            secondaryMuscles = listOf("Tay trước", "Vai"),
            involvementPercents = listOf(55, 23, 22),
            equipment = "Máy cáp",
            instructions = listOf(
                "Ngồi vào máy, đặt chân lên bệ đỡ, gối hơi gập, nắm tay cầm chữ V, tay duỗi thẳng.",
                "Kéo tay cầm về phía bụng, giữ lưng thẳng và ngực ưỡn, thở ra khi kéo, siết lưng ở đỉnh.",
                "Đưa tay cầm về vị trí ban đầu có kiểm soát, hít vào khi duỗi.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.BACK.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.BACK_T_BAR_ROW,
            nameEn = "T-Bar Row with Handle",
            gifAsset = "t-bar-row.gif",
            primaryMuscle = "Lưng giữa · chính",
            secondaryMuscles = listOf("Tay trước", "Xô"),
            involvementPercents = listOf(55, 23, 22),
            equipment = "Tạ đòn + tay cầm chữ T",
            instructions = listOf(
                "Đứng trên thanh đòn tạ đã cố định một đầu, nắm tay cầm chữ T, đứng chân rộng, hông đẩy ra sau, ngực ưỡn.",
                "Kéo tạ lên phía bụng trên bằng cách siết bả vai và gập khuỷu tay, thở ra khi kéo.",
                "Hạ tạ xuống có kiểm soát về vị trí ban đầu, hít vào khi hạ.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 75,
            muscleGroupCode = MuscleGroup.BACK.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.BACK_CLOSE_GRIP_LAT_PULLDOWN,
            nameEn = "Close-Grip Front Lat Pulldown",
            gifAsset = "close-grip-front-lat-pulldown.gif",
            primaryMuscle = "Xô · chính",
            secondaryMuscles = listOf("Tay trước", "Lưng giữa", "Vai"),
            involvementPercents = listOf(50, 17, 17, 16),
            equipment = "Máy cáp",
            instructions = listOf(
                "Ngồi vào máy, chỉnh đệm gối vừa vặn, nắm thanh kéo hẹp hơn vai.",
                "Kéo thanh xuống chạm ngực trên, ngả người nhẹ ra sau, siết xô, thở ra khi kéo.",
                "Đưa thanh lên vị trí ban đầu có kiểm soát, hít vào khi duỗi.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.BACK.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.BACK_ONE_ARM_LAT_PULLDOWN,
            nameEn = "One Arm Lat Pulldown",
            gifAsset = "one-arm-lat-pulldown.gif",
            primaryMuscle = "Xô · chính",
            secondaryMuscles = listOf("Tay trước", "Lưng giữa"),
            involvementPercents = listOf(55, 23, 22),
            equipment = "Máy cáp",
            instructions = listOf(
                "Ngồi vào máy, chỉnh đệm gối vừa vặn, nắm tay cầm một tay với lòng bàn tay úp.",
                "Kéo tay cầm xuống, ép khuỷu tay sát người, thở ra khi kéo.",
                "Đưa tay cầm lên vị trí ban đầu có kiểm soát, hoàn thành đủ số lần rồi đổi tay.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.BACK.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.BACK_BARBELL_SHRUG,
            nameEn = "Barbell Shrug",
            gifAsset = "barbell-shrug.gif",
            primaryMuscle = "Cầu vai · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Tạ đòn",
            instructions = listOf(
                "Đứng thẳng, chân rộng bằng vai, hai tay cầm tạ đòn trước đùi, lòng bàn tay hướng vào đùi.",
                "Nhún vai lên cao hết mức, thở ra khi nhún, giữ 1 giây ở đỉnh.",
                "Hạ vai xuống có kiểm soát về vị trí ban đầu, hít vào khi hạ, không dùng lực tay trước.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 12,
            suggestedRepsMax = 15,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.BACK.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.BACK_DUMBBELL_SHRUG,
            nameEn = "Dumbbell Shrug",
            gifAsset = "dumbbell-shrug.gif",
            primaryMuscle = "Cầu vai · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Tạ đơn",
            instructions = listOf(
                "Đứng thẳng, hai tay cầm tạ đơn dọc thân, lòng bàn tay hướng vào người.",
                "Nhún vai lên cao hết mức, thở ra khi nhún, giữ 1 giây ở đỉnh.",
                "Hạ vai xuống có kiểm soát về vị trí ban đầu, hít vào khi hạ.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 12,
            suggestedRepsMax = 15,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.BACK.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.BACK_HYPEREXTENSION,
            nameEn = "Hyperextensions (Back Extensions)",
            gifAsset = "hyperextensions.gif",
            primaryMuscle = "Lưng dưới · chính",
            secondaryMuscles = listOf("Mông", "Đùi sau"),
            involvementPercents = listOf(80, 10, 10),
            equipment = "Ghế ưỡn lưng",
            instructions = listOf(
                "Nằm sấp trên ghế ưỡn lưng, cố định cổ chân dưới đệm, hông tựa trên đệm trên, tay khoanh trước ngực.",
                "Gập người xuống từ từ ở hông, giữ lưng thẳng, hít vào khi gập, tới khi cảm nhận căng đùi sau.",
                "Nâng thân trên lên về vị trí ban đầu, siết lưng dưới, thở ra khi nâng, không ưỡn quá mức.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 12,
            suggestedRepsMax = 15,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.BACK.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.BACK_RACK_PULLS,
            nameEn = "Rack Pulls",
            gifAsset = "rack-pulls.gif",
            primaryMuscle = "Lưng giữa · chính",
            secondaryMuscles = listOf("Cẳng tay", "Mông", "Đùi sau", "Cầu vai"),
            involvementPercents = listOf(45, 14, 14, 14, 13),
            equipment = "Tạ đòn + giá đỡ",
            instructions = listOf(
                "Đặt thanh đòn tạ trên chốt giá đỡ ngang gối, đứng vào tư thế deadlift, chân dưới hông, lưng ưỡn.",
                "Đạp sàn, duỗi thẳng hông và gối để kéo tạ lên, kéo vai ra sau ở đỉnh chuyển động.",
                "Hạ tạ trở lại chốt giá đỡ có kiểm soát, lặp lại.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 5,
            suggestedRepsMax = 6,
            suggestedRestSeconds = 120,
            muscleGroupCode = MuscleGroup.BACK.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.BACK_INVERTED_ROW,
            nameEn = "Inverted Row",
            gifAsset = "inverted-row.gif",
            primaryMuscle = "Lưng giữa · chính",
            secondaryMuscles = listOf("Xô"),
            involvementPercents = listOf(65, 35),
            equipment = "Thanh đòn cố định",
            instructions = listOf(
                "Đặt thanh đòn ngang hông trên giá đỡ, nắm thanh rộng hơn vai, treo người dưới thanh, thân thẳng, gót chân chạm sàn.",
                "Kéo ngực lên sát thanh bằng cách gập khuỷu tay, siết bả vai, thở ra khi kéo.",
                "Hạ người xuống có kiểm soát về vị trí ban đầu, hít vào khi hạ.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.BACK.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.BACK_BENT_OVER_ONE_ARM_ROW,
            nameEn = "Bent Over One-Arm Long Bar Row",
            gifAsset = "bent-over-one-arm-row.gif",
            primaryMuscle = "Lưng giữa · chính",
            secondaryMuscles = listOf("Tay trước", "Xô", "Lưng dưới", "Cầu vai"),
            involvementPercents = listOf(45, 14, 14, 14, 13),
            equipment = "Tạ đòn",
            instructions = listOf(
                "Cố định một đầu thanh đòn tạ vào góc tường, gập người ra trước gần song song sàn, gối hơi gập.",
                "Nắm đầu còn lại của thanh bằng một tay, tay kia chống lên gối, kéo tạ lên sát ngực dưới, khuỷu tay sát người.",
                "Hạ tạ xuống có kiểm soát để căng xô, thở ra khi kéo lên, hoàn thành đủ số lần rồi đổi tay.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 75,
            muscleGroupCode = MuscleGroup.BACK.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        // Gate 34 — Legs library expansion (final gate), same curation/sourcing as Gate 26.
        ExerciseEntity(
            nameVi = SeedExerciseNames.LEGS_FRONT_SQUAT,
            nameEn = "Front Squat (Clean Grip)",
            gifAsset = "front-squat.gif",
            primaryMuscle = "Đùi trước · chính",
            secondaryMuscles = listOf("Bụng", "Mông", "Đùi sau"),
            involvementPercents = listOf(50, 17, 17, 16),
            equipment = "Tạ đòn + giá đỡ",
            instructions = listOf(
                "Đặt thanh đòn tựa trên vai trước, tay giữ tạ bằng ngón tay theo kiểu clean grip, khuỷu tay nâng cao.",
                "Nhấc tạ khỏi giá, bước ra với chân rộng bằng vai, mũi chân hơi mở, giữ đầu và khuỷu tay cao.",
                "Gập gối ngồi xuống giữa hai chân tới khi đùi sau chạm bắp chân, sau đó đạp sàn đứng thẳng dậy.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 4,
            suggestedRepsMin = 6,
            suggestedRepsMax = 8,
            suggestedRestSeconds = 120,
            muscleGroupCode = MuscleGroup.LEGS.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.LEGS_GOBLET_SQUAT,
            nameEn = "Goblet Squat",
            gifAsset = "goblet-squat.gif",
            primaryMuscle = "Đùi trước · chính",
            secondaryMuscles = listOf("Bắp chân", "Mông", "Đùi sau", "Vai"),
            involvementPercents = listOf(45, 14, 14, 14, 13),
            equipment = "Tạ ấm",
            instructions = listOf(
                "Đứng thẳng, ôm tạ ấm sát ngực bằng hai tay, chân rộng bằng vai.",
                "Squat xuống giữa hai chân tới khi đùi sau chạm bắp chân, giữ ngực và đầu thẳng, lưng thẳng.",
                "Dùng khuỷu tay đẩy nhẹ gối ra ngoài ở đáy, sau đó đứng thẳng dậy trở về vị trí ban đầu.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 12,
            suggestedRepsMax = 15,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.LEGS.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.LEGS_BARBELL_LUNGE,
            nameEn = "Barbell Lunge",
            gifAsset = "barbell-lunge.gif",
            primaryMuscle = "Đùi trước · chính",
            secondaryMuscles = listOf("Bắp chân", "Mông", "Đùi sau"),
            involvementPercents = listOf(50, 17, 17, 16),
            equipment = "Tạ đòn + giá đỡ",
            instructions = listOf(
                "Đặt thanh đòn sau vai, nhấc tạ khỏi giá, đứng thẳng với chân rộng bằng hông.",
                "Bước một chân lên trước, hạ người xuống bằng cách gập gối, không để gối vượt quá mũi chân, hít vào khi hạ.",
                "Đạp gót chân trước để đứng thẳng dậy, thở ra khi đẩy, hoàn thành đủ số lần rồi đổi chân.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 10,
            suggestedRepsMax = 12,
            suggestedRestSeconds = 90,
            muscleGroupCode = MuscleGroup.LEGS.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.LEGS_LEG_EXTENSIONS,
            nameEn = "Leg Extensions",
            gifAsset = "leg-extensions.gif",
            primaryMuscle = "Đùi trước · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Máy tập",
            instructions = listOf(
                "Ngồi vào máy, đặt cẳng chân dưới đệm, gối tạo góc 90 độ, hai tay nắm tay cầm hai bên.",
                "Duỗi thẳng chân lên hết mức bằng lực đùi trước, thở ra khi duỗi, giữ 1 giây ở đỉnh.",
                "Hạ chân xuống có kiểm soát về vị trí ban đầu, hít vào khi hạ.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 12,
            suggestedRepsMax = 15,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.LEGS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.LEGS_LYING_LEG_CURL,
            nameEn = "Lying Leg Curls",
            gifAsset = "lying-leg-curls.gif",
            primaryMuscle = "Đùi sau · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Máy tập",
            instructions = listOf(
                "Nằm sấp trên máy, đặt đệm dưới bắp chân, hai tay nắm tay cầm, chân duỗi thẳng.",
                "Gập gối kéo đệm lên hết mức, thở ra khi gập, giữ 1 giây ở đỉnh, thân trên giữ cố định.",
                "Duỗi chân về vị trí ban đầu có kiểm soát, hít vào khi duỗi.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 12,
            suggestedRepsMax = 15,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.LEGS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.LEGS_SEATED_LEG_CURL,
            nameEn = "Seated Leg Curl",
            gifAsset = "seated-leg-curl.gif",
            primaryMuscle = "Đùi sau · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Máy tập",
            instructions = listOf(
                "Ngồi vào máy, đặt bắp chân trên đệm, cố định đùi bằng đệm trên, nắm tay cầm hai bên.",
                "Kéo đệm về sau bằng cách gập gối, thở ra khi kéo, giữ 1 giây ở đỉnh.",
                "Duỗi chân về vị trí ban đầu có kiểm soát, hít vào khi duỗi.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 12,
            suggestedRepsMax = 15,
            suggestedRestSeconds = 60,
            muscleGroupCode = MuscleGroup.LEGS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.LEGS_ROMANIAN_DEADLIFT,
            nameEn = "Romanian Deadlift",
            gifAsset = "romanian-deadlift.gif",
            primaryMuscle = "Đùi sau · chính",
            secondaryMuscles = listOf("Bắp chân", "Mông", "Lưng dưới"),
            // Hand-authored (Gate 44 review follow-up): an RDL is a hip-hinge that isolates the
            // hamstrings more than a conventional deadlift, glutes are a strong secondary hip
            // extensor, lower back holds isometric tension, calves are only a minor stabilizer.
            involvementPercents = listOf(50, 5, 30, 15),
            equipment = "Tạ đòn",
            instructions = listOf(
                "Đứng thẳng, nắm tạ đòn rộng hơn vai một chút, lòng bàn tay úp xuống, gối hơi gập.",
                "Đẩy hông ra sau, hạ tạ xuống dọc theo chân tới dưới gối, giữ lưng thẳng, gối chỉ gập nhẹ (không đặt tạ chạm sàn giữa các lần), hít vào khi hạ.",
                "Đẩy hông về trước để đứng thẳng dậy, thở ra khi đứng, siết mông ở đỉnh.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 8,
            suggestedRepsMax = 10,
            suggestedRestSeconds = 90,
            muscleGroupCode = MuscleGroup.LEGS.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.LEGS_SUMO_DEADLIFT,
            nameEn = "Sumo Deadlift",
            gifAsset = "sumo-deadlift.gif",
            primaryMuscle = "Đùi trước · chính",
            secondaryMuscles = listOf("Háng", "Mông", "Lưng dưới", "Đùi sau"),
            involvementPercents = listOf(45, 14, 14, 14, 13),
            equipment = "Tạ đòn",
            instructions = listOf(
                "Đứng chân rất rộng, mũi chân hướng ra ngoài, tạ đòn ngang giữa bàn chân, gập hông nắm tạ.",
                "Hạ hông thấp, ngực ưỡn, đầu nhìn thẳng, đạp sàn để nâng tạ lên, đẩy hông về trước khi tạ qua gối.",
                "Đứng thẳng dậy hoàn toàn, siết mông ở đỉnh, sau đó hạ tạ xuống sàn có kiểm soát.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 6,
            suggestedRepsMax = 8,
            suggestedRestSeconds = 120,
            muscleGroupCode = MuscleGroup.LEGS.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.LEGS_GLUTE_HAM_RAISE,
            nameEn = "Glute Ham Raise",
            gifAsset = "glute-ham-raise.gif",
            primaryMuscle = "Đùi sau · chính",
            secondaryMuscles = listOf("Bắp chân", "Mông"),
            involvementPercents = listOf(55, 23, 22),
            equipment = "Máy GHR",
            instructions = listOf(
                "Đặt chân vào giữa hai con lăn của máy, nằm sấp, gối ngay sau đệm.",
                "Bắt đầu từ tư thế gập, giữ lưng ưỡn, gập gối kéo người lên bằng lực đùi sau tới khi thân thẳng đứng.",
                "Hạ người xuống trở lại vị trí ban đầu có kiểm soát, không để rơi tự do.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 8,
            suggestedRepsMax = 10,
            suggestedRestSeconds = 90,
            muscleGroupCode = MuscleGroup.LEGS.name,
            movementType = MovementType.COMPOUND.name,
            difficultyCode = ExerciseDifficulty.INTERMEDIATE.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.LEGS_STANDING_CALF_RAISE,
            nameEn = "Standing Calf Raises",
            gifAsset = "standing-calf-raises.gif",
            primaryMuscle = "Bắp chân · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Máy tập",
            instructions = listOf(
                "Đặt vai dưới đệm máy, mũi bàn chân đặt trên bệ, gót chân treo ngoài mép, đứng thẳng.",
                "Nhón gót lên cao hết mức bằng cách duỗi cổ chân, thở ra khi nhón, giữ 1 giây ở đỉnh.",
                "Hạ gót xuống có kiểm soát tới khi bắp chân căng, hít vào khi hạ.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 15,
            suggestedRepsMax = 20,
            suggestedRestSeconds = 45,
            muscleGroupCode = MuscleGroup.LEGS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.LEGS_SEATED_CALF_RAISE,
            nameEn = "Seated Calf Raise",
            gifAsset = "seated-calf-raise.gif",
            primaryMuscle = "Bắp chân · chính",
            secondaryMuscles = emptyList(),
            involvementPercents = listOf(100),
            equipment = "Máy tập",
            instructions = listOf(
                "Ngồi vào máy, đặt mũi bàn chân lên bệ, gót chân treo ngoài mép, đùi dưới đệm tì phía trên.",
                "Nhón gót lên cao hết mức bằng cách duỗi cổ chân, thở ra khi nhón, giữ 1 giây ở đỉnh.",
                "Hạ gót xuống có kiểm soát tới khi bắp chân căng, hít vào khi hạ.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 15,
            suggestedRepsMax = 20,
            suggestedRestSeconds = 45,
            muscleGroupCode = MuscleGroup.LEGS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.LEGS_THIGH_ABDUCTOR,
            nameEn = "Thigh Abductor",
            gifAsset = "thigh-abductor.gif",
            primaryMuscle = "Đùi trước · chính",
            secondaryMuscles = listOf("Mông"),
            involvementPercents = listOf(80, 20),
            equipment = "Máy tập",
            instructions = listOf(
                "Ngồi vào máy, đặt chân vào đệm hai bên, nắm tay cầm, thân trên giữ cố định.",
                "Đẩy hai chân ra xa nhau bằng lực đùi ngoài, thở ra khi đẩy, giữ 1 giây ở đỉnh.",
                "Khép chân về vị trí ban đầu có kiểm soát, hít vào khi khép.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 15,
            suggestedRepsMax = 20,
            suggestedRestSeconds = 45,
            muscleGroupCode = MuscleGroup.LEGS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
        ExerciseEntity(
            nameVi = SeedExerciseNames.LEGS_THIGH_ADDUCTOR,
            nameEn = "Thigh Adductor",
            gifAsset = "thigh-adductor.gif",
            primaryMuscle = "Đùi trước · chính",
            secondaryMuscles = listOf("Mông", "Đùi sau"),
            involvementPercents = listOf(80, 10, 10),
            equipment = "Máy tập",
            instructions = listOf(
                "Ngồi vào máy, đặt chân vào đệm hai bên, nắm tay cầm, thân trên giữ cố định.",
                "Ép hai chân vào nhau bằng lực đùi trong, thở ra khi ép, giữ 1 giây ở đỉnh.",
                "Mở chân về vị trí ban đầu có kiểm soát, hít vào khi mở.",
            ),
            suggestedSetsMin = 3,
            suggestedSetsMax = 3,
            suggestedRepsMin = 15,
            suggestedRepsMax = 20,
            suggestedRestSeconds = 45,
            muscleGroupCode = MuscleGroup.LEGS.name,
            movementType = MovementType.ISOLATION.name,
            difficultyCode = ExerciseDifficulty.BEGINNER.name,
        ),
    ) + SeedExercisesExpansion.exercises

    /** Handbook's (Gate 25) food reference — a simple static list (name, category, macros per
     * 100g), not tied to meal logging. Values are standard, widely-published nutrition figures
     * (USDA-type reference ranges), not sourced from any single proprietary database.
     *
     * P1-6: every name here also exists in the bundled dataset (`assets/foods/vn_foods.json`,
     * USDA FoodData Central values), which [DatabaseSeeder] applies first and which refreshes these
     * rows in place on existing installs. This list stays as the fallback when the asset can't be
     * read, and as the name catalogue [recipes] resolve against. */
    val foods = listOf(
        FoodEntity(
            nameVi = "Ức gà", nameEn = "Chicken breast", category = "Thịt",
            descriptionVi = "Nguồn đạm nạc phổ biến, ít chất béo.",
            kcalPer100g = 165, proteinG = 31.0, carbG = 0.0, fatG = 3.6,
        ),
        FoodEntity(
            nameVi = "Trứng gà", nameEn = "Egg", category = "Trứng",
            descriptionVi = "Đạm hoàn chỉnh, tiện chuẩn bị.",
            kcalPer100g = 155, proteinG = 13.0, carbG = 1.1, fatG = 11.0,
        ),
        FoodEntity(
            nameVi = "Cá hồi", nameEn = "Salmon", category = "Cá & hải sản",
            descriptionVi = "Giàu đạm và omega-3.",
            kcalPer100g = 208, proteinG = 20.0, carbG = 0.0, fatG = 13.0,
        ),
        FoodEntity(
            nameVi = "Thịt bò nạc", nameEn = "Lean beef", category = "Thịt",
            descriptionVi = "Giàu đạm và sắt.",
            kcalPer100g = 250, proteinG = 26.0, carbG = 0.0, fatG = 15.0,
        ),
        FoodEntity(
            nameVi = "Đậu phụ", nameEn = "Tofu", category = "Đậu & đạm thực vật",
            descriptionVi = "Nguồn đạm thực vật phổ biến.",
            kcalPer100g = 76, proteinG = 8.0, carbG = 1.9, fatG = 4.8,
        ),
        FoodEntity(
            nameVi = "Tôm", nameEn = "Shrimp", category = "Cá & hải sản",
            descriptionVi = "Đạm cao, gần như không chất béo.",
            kcalPer100g = 99, proteinG = 24.0, carbG = 0.2, fatG = 0.3,
        ),
        FoodEntity(
            nameVi = "Cơm trắng", nameEn = "White rice (cooked)", category = "Tinh bột",
            descriptionVi = "Nguồn năng lượng chính trong bữa ăn Việt.",
            kcalPer100g = 130, proteinG = 2.7, carbG = 28.0, fatG = 0.3,
        ),
        FoodEntity(
            nameVi = "Khoai lang", nameEn = "Sweet potato", category = "Tinh bột",
            descriptionVi = "Tinh bột hấp thu chậm, giàu chất xơ.",
            kcalPer100g = 86, proteinG = 1.6, carbG = 20.0, fatG = 0.1,
        ),
        FoodEntity(
            nameVi = "Yến mạch", nameEn = "Oats (dry)", category = "Tinh bột",
            descriptionVi = "Phổ biến cho bữa sáng, giàu chất xơ.",
            kcalPer100g = 389, proteinG = 17.0, carbG = 66.0, fatG = 7.0,
        ),
        FoodEntity(
            nameVi = "Bánh mì nguyên cám", nameEn = "Whole wheat bread", category = "Tinh bột",
            descriptionVi = "Tinh bột nguyên cám, nhiều chất xơ hơn bánh mì trắng.",
            kcalPer100g = 247, proteinG = 13.0, carbG = 41.0, fatG = 3.4,
        ),
        FoodEntity(
            nameVi = "Quả bơ", nameEn = "Avocado", category = "Trái cây",
            descriptionVi = "Chất béo không bão hòa tốt cho tim mạch.",
            kcalPer100g = 160, proteinG = 2.0, carbG = 9.0, fatG = 15.0,
        ),
        FoodEntity(
            nameVi = "Hạnh nhân", nameEn = "Almonds", category = "Hạt & quả hạch",
            descriptionVi = "Ăn vặt lành mạnh, năng lượng đậm đặc.",
            kcalPer100g = 579, proteinG = 21.0, carbG = 22.0, fatG = 50.0,
        ),
        FoodEntity(
            nameVi = "Dầu oliu", nameEn = "Olive oil", category = "Dầu & mỡ",
            descriptionVi = "Dùng để nấu ăn hoặc trộn salad.",
            kcalPer100g = 884, proteinG = 0.0, carbG = 0.0, fatG = 100.0,
        ),
        FoodEntity(
            nameVi = "Bông cải xanh", nameEn = "Broccoli", category = "Rau củ",
            descriptionVi = "Giàu chất xơ và vitamin C.",
            kcalPer100g = 34, proteinG = 2.8, carbG = 7.0, fatG = 0.4,
        ),
        FoodEntity(
            nameVi = "Rau bina", nameEn = "Spinach", category = "Rau củ",
            descriptionVi = "Rau lá xanh giàu sắt.",
            kcalPer100g = 23, proteinG = 2.9, carbG = 3.6, fatG = 0.4,
        ),
        FoodEntity(
            nameVi = "Chuối", nameEn = "Banana", category = "Trái cây",
            descriptionVi = "Năng lượng nhanh, giàu kali.",
            kcalPer100g = 89, proteinG = 1.1, carbG = 23.0, fatG = 0.3,
        ),
        FoodEntity(
            nameVi = "Táo", nameEn = "Apple", category = "Trái cây",
            descriptionVi = "Ăn vặt ít calo, giàu chất xơ.",
            kcalPer100g = 52, proteinG = 0.3, carbG = 14.0, fatG = 0.2,
        ),
        // Nutrition Gate B4 — expanded ingredient catalog for the real Recipe system (Part B/C),
        // same "standard, widely-published reference figures" sourcing note as the block above.
        FoodEntity(
            nameVi = "Thịt heo nạc", nameEn = "Lean pork", category = "Thịt",
            descriptionVi = "Thịt heo phần nạc, ít mỡ.",
            kcalPer100g = 143, proteinG = 20.9, carbG = 0.0, fatG = 6.3,
        ),
        FoodEntity(
            nameVi = "Cá basa", nameEn = "Basa fillet", category = "Cá & hải sản",
            descriptionVi = "Cá thịt trắng phổ biến, dễ chế biến.",
            kcalPer100g = 90, proteinG = 18.0, carbG = 0.0, fatG = 2.0,
        ),
        FoodEntity(
            nameVi = "Thịt bò xay", nameEn = "Ground beef (90/10)", category = "Thịt",
            descriptionVi = "Dùng cho món xào, bún bò.",
            kcalPer100g = 176, proteinG = 20.0, carbG = 0.0, fatG = 10.0,
        ),
        FoodEntity(
            nameVi = "Sữa chua không đường", nameEn = "Plain yogurt", category = "Sữa",
            descriptionVi = "Đạm nhẹ, tốt cho tiêu hóa.",
            kcalPer100g = 61, proteinG = 3.5, carbG = 4.7, fatG = 3.3,
        ),
        FoodEntity(
            nameVi = "Gạo lứt", nameEn = "Brown rice (cooked)", category = "Tinh bột",
            descriptionVi = "Tinh bột nguyên cám, nhiều chất xơ hơn cơm trắng.",
            kcalPer100g = 111, proteinG = 2.6, carbG = 23.0, fatG = 0.9,
        ),
        FoodEntity(
            nameVi = "Bún tươi", nameEn = "Rice vermicelli (cooked)", category = "Tinh bột",
            descriptionVi = "Dùng cho bún bò, bún gà, gỏi gà.",
            kcalPer100g = 109, proteinG = 1.8, carbG = 25.0, fatG = 0.2,
        ),
        FoodEntity(
            nameVi = "Bánh phở", nameEn = "Flat rice noodles (cooked)", category = "Tinh bột",
            descriptionVi = "Dùng cho phở bò, phở gà.",
            kcalPer100g = 109, proteinG = 2.0, carbG = 24.0, fatG = 0.2,
        ),
        FoodEntity(
            nameVi = "Miến", nameEn = "Glass noodles (cooked)", category = "Tinh bột",
            descriptionVi = "Miến dong, dùng cho miến gà, miến xào.",
            kcalPer100g = 79, proteinG = 0.2, carbG = 19.0, fatG = 0.1,
        ),
        FoodEntity(
            nameVi = "Dầu ăn", nameEn = "Vegetable oil", category = "Dầu & mỡ",
            descriptionVi = "Dầu thực vật thông dụng cho các món xào/áp chảo.",
            kcalPer100g = 884, proteinG = 0.0, carbG = 0.0, fatG = 100.0,
        ),
        FoodEntity(
            nameVi = "Cà chua", nameEn = "Tomato", category = "Rau củ",
            descriptionVi = "Dùng cho canh chua, xào, salad.",
            kcalPer100g = 18, proteinG = 0.9, carbG = 3.9, fatG = 0.2,
        ),
        FoodEntity(
            nameVi = "Dưa leo", nameEn = "Cucumber", category = "Rau củ",
            descriptionVi = "Ăn kèm hoặc trộn gỏi.",
            kcalPer100g = 15, proteinG = 0.7, carbG = 3.6, fatG = 0.1,
        ),
        FoodEntity(
            nameVi = "Giá đỗ", nameEn = "Bean sprouts", category = "Rau củ",
            descriptionVi = "Ăn kèm phở, bún, món xào.",
            kcalPer100g = 30, proteinG = 3.0, carbG = 5.9, fatG = 0.2,
        ),
        FoodEntity(
            nameVi = "Rau muống", nameEn = "Water spinach", category = "Rau củ",
            descriptionVi = "Rau xào phổ biến trong bữa cơm Việt.",
            kcalPer100g = 19, proteinG = 2.6, carbG = 3.1, fatG = 0.2,
        ),
        FoodEntity(
            nameVi = "Nấm", nameEn = "Mushroom", category = "Rau củ",
            descriptionVi = "Dùng cho món xào, canh, súp.",
            kcalPer100g = 22, proteinG = 3.1, carbG = 3.3, fatG = 0.3,
        ),
        FoodEntity(
            nameVi = "Hành tây", nameEn = "Onion", category = "Rau củ",
            descriptionVi = "Gia vị nền cho nhiều món xào, súp.",
            kcalPer100g = 40, proteinG = 1.1, carbG = 9.3, fatG = 0.1,
        ),
        FoodEntity(
            nameVi = "Cà rốt", nameEn = "Carrot", category = "Rau củ",
            descriptionVi = "Dùng cho món xào, canh, salad.",
            kcalPer100g = 41, proteinG = 0.9, carbG = 10.0, fatG = 0.2,
        ),
        FoodEntity(
            nameVi = "Thơm", nameEn = "Pineapple", category = "Trái cây",
            descriptionVi = "Dùng cho canh chua, món xào, sinh tố.",
            kcalPer100g = 50, proteinG = 0.5, carbG = 13.0, fatG = 0.1,
        ),
        FoodEntity(
            nameVi = "Cam", nameEn = "Orange", category = "Trái cây",
            descriptionVi = "Ăn vặt hoặc ép nước.",
            kcalPer100g = 47, proteinG = 0.9, carbG = 12.0, fatG = 0.1,
        ),
        FoodEntity(
            nameVi = "Nước mắm", nameEn = "Fish sauce", category = "Gia vị",
            descriptionVi = "Gia vị nền của ẩm thực Việt, dùng lượng nhỏ.",
            kcalPer100g = 35, proteinG = 5.0, carbG = 3.6, fatG = 0.0,
        ),
        FoodEntity(
            nameVi = "Đường", nameEn = "Sugar", category = "Gia vị",
            descriptionVi = "Gia vị tạo vị ngọt, dùng lượng nhỏ.",
            kcalPer100g = 387, proteinG = 0.0, carbG = 100.0, fatG = 0.0,
        ),
        // Gate B1 backfill: every row above predates `normalizedName` (defaults to "" via the
        // entity's default param) — compute it here once rather than hand-editing 12+ literals.
    ).map { it.copy(normalizedName = com.fitviet.app.util.normalizeVietnamese(it.nameVi)) }

    /** One ingredient line, resolved to a real [FoodEntity] id by [foodName] (must match a
     * [foods] entry's `nameVi` exactly) at seed time — same name-lookup idiom
     * [ProgramExerciseSeed.exerciseName] already uses for exercises. */
    data class RecipeIngredientSeed(val foodName: String, val grams: Double, val displayQuantity: String? = null)

    /** [code] is a [com.fitviet.app.domain.RecipeVariantType] name. */
    data class RecipeVariantSeed(
        val code: String,
        val kcalMultiplier: Double = 1.0,
        val proteinMultiplier: Double = 1.0,
        val carbMultiplier: Double = 1.0,
        val fatMultiplier: Double = 1.0,
    )

    /** [category] doubles as the meal-slot marker ("Bữa sáng"/"Bữa trưa"/"Bữa tối"/"Bữa phụ"),
     * same free-text values [com.fitviet.app.data.local.entity.MealEntity.slot] already uses —
     * this is how [com.fitviet.app.domain.MealPlanGenerator]'s "exact slot match" priority reads
     * which meal a recipe belongs to, no separate `mealType` column needed. [difficultyCode] is a
     * [com.fitviet.app.domain.RecipeDifficulty] name. Nutrition is never stored here — it's always
     * computed from [ingredients] at read time by
     * [com.fitviet.app.domain.RecipeNutritionCalculator]. */
    data class RecipeSeed(
        val nameVi: String,
        val category: String,
        val baseServings: Int,
        val prepTimeMinutes: Int,
        val cookTimeMinutes: Int,
        val difficultyCode: String,
        val tags: List<String>,
        val instructions: List<String>,
        val ingredients: List<RecipeIngredientSeed>,
        val variants: List<RecipeVariantSeed> = listOf(RecipeVariantSeed("STANDARD")),
    )

    /** Nutrition module's real recipe catalog (Gate B4) — 24 dishes across all 4 meal slots,
     * Vietnamese-first per the design brief, deliberately reference/seed-tier data (not
     * medical-grade), computed deterministically from [foods] at read time, never hardcoded. */
    val recipes: List<RecipeSeed> = listOf(
        // Bữa sáng (5)
        RecipeSeed(
            nameVi = "Trứng ốp", category = "Bữa sáng", baseServings = 1,
            prepTimeMinutes = 3, cookTimeMinutes = 5, difficultyCode = "EASY",
            tags = listOf("Món Việt", "Dễ làm", "≤15 phút"),
            instructions = listOf(
                "Đập trứng ra chảo nóng đã tráng dầu.",
                "Chiên lửa vừa 2-3 phút tới khi lòng trắng chín.",
                "Nêm chút muối tiêu, dùng nóng.",
            ),
            ingredients = listOf(
                RecipeIngredientSeed("Trứng gà", 100.0, "2 quả"),
                RecipeIngredientSeed("Dầu ăn", 5.0),
            ),
        ),
        RecipeSeed(
            nameVi = "Overnight oats", category = "Bữa sáng", baseServings = 1,
            prepTimeMinutes = 5, cookTimeMinutes = 0, difficultyCode = "EASY",
            tags = listOf("Dễ làm", "≤15 phút"),
            instructions = listOf(
                "Trộn yến mạch với sữa chua trong hũ.",
                "Thái lát chuối cho lên trên.",
                "Đậy nắp, để tủ lạnh qua đêm.",
            ),
            ingredients = listOf(
                RecipeIngredientSeed("Yến mạch", 50.0),
                RecipeIngredientSeed("Sữa chua không đường", 100.0),
                RecipeIngredientSeed("Chuối", 50.0),
            ),
            variants = listOf(RecipeVariantSeed("STANDARD"), RecipeVariantSeed("HIGH_PROTEIN", proteinMultiplier = 1.3)),
        ),
        RecipeSeed(
            nameVi = "Cháo yến mạch chuối", category = "Bữa sáng", baseServings = 1,
            prepTimeMinutes = 5, cookTimeMinutes = 10, difficultyCode = "EASY",
            tags = listOf("Món Việt", "Dễ làm"),
            instructions = listOf(
                "Nấu yến mạch với nước tới khi sánh.",
                "Thái chuối trộn vào, thêm sữa chua.",
                "Dùng ấm.",
            ),
            ingredients = listOf(
                RecipeIngredientSeed("Yến mạch", 40.0),
                RecipeIngredientSeed("Chuối", 80.0),
                RecipeIngredientSeed("Sữa chua không đường", 50.0),
            ),
        ),
        RecipeSeed(
            nameVi = "Bánh mì trứng ốp", category = "Bữa sáng", baseServings = 1,
            prepTimeMinutes = 5, cookTimeMinutes = 8, difficultyCode = "EASY",
            tags = listOf("Món Việt", "Dễ làm", "≤15 phút"),
            instructions = listOf(
                "Chiên trứng ốp la với dầu ăn.",
                "Nướng bánh mì, kẹp trứng và cà chua thái lát.",
            ),
            ingredients = listOf(
                RecipeIngredientSeed("Bánh mì nguyên cám", 60.0),
                RecipeIngredientSeed("Trứng gà", 100.0, "2 quả"),
                RecipeIngredientSeed("Dầu ăn", 5.0),
                RecipeIngredientSeed("Cà chua", 30.0),
            ),
        ),
        RecipeSeed(
            nameVi = "Sinh tố chuối bơ", category = "Bữa sáng", baseServings = 1,
            prepTimeMinutes = 5, cookTimeMinutes = 0, difficultyCode = "EASY",
            tags = listOf("Dễ làm", "≤15 phút"),
            instructions = listOf("Cho tất cả nguyên liệu vào máy xay.", "Xay nhuyễn, dùng ngay."),
            ingredients = listOf(
                RecipeIngredientSeed("Chuối", 100.0),
                RecipeIngredientSeed("Quả bơ", 50.0),
                RecipeIngredientSeed("Sữa chua không đường", 100.0),
            ),
            variants = listOf(RecipeVariantSeed("STANDARD"), RecipeVariantSeed("BULK", kcalMultiplier = 1.2)),
        ),
        // Bữa trưa (8)
        RecipeSeed(
            nameVi = "Cơm ức gà", category = "Bữa trưa", baseServings = 1,
            prepTimeMinutes = 10, cookTimeMinutes = 15, difficultyCode = "EASY",
            tags = listOf("Món Việt", "Dễ làm", "Giàu protein"),
            instructions = listOf(
                "Ướp ức gà với chút muối, tiêu.",
                "Áp chảo ức gà mỗi mặt 5-6 phút đến chín vàng.",
                "Xới cơm trắng ra đĩa, thái ức gà, bày cùng bông cải luộc.",
            ),
            ingredients = listOf(
                RecipeIngredientSeed("Ức gà", 150.0),
                RecipeIngredientSeed("Cơm trắng", 200.0),
                RecipeIngredientSeed("Bông cải xanh", 100.0),
                RecipeIngredientSeed("Dầu ăn", 5.0),
            ),
            variants = listOf(
                RecipeVariantSeed("STANDARD"),
                RecipeVariantSeed("CUT", kcalMultiplier = 0.85),
                RecipeVariantSeed("HIGH_PROTEIN", proteinMultiplier = 1.35),
            ),
        ),
        RecipeSeed(
            nameVi = "Ức gà sả ớt", category = "Bữa trưa", baseServings = 1,
            prepTimeMinutes = 15, cookTimeMinutes = 15, difficultyCode = "MEDIUM",
            tags = listOf("Món Việt", "Giàu protein"),
            instructions = listOf(
                "Ướp ức gà thái miếng với sả ớt băm, nước mắm.",
                "Xào ức gà với hành tây tới chín vàng.",
                "Ăn kèm cơm trắng.",
            ),
            ingredients = listOf(
                RecipeIngredientSeed("Ức gà", 150.0),
                RecipeIngredientSeed("Cơm trắng", 200.0),
                RecipeIngredientSeed("Hành tây", 30.0),
                RecipeIngredientSeed("Dầu ăn", 8.0),
                RecipeIngredientSeed("Nước mắm", 10.0),
            ),
            variants = listOf(RecipeVariantSeed("STANDARD"), RecipeVariantSeed("CUT", kcalMultiplier = 0.85)),
        ),
        RecipeSeed(
            nameVi = "Bò xào rau", category = "Bữa trưa", baseServings = 1,
            prepTimeMinutes = 10, cookTimeMinutes = 10, difficultyCode = "EASY",
            tags = listOf("Món Việt", "Dễ làm", "Giàu protein", "≤15 phút"),
            instructions = listOf(
                "Ướp thịt bò với chút nước mắm, tiêu.",
                "Xào bò lửa lớn 2 phút cho tái, để riêng.",
                "Xào rau củ chín tới, cho bò vào đảo đều.",
            ),
            ingredients = listOf(
                RecipeIngredientSeed("Thịt bò nạc", 150.0),
                RecipeIngredientSeed("Bông cải xanh", 100.0),
                RecipeIngredientSeed("Cà rốt", 50.0),
                RecipeIngredientSeed("Dầu ăn", 8.0),
            ),
            variants = listOf(RecipeVariantSeed("STANDARD"), RecipeVariantSeed("HIGH_PROTEIN", proteinMultiplier = 1.2)),
        ),
        RecipeSeed(
            nameVi = "Cá áp chảo", category = "Bữa trưa", baseServings = 1,
            prepTimeMinutes = 10, cookTimeMinutes = 10, difficultyCode = "EASY",
            tags = listOf("Món Việt", "Dễ làm", "≤15 phút"),
            instructions = listOf(
                "Ướp cá với muối tiêu.",
                "Áp chảo mỗi mặt 3-4 phút tới vàng.",
                "Dùng kèm cơm và cà chua.",
            ),
            ingredients = listOf(
                RecipeIngredientSeed("Cá basa", 180.0),
                RecipeIngredientSeed("Cơm trắng", 150.0),
                RecipeIngredientSeed("Dầu ăn", 6.0),
                RecipeIngredientSeed("Cà chua", 40.0),
            ),
        ),
        RecipeSeed(
            nameVi = "Cơm gạo lứt đậu hũ", category = "Bữa trưa", baseServings = 1,
            prepTimeMinutes = 10, cookTimeMinutes = 15, difficultyCode = "EASY",
            tags = listOf("Món Việt", "Dễ làm", "Giảm mỡ"),
            instructions = listOf(
                "Chiên đậu phụ vàng đều các mặt.",
                "Xào rau muống với chút dầu ăn.",
                "Dùng cùng gạo lứt.",
            ),
            ingredients = listOf(
                RecipeIngredientSeed("Gạo lứt", 200.0),
                RecipeIngredientSeed("Đậu phụ", 150.0),
                RecipeIngredientSeed("Rau muống", 100.0),
                RecipeIngredientSeed("Dầu ăn", 8.0),
            ),
        ),
        RecipeSeed(
            nameVi = "Ức gà xào bông cải", category = "Bữa trưa", baseServings = 1,
            prepTimeMinutes = 10, cookTimeMinutes = 10, difficultyCode = "EASY",
            tags = listOf("Món Việt", "Dễ làm", "Giảm mỡ", "≤15 phút"),
            instructions = listOf(
                "Thái ức gà miếng vừa ăn, ướp gia vị.",
                "Xào ức gà chín tới.",
                "Cho bông cải vào xào cùng 3-4 phút.",
            ),
            ingredients = listOf(
                RecipeIngredientSeed("Ức gà", 150.0),
                RecipeIngredientSeed("Bông cải xanh", 150.0),
                RecipeIngredientSeed("Dầu ăn", 8.0),
            ),
            variants = listOf(RecipeVariantSeed("STANDARD"), RecipeVariantSeed("CUT", kcalMultiplier = 0.8)),
        ),
        RecipeSeed(
            nameVi = "Thịt bò xào nấm", category = "Bữa trưa", baseServings = 1,
            prepTimeMinutes = 10, cookTimeMinutes = 10, difficultyCode = "EASY",
            tags = listOf("Món Việt", "Dễ làm"),
            instructions = listOf(
                "Xào thịt bò với hành tây.",
                "Cho nấm vào xào tới mềm.",
                "Nêm nước mắm vừa ăn.",
            ),
            ingredients = listOf(
                RecipeIngredientSeed("Thịt bò xay", 150.0),
                RecipeIngredientSeed("Nấm", 100.0),
                RecipeIngredientSeed("Hành tây", 30.0),
                RecipeIngredientSeed("Dầu ăn", 8.0),
            ),
        ),
        RecipeSeed(
            nameVi = "Tôm xào rau củ", category = "Bữa trưa", baseServings = 1,
            prepTimeMinutes = 10, cookTimeMinutes = 10, difficultyCode = "EASY",
            tags = listOf("Món Việt", "Dễ làm", "Giàu protein", "≤15 phút"),
            instructions = listOf(
                "Xào tôm chín tới, để riêng.",
                "Xào rau củ chín tới.",
                "Trộn tôm vào, nêm vừa ăn.",
            ),
            ingredients = listOf(
                RecipeIngredientSeed("Tôm", 150.0),
                RecipeIngredientSeed("Cà rốt", 50.0),
                RecipeIngredientSeed("Bông cải xanh", 80.0),
                RecipeIngredientSeed("Dầu ăn", 6.0),
            ),
            variants = listOf(RecipeVariantSeed("STANDARD"), RecipeVariantSeed("HIGH_PROTEIN", proteinMultiplier = 1.25)),
        ),
        // Bữa tối (7)
        RecipeSeed(
            nameVi = "Cá hấp", category = "Bữa tối", baseServings = 1,
            prepTimeMinutes = 10, cookTimeMinutes = 15, difficultyCode = "EASY",
            tags = listOf("Món Việt", "Giảm mỡ"),
            instructions = listOf(
                "Xếp cá lên đĩa cùng hành tây, cà rốt thái sợi.",
                "Hấp cách thủy 12-15 phút.",
                "Rưới nước mắm khi dùng, ăn kèm cơm trắng.",
            ),
            ingredients = listOf(
                RecipeIngredientSeed("Cá basa", 180.0),
                RecipeIngredientSeed("Cơm trắng", 150.0),
                RecipeIngredientSeed("Hành tây", 20.0),
                RecipeIngredientSeed("Cà rốt", 30.0),
                RecipeIngredientSeed("Nước mắm", 10.0),
            ),
        ),
        RecipeSeed(
            nameVi = "Gỏi gà", category = "Bữa tối", baseServings = 1,
            prepTimeMinutes = 15, cookTimeMinutes = 10, difficultyCode = "MEDIUM",
            tags = listOf("Món Việt", "Giảm mỡ", "Giàu protein"),
            instructions = listOf(
                "Luộc chín ức gà, xé sợi.",
                "Trộn cùng dưa leo, cà rốt, hành tây bào sợi.",
                "Nêm nước mắm chua ngọt.",
            ),
            ingredients = listOf(
                RecipeIngredientSeed("Ức gà", 120.0),
                RecipeIngredientSeed("Dưa leo", 80.0),
                RecipeIngredientSeed("Cà rốt", 50.0),
                RecipeIngredientSeed("Hành tây", 20.0),
                RecipeIngredientSeed("Nước mắm", 10.0),
                RecipeIngredientSeed("Đường", 5.0),
            ),
            variants = listOf(RecipeVariantSeed("STANDARD"), RecipeVariantSeed("CUT", kcalMultiplier = 0.85)),
        ),
        RecipeSeed(
            nameVi = "Phở bò", category = "Bữa tối", baseServings = 1,
            prepTimeMinutes = 10, cookTimeMinutes = 20, difficultyCode = "MEDIUM",
            tags = listOf("Món Việt"),
            instructions = listOf(
                "Trụng bánh phở qua nước sôi.",
                "Xếp thịt bò thái mỏng, hành tây lên trên.",
                "Chan nước dùng nóng, ăn kèm giá đỗ.",
            ),
            ingredients = listOf(
                RecipeIngredientSeed("Bánh phở", 200.0),
                RecipeIngredientSeed("Thịt bò nạc", 100.0),
                RecipeIngredientSeed("Hành tây", 30.0),
                RecipeIngredientSeed("Giá đỗ", 50.0),
            ),
        ),
        RecipeSeed(
            nameVi = "Bún bò", category = "Bữa tối", baseServings = 1,
            prepTimeMinutes = 15, cookTimeMinutes = 20, difficultyCode = "MEDIUM",
            tags = listOf("Món Việt", "Giàu protein"),
            instructions = listOf(
                "Trụng bún, xếp ra tô.",
                "Xào sơ thịt bò với gia vị.",
                "Chan nước dùng, ăn kèm giá đỗ, rau muống.",
            ),
            ingredients = listOf(
                RecipeIngredientSeed("Bún tươi", 200.0),
                RecipeIngredientSeed("Thịt bò nạc", 120.0),
                RecipeIngredientSeed("Giá đỗ", 50.0),
                RecipeIngredientSeed("Rau muống", 50.0),
            ),
            variants = listOf(RecipeVariantSeed("STANDARD"), RecipeVariantSeed("HIGH_PROTEIN", proteinMultiplier = 1.2)),
        ),
        RecipeSeed(
            nameVi = "Bún gà", category = "Bữa tối", baseServings = 1,
            prepTimeMinutes = 15, cookTimeMinutes = 15, difficultyCode = "EASY",
            tags = listOf("Món Việt", "Giảm mỡ"),
            instructions = listOf(
                "Luộc chín ức gà, xé sợi.",
                "Trụng bún ra tô.",
                "Chan nước dùng, thêm gà xé và giá đỗ.",
            ),
            ingredients = listOf(
                RecipeIngredientSeed("Bún tươi", 200.0),
                RecipeIngredientSeed("Ức gà", 120.0),
                RecipeIngredientSeed("Giá đỗ", 50.0),
                RecipeIngredientSeed("Hành tây", 20.0),
            ),
            variants = listOf(RecipeVariantSeed("STANDARD"), RecipeVariantSeed("CUT", kcalMultiplier = 0.85)),
        ),
        RecipeSeed(
            nameVi = "Canh chua cá basa", category = "Bữa tối", baseServings = 1,
            prepTimeMinutes = 10, cookTimeMinutes = 15, difficultyCode = "MEDIUM",
            tags = listOf("Món Việt", "Giảm mỡ"),
            instructions = listOf(
                "Nấu sôi nước cùng cà chua, thơm.",
                "Cho cá vào nấu chín.",
                "Nêm chua ngọt, thêm giá đỗ trước khi tắt bếp. Ăn kèm cơm trắng.",
            ),
            ingredients = listOf(
                RecipeIngredientSeed("Cá basa", 150.0),
                RecipeIngredientSeed("Cơm trắng", 150.0),
                RecipeIngredientSeed("Cà chua", 60.0),
                RecipeIngredientSeed("Thơm", 60.0),
                RecipeIngredientSeed("Giá đỗ", 40.0),
            ),
        ),
        RecipeSeed(
            nameVi = "Ức gà áp chảo", category = "Bữa tối", baseServings = 1,
            prepTimeMinutes = 10, cookTimeMinutes = 12, difficultyCode = "EASY",
            tags = listOf("Món Việt", "Dễ làm", "Giàu protein"),
            instructions = listOf(
                "Ướp ức gà với muối tiêu.",
                "Áp chảo mỗi mặt 5-6 phút.",
                "Dùng kèm salad cà chua dưa leo.",
            ),
            ingredients = listOf(
                RecipeIngredientSeed("Ức gà", 180.0),
                RecipeIngredientSeed("Dầu ăn", 6.0),
                RecipeIngredientSeed("Cà chua", 40.0),
                RecipeIngredientSeed("Dưa leo", 40.0),
            ),
            variants = listOf(
                RecipeVariantSeed("STANDARD"),
                RecipeVariantSeed("HIGH_PROTEIN", proteinMultiplier = 1.3),
                RecipeVariantSeed("CUT", kcalMultiplier = 0.85),
            ),
        ),
        // Bữa phụ (4)
        RecipeSeed(
            nameVi = "Sữa chua chuối", category = "Bữa phụ", baseServings = 1,
            prepTimeMinutes = 3, cookTimeMinutes = 0, difficultyCode = "EASY",
            tags = listOf("Dễ làm", "≤15 phút"),
            instructions = listOf("Thái lát chuối.", "Trộn cùng sữa chua, dùng lạnh."),
            ingredients = listOf(
                RecipeIngredientSeed("Sữa chua không đường", 150.0),
                RecipeIngredientSeed("Chuối", 60.0),
            ),
        ),
        RecipeSeed(
            nameVi = "Khoai lang nướng", category = "Bữa phụ", baseServings = 1,
            prepTimeMinutes = 5, cookTimeMinutes = 30, difficultyCode = "EASY",
            tags = listOf("Món Việt", "Dễ làm", "Giảm mỡ"),
            instructions = listOf("Rửa sạch khoai, để nguyên vỏ.", "Nướng 200°C trong 25-30 phút tới mềm."),
            ingredients = listOf(RecipeIngredientSeed("Khoai lang", 200.0)),
        ),
        RecipeSeed(
            nameVi = "Salad bơ trứng", category = "Bữa phụ", baseServings = 1,
            prepTimeMinutes = 10, cookTimeMinutes = 10, difficultyCode = "EASY",
            tags = listOf("Dễ làm", "Giàu protein", "≤15 phút"),
            instructions = listOf("Luộc chín trứng, bổ đôi.", "Thái bơ, dưa leo.", "Trộn đều, nêm nhẹ."),
            ingredients = listOf(
                RecipeIngredientSeed("Quả bơ", 80.0),
                RecipeIngredientSeed("Trứng gà", 50.0, "1 quả"),
                RecipeIngredientSeed("Dưa leo", 50.0),
            ),
            variants = listOf(RecipeVariantSeed("STANDARD"), RecipeVariantSeed("HIGH_PROTEIN", proteinMultiplier = 1.2)),
        ),
        RecipeSeed(
            nameVi = "Gỏi tôm dưa leo", category = "Bữa phụ", baseServings = 1,
            prepTimeMinutes = 10, cookTimeMinutes = 8, difficultyCode = "EASY",
            tags = listOf("Món Việt", "Giảm mỡ", "≤15 phút"),
            instructions = listOf("Luộc chín tôm.", "Trộn cùng dưa leo, cà rốt bào sợi.", "Nêm chua ngọt nhẹ."),
            ingredients = listOf(
                RecipeIngredientSeed("Tôm", 100.0),
                RecipeIngredientSeed("Dưa leo", 100.0),
                RecipeIngredientSeed("Cà rốt", 30.0),
            ),
        ),
    )

    /** One template's day-structure entry, pre-codec — [MealPlanTemplateCodec.encode]d at seed
     * time into [com.fitviet.app.data.local.entity.MealPlanTemplateEntity.dayStructureJson]. */
    data class MealPlanTemplateSeed(
        val nameVi: String,
        val descriptionVi: String,
        val goalCode: String,
        val kcalPerDay: Int,
        val proteinPerDayG: Int,
        val mealsPerDay: Int,
        val difficultyCode: String,
        val dayStructure: List<MealPlanTemplateDay>,
    )

    private val FOUR_MEAL_STRUCTURE = listOf(
        MealPlanTemplateDay("Bữa sáng", 25),
        MealPlanTemplateDay("Bữa trưa", 35),
        MealPlanTemplateDay("Bữa tối", 30),
        MealPlanTemplateDay("Bữa phụ", 10),
    )
    private val THREE_MEAL_STRUCTURE = listOf(
        MealPlanTemplateDay("Bữa sáng", 30),
        MealPlanTemplateDay("Bữa trưa", 40),
        MealPlanTemplateDay("Bữa tối", 30),
    )

    /** Nutrition module's "Thực đơn mẫu" catalog (Gate B5) — 7 curated starter plans, stored in
     * the database per the backend's explicit requirement (never hardcoded in UI). */
    val mealPlanTemplateSeeds: List<MealPlanTemplateSeed> = listOf(
        MealPlanTemplateSeed(
            nameVi = "Giảm mỡ 1.800 kcal", descriptionVi = "Mức calo thâm hụt vừa phải cho người mới bắt đầu giảm mỡ.",
            goalCode = "CUT", kcalPerDay = 1800, proteinPerDayG = 130, mealsPerDay = 4,
            difficultyCode = "EASY", dayStructure = FOUR_MEAL_STRUCTURE,
        ),
        MealPlanTemplateSeed(
            nameVi = "Giảm mỡ 2.000 kcal", descriptionVi = "Thâm hụt nhẹ, phù hợp người hoạt động nhiều hơn.",
            goalCode = "CUT", kcalPerDay = 2000, proteinPerDayG = 140, mealsPerDay = 4,
            difficultyCode = "EASY", dayStructure = FOUR_MEAL_STRUCTURE,
        ),
        MealPlanTemplateSeed(
            nameVi = "Duy trì 2.200 kcal", descriptionVi = "Giữ cân nặng ổn định, cân bằng 4 bữa mỗi ngày.",
            goalCode = "MAINTAIN", kcalPerDay = 2200, proteinPerDayG = 140, mealsPerDay = 4,
            difficultyCode = "EASY", dayStructure = FOUR_MEAL_STRUCTURE,
        ),
        MealPlanTemplateSeed(
            nameVi = "Giàu protein", descriptionVi = "Ưu tiên các món giàu đạm, phù hợp tăng cơ.",
            goalCode = "BULK", kcalPerDay = 2400, proteinPerDayG = 180, mealsPerDay = 4,
            difficultyCode = "MEDIUM", dayStructure = FOUR_MEAL_STRUCTURE,
        ),
        MealPlanTemplateSeed(
            nameVi = "Dễ nấu", descriptionVi = "Các món đơn giản, ít bước chế biến, chỉ 3 bữa mỗi ngày.",
            goalCode = "MAINTAIN", kcalPerDay = 2000, proteinPerDayG = 130, mealsPerDay = 3,
            difficultyCode = "EASY", dayStructure = THREE_MEAL_STRUCTURE,
        ),
        MealPlanTemplateSeed(
            nameVi = "Tiết kiệm", descriptionVi = "Nguyên liệu phổ biến, dễ tìm, chi phí thấp.",
            goalCode = "MAINTAIN", kcalPerDay = 2000, proteinPerDayG = 120, mealsPerDay = 3,
            difficultyCode = "EASY", dayStructure = THREE_MEAL_STRUCTURE,
        ),
        MealPlanTemplateSeed(
            nameVi = "Món Việt 7 ngày", descriptionVi = "Thực đơn thuần Việt cho cả tuần, đủ 4 bữa mỗi ngày.",
            goalCode = "MAINTAIN", kcalPerDay = 2200, proteinPerDayG = 140, mealsPerDay = 4,
            difficultyCode = "EASY", dayStructure = FOUR_MEAL_STRUCTURE,
        ),
    )

    /** One exercise target within a [ProgramDaySeed] — resolved to a real [ExerciseEntity] id by
     * [exerciseName] (a [SeedExerciseNames] constant) at seed time.
     * [supersetGroup] mirrors [com.fitviet.app.data.local.entity.ProgramExerciseEntity.supersetGroup]
     * — left null (straight sets) unless deliberately hand-authored for a specific day. */
    data class ProgramExerciseSeed(
        val exerciseName: String,
        val targetSets: Int,
        val targetRepsMin: Int,
        val targetRepsMax: Int,
        val supersetGroup: String? = null,
    )

    /** One calendar-weekday slot (ISO 1=Monday..7=Sunday) in a program's weekly schedule (2b). */
    data class ProgramDaySeed(
        val dayOfWeek: Int,
        val titleVi: String,
        val isRestDay: Boolean = false,
        val exercises: List<ProgramExerciseSeed> = emptyList(),
    )

    /**
     * Real per-program weekly schedules (Gate 15) — index-aligned with [programs], so
     * `programSchedules[i]` is the schedule for `programs[i]`. Replaces 2b's previous
     * one-size-fits-all static PPL reference week (see PROGRESS.md, Gate 3's "no per-day exercise
     * assignment exists yet" scope note, now closed).
     *
     * Program 2 ("Giảm mỡ 30 ngày tại nhà") is honestly constrained by this library's content: it's
     * the only no-equipment program, and this library only has 2 bodyweight exercises (Pushup,
     * Crunch) — its schedule reuses that pair at two intensities rather than inventing exercises
     * the library doesn't have. Expanding the bodyweight/no-equipment section of the library would
     * make this richer; not done here since that's a content-library task, not a data-model one.
     */
    val programSchedules: List<List<ProgramDaySeed>> = listOf(
        // Program 1: Tăng cơ toàn thân 8 tuần — 4 sessions/week, gym equipment, upper/lower split.
        listOf(
            ProgramDaySeed(
                dayOfWeek = 1,
                titleVi = "Ngực & Vai",
                // Compound presses first, then a hand-authored finishing superset (Gate 47) —
                // Cable fly + Lateral raise. Adjacent and sharing a group value is what makes
                // buildBlocks() treat them as one block; both already share targetSets/targetReps
                // so no rounds are lost reconciling them.
                exercises = listOf(
                    ProgramExerciseSeed(SeedExerciseNames.BENCH_PRESS, 4, 8, 10),
                    ProgramExerciseSeed(SeedExerciseNames.SHOULDER_PRESS, 3, 8, 10),
                    ProgramExerciseSeed(SeedExerciseNames.CABLE_FLY, 3, 12, 15, supersetGroup = "A"),
                    ProgramExerciseSeed(SeedExerciseNames.LATERAL_RAISE, 3, 12, 15, supersetGroup = "A"),
                ),
            ),
            ProgramDaySeed(
                dayOfWeek = 2,
                titleVi = "Lưng & Tay",
                exercises = listOf(
                    ProgramExerciseSeed(SeedExerciseNames.LAT_PULLDOWN, 4, 8, 10),
                    ProgramExerciseSeed(SeedExerciseNames.BENT_OVER_ROW, 3, 8, 10),
                    ProgramExerciseSeed(SeedExerciseNames.BARBELL_CURL, 3, 10, 12),
                    ProgramExerciseSeed(SeedExerciseNames.TRICEPS_PUSHDOWN, 3, 12, 15),
                ),
            ),
            ProgramDaySeed(dayOfWeek = 3, titleVi = "Nghỉ", isRestDay = true),
            ProgramDaySeed(
                dayOfWeek = 4,
                titleVi = "Chân",
                exercises = listOf(
                    ProgramExerciseSeed(SeedExerciseNames.SQUAT, 4, 6, 8),
                    ProgramExerciseSeed(SeedExerciseNames.LEG_PRESS, 3, 10, 12),
                    ProgramExerciseSeed(SeedExerciseNames.LUNGE, 3, 10, 12),
                ),
            ),
            ProgramDaySeed(
                dayOfWeek = 5,
                titleVi = "Toàn thân",
                exercises = listOf(
                    ProgramExerciseSeed(SeedExerciseNames.DEADLIFT, 3, 5, 6),
                    ProgramExerciseSeed(SeedExerciseNames.BENCH_PRESS, 3, 8, 10),
                    ProgramExerciseSeed(SeedExerciseNames.BENT_OVER_ROW, 3, 8, 10),
                    ProgramExerciseSeed(SeedExerciseNames.CRUNCH, 3, 15, 20),
                ),
            ),
            ProgramDaySeed(dayOfWeek = 6, titleVi = "Nghỉ", isRestDay = true),
            ProgramDaySeed(dayOfWeek = 7, titleVi = "Nghỉ", isRestDay = true),
        ),
        // Program 2: Giảm mỡ 30 ngày tại nhà — 5 sessions/week, no equipment (see doc comment above).
        listOf(
            ProgramDaySeed(
                dayOfWeek = 1,
                titleVi = "Toàn thân nhẹ",
                // Hand-authored superset (Gate 47) — a bodyweight circuit pairing (upper push +
                // core), deliberately left for this one session rather than every day sharing this
                // pair, so the seed data shows a real straight-vs-superset contrast within the
                // same program.
                exercises = listOf(
                    ProgramExerciseSeed(SeedExerciseNames.PUSHUP, 3, 8, 12, supersetGroup = "A"),
                    ProgramExerciseSeed(SeedExerciseNames.CRUNCH, 3, 15, 20, supersetGroup = "A"),
                ),
            ),
            ProgramDaySeed(
                dayOfWeek = 2,
                titleVi = "Toàn thân nhẹ",
                exercises = listOf(
                    ProgramExerciseSeed(SeedExerciseNames.PUSHUP, 3, 8, 12),
                    ProgramExerciseSeed(SeedExerciseNames.CRUNCH, 3, 15, 20),
                ),
            ),
            ProgramDaySeed(dayOfWeek = 3, titleVi = "Nghỉ", isRestDay = true),
            ProgramDaySeed(
                dayOfWeek = 4,
                titleVi = "Tăng cường",
                exercises = listOf(
                    ProgramExerciseSeed(SeedExerciseNames.PUSHUP, 4, 10, 15),
                    ProgramExerciseSeed(SeedExerciseNames.CRUNCH, 4, 20, 25),
                ),
            ),
            ProgramDaySeed(
                dayOfWeek = 5,
                titleVi = "Tăng cường",
                exercises = listOf(
                    ProgramExerciseSeed(SeedExerciseNames.PUSHUP, 4, 10, 15),
                    ProgramExerciseSeed(SeedExerciseNames.CRUNCH, 4, 20, 25),
                ),
            ),
            ProgramDaySeed(
                dayOfWeek = 6,
                titleVi = "Toàn thân nhẹ",
                exercises = listOf(
                    ProgramExerciseSeed(SeedExerciseNames.PUSHUP, 3, 8, 12),
                    ProgramExerciseSeed(SeedExerciseNames.CRUNCH, 3, 15, 20),
                ),
            ),
            ProgramDaySeed(dayOfWeek = 7, titleVi = "Nghỉ", isRestDay = true),
        ),
        // Program 3: Sức mạnh cơ bản 5×5 — 3 sessions/week, classic A/B alternation (StrongLifts-style):
        // squat every session, alternating bench/row (A) with overhead press/deadlift (B). Deadlift
        // is 1×5, not 5×5 — matches the well-known real-world convention for this program style.
        listOf(
            ProgramDaySeed(
                dayOfWeek = 1,
                titleVi = "Buổi A",
                exercises = listOf(
                    ProgramExerciseSeed(SeedExerciseNames.SQUAT, 5, 5, 5),
                    ProgramExerciseSeed(SeedExerciseNames.BENCH_PRESS, 5, 5, 5),
                    ProgramExerciseSeed(SeedExerciseNames.BENT_OVER_ROW, 5, 5, 5),
                ),
            ),
            ProgramDaySeed(dayOfWeek = 2, titleVi = "Nghỉ", isRestDay = true),
            ProgramDaySeed(
                dayOfWeek = 3,
                titleVi = "Buổi B",
                exercises = listOf(
                    ProgramExerciseSeed(SeedExerciseNames.SQUAT, 5, 5, 5),
                    ProgramExerciseSeed(SeedExerciseNames.SHOULDER_PRESS, 5, 5, 5),
                    ProgramExerciseSeed(SeedExerciseNames.DEADLIFT, 1, 5, 5),
                ),
            ),
            ProgramDaySeed(dayOfWeek = 4, titleVi = "Nghỉ", isRestDay = true),
            ProgramDaySeed(
                dayOfWeek = 5,
                titleVi = "Buổi A",
                exercises = listOf(
                    ProgramExerciseSeed(SeedExerciseNames.SQUAT, 5, 5, 5),
                    ProgramExerciseSeed(SeedExerciseNames.BENCH_PRESS, 5, 5, 5),
                    ProgramExerciseSeed(SeedExerciseNames.BENT_OVER_ROW, 5, 5, 5),
                ),
            ),
            ProgramDaySeed(dayOfWeek = 6, titleVi = "Nghỉ", isRestDay = true),
            ProgramDaySeed(dayOfWeek = 7, titleVi = "Nghỉ", isRestDay = true),
        ),
    )
}
