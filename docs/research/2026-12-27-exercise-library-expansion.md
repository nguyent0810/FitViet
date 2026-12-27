# Mở rộng thư viện bài tập (R2, 2026-12-27)

Nhánh `r2-library-expansion`. Thư viện từ 295 lên **973 bài tập**: 373 bài gốc (base: bài đứng riêng hoặc
bài đầu họ biến thể) + 600 biến thể trong 159 họ. Mỗi bài có mẫu chuyển động, dụng cụ cụ thể, tư thế,
cơ chính/phụ, hướng dẫn hai ngôn ngữ theo một khuôn.

> Cập nhật (sửa sau khi gộp, §9): 975 bài (thêm Deadlift tạ ấm, Hít đất bả vai), 45 bài đổi tên có kiểm
> soát, các mục trong §7 về tên cử tạ, đẩy vai ngồi, Air Bike, nhãn cơ, deadlift và alias đã xử lý.

## 1. Nguồn và giấy phép

- **free-exercise-db** (github.com/yuhonas/free-exercise-db, Unlicense, dựa trên wrkout/exercises.json),
  897 mục, **chỉ dùng phần văn bản** (danh sách bài, phân loại, nhóm cơ) để quyết định bài nào có trong
  thư viện. Không dùng ảnh (bản quyền không rõ). Câu chữ của bộ dữ liệu không được chép: tên được làm sạch,
  nhóm cơ/cơ chế/độ khó/dụng cụ được sửa, mọi hướng dẫn tiếng Việt và tiếng Anh được viết lại.
- Tên fedb gốc (khi khác tên mới) được giữ làm alias tiếng Anh để khớp khi nhập từ Hevy/Strong.
- Ghi công: màn Ghi công › "Dữ liệu bài tập", `licenses/exercise-data/UNLICENSE-free-exercise-db.txt`,
  trường `about` trong `assets/exercises/catalog.json`.
- 284 bài là bài phổ biến mà fedb và thư viện cũ đều thiếu (máy, cáp, TRX, vòng treo, landmine, trap bar,
  tạ ấm, dây kháng lực, bodyweight…), FitViet tự viết (`source: fitviet`).

## 2. Phân loại (domain/ExerciseTaxonomy.kt)

Giữ nguyên `MuscleGroup` 12 nhóm và nhãn cơ tiếng Việt cũ, thêm 3 nhãn: **Mông bên** (cơ dạng hông /
mông nhỡ, lên bản đồ cơ ở vùng Mông), **Cơ gập hông** (vùng Đùi trước), **Cổ** (vùng Cầu vai). Ánh xạ
17 cơ fedb: chest→Ngực, shoulders→Vai trước/giữa/sau theo bài, traps→Cầu vai, lats→Xô, middle back→Lưng
giữa, lower back→Lưng dưới, biceps→Tay trước, triceps→Tay sau, forearms→Cẳng tay, abdominals→Bụng hoặc
Bụng chéo, glutes→Mông, abductors→Mông bên, adductors→Háng, quadriceps→Đùi trước, hamstrings→Đùi sau,
calves→Bắp chân, neck→Cổ.

Trục mới:
- **MovementPattern** (24): SQUAT, HINGE, LUNGE, HORIZONTAL_PUSH, VERTICAL_PUSH, HORIZONTAL_PULL,
  VERTICAL_PULL, CARRY, CORE_ANTI_EXTENSION, CORE_ANTI_ROTATION, CORE_LATERAL, CORE_FLEXION, CORE_ROTATION,
  ARM_CURL, ARM_EXTENSION, GRIP, CHEST_FLY, SHOULDER_ISOLATION, LEG_ISOLATION, CALF, PLYOMETRIC, OLYMPIC,
  CARDIO, MOBILITY. So với danh sách yêu cầu: tách "isolation-arm" thành ARM_CURL / ARM_EXTENSION, thêm
  CORE_LATERAL (plank nghiêng, nghiêng người), GRIP (cổ tay, sức nắm) và CHEST_FLY (bay ngực) vì đó là
  chuyển động khác hẳn nhau với hệ thống animation.
- **EquipmentType** (43, không có "other"): BODYWEIGHT, BARBELL, EZ_BAR, TRAP_BAR, DUMBBELL, KETTLEBELL,
  PLATE, CABLE, MACHINE (máy cụ thể ghi trong text tiếng Việt), SMITH_MACHINE, BAND, MEDICINE_BALL,
  STABILITY_BALL, BOSU_BALL, FOAM_ROLLER, BENCH, BOX, RACK, PULL_UP_BAR, DIP_BARS, RINGS, SUSPENSION,
  LANDMINE, SLED, BATTLE_ROPE, CLIMBING_ROPE, JUMP_ROPE, AB_WHEEL, TREADMILL, STATIONARY_BIKE, ROWER,
  ELLIPTICAL, STAIR_CLIMBER, SANDBAG, STRONGMAN_IMPLEMENT, STRAP, STICK, HYPER_BENCH, GHD, WRIST_ROLLER,
  WEIGHT_BELT, CHAINS, LOW_BAR. Danh sách có thứ tự: dụng cụ mang tải trước, phụ trợ (ghế, giá đỡ) sau.
  137 mục fedb "other" đều được gán dụng cụ cụ thể.
- **Laterality** (BILATERAL / UNILATERAL / ALTERNATING), **BodyPosition** (STANDING, BENT_OVER, SEATED,
  SUPINE, PRONE, SIDE_LYING, KNEELING, HALF_KNEELING, QUADRUPED, PLANK, HANGING, SUPPORT, INVERTED,
  LUNGE_STANCE), **GripType / GripWidth / StanceWidth**, `inclineDeg` — các tham số animation.
- `movementType` (COMPOUND/ISOLATION) và `difficultyCode` giữ nguyên làm trục cơ chế và độ khó.

## 3. Mô hình biến thể và schema v30

Chọn **`familyKey` + nhãn chip**, không dùng `parentId`: `familyKey` = `catalogKey` (slug ổn định) của bài
gốc; bài gốc có `familyKey` bằng chính key của nó. Lý do: id của bài seed do Room cấp lúc chèn nên khác
nhau giữa máy, còn khoá chuỗi không cần chèn hai lượt rồi sửa id; về sau đồng bộ cũng không phụ thuộc
id cục bộ. Lịch sử tập vẫn theo từng bài cụ thể (mỗi biến thể là một hàng đầy đủ).

`MIGRATION_29_30` chỉ thêm cột cho `exercises`: `catalogKey`, `movementPattern`, `laterality`,
`equipmentCodes`, `bodyPosition`, `gripType`, `gripWidth`, `stanceWidth`, `inclineDeg`, `familyKey`,
`variantLabelVi`, `variantLabelEn`, `instructionsEn`, `aliases`, `planEligible` + index `familyKey`.
Id cũ giữ nguyên. Nội dung danh mục cho hàng seed cũ do seeder điền (`refreshCatalogRows`, khớp theo
`catalogKey` rồi `nameVi`), tạm bỏ trigger updatedAt nên **không tính là chỉnh sửa** (đã kiểm tra trên
MuMu: nâng từ bản master v29 lên v30, 295 hàng cũ giữ nguyên id, uuid, updatedAt; cả 973 hàng có taxonomy).

## 4. Lưu trữ seed

- 295 bài cũ vẫn ở Kotlin (`SeedData`, hằng `SeedExerciseNames` được generator, giáo án, cây kỹ năng
  dùng). Taxonomy + hướng dẫn mới của chúng nằm trong phần `overlay` của `assets/exercises/catalog.json`.
- 678 bài mới nằm trong phần `exercises` của cùng file (2,0 MB JSON, không thêm Kotlin).
- Đo trên MuMu: lần mở đầu sau khi cài mới **876 ms** (đọc + parse JSON + chèn 973 bài + giáo án, món ăn),
  nâng cấp từ v29 **734 ms**, các lần sau bỏ qua (≈100 ms kiểm tra stamp). Chạy nền (`databaseReady`).
- Công cụ: `tools/exercise-library/` (SPEC.md cho người viết nội dung, validate.py, build_catalog.py,
  fixes.json = chỉnh tay sau khi gộp: tách các họ quá lớn như đẩy ngực/squat/kéo xà).

## 5. Gộp và lọc trùng

fedb 897 mục: **277 trùng với bài có sẵn** (bài cũ thắng, tên fedb thành alias), **393 thành bài mới**,
**35 gộp** vào một bài mới khác (trùng nội bộ fedb), **192 bỏ** (danh sách ở mục 8). Lỗi dữ liệu đã sửa:
trùng tên gốc (squat/press), force sai ở bài giãn cơ (bỏ trường force), Mông bị gán thiếu (hip thrust,
cầu mông, đá chân, dạng hông → Mông/Mông bên chính), equipment "other", cơ vừa chính vừa phụ (test chặn),
hướng dẫn tiếng Anh sai chính tả/chung chung (viết lại), không có câu nào về calo hay y khoa (test chặn).

Hướng dẫn: khuôn **Tư thế bắt đầu / các bước / Hơi thở / Lỗi thường gặp** cho cả 973 bài (295 bài cũ được
sắp lại theo khuôn, giữ nguyên ý), bản tiếng Anh cùng nội dung (`instructionsEn`, hiện khi giao diện
tiếng Anh).

## 6. Số liệu

Tổng 973 = 295 cũ + 394 từ fedb + 284 FitViet tự thêm. 373 bài gốc, 600 biến thể, 159 họ.
Mức độ: xem bảng. `planEligible`: 295 bài cũ vẫn dùng cho giáo án tự sinh; trong 678 bài mới chỉ 8 bài được bật (bật nhảy lên bục, đẩy landmine một tay
và 6 bài khởi động/giãn cơ động), còn lại chỉ ở thư viện.

Theo mẫu chuyển động:

| Mẫu | Số bài |
|---|---:|
| MOBILITY | 101 |
| HINGE | 76 |
| SHOULDER_ISOLATION | 67 |
| HORIZONTAL_PUSH | 62 |
| VERTICAL_PULL | 52 |
| VERTICAL_PUSH | 51 |
| ARM_CURL | 50 |
| HORIZONTAL_PULL | 48 |
| OLYMPIC | 46 |
| SQUAT | 45 |
| LUNGE | 44 |
| CORE_FLEXION | 44 |
| ARM_EXTENSION | 41 |
| CARDIO | 41 |
| LEG_ISOLATION | 40 |
| PLYOMETRIC | 36 |
| CORE_ANTI_EXTENSION | 22 |
| GRIP | 20 |
| CHEST_FLY | 18 |
| CORE_LATERAL | 18 |
| CALF | 15 |
| CORE_ROTATION | 14 |
| CARRY | 13 |
| CORE_ANTI_ROTATION | 9 |

Theo nhóm cơ (MuscleGroup):

| Nhóm | Số bài |
|---|---:|
| LEGS | 160 |
| BACK | 117 |
| ABS | 105 |
| STRETCHING | 101 |
| DELTOIDS | 96 |
| FUNCTIONAL | 84 |
| CHEST | 83 |
| TRICEPS | 60 |
| GLUTEUS | 55 |
| BICEPS | 50 |
| CARDIO | 42 |
| FOREARM | 20 |

Theo cơ chính:

| Cơ chính | Số bài |
|---|---:|
| Đùi trước | 161 |
| Ngực | 89 |
| Mông | 74 |
| Xô | 73 |
| Bụng | 73 |
| Vai trước | 63 |
| Tay sau | 61 |
| Tay trước | 51 |
| Đùi sau | 47 |
| Bụng chéo | 44 |
| Lưng giữa | 40 |
| Bắp chân | 32 |
| Cẳng tay | 26 |
| Vai sau | 23 |
| Lưng dưới | 21 |
| Vai giữa | 20 |
| Mông bên | 18 |
| Cầu vai | 17 |
| Háng | 16 |
| Vai | 13 |
| Cơ gập hông | 6 |
| Toàn thân | 3 |
| Cổ | 2 |

Theo dụng cụ chính:

| Dụng cụ | Số bài |
|---|---:|
| BODYWEIGHT | 230 |
| DUMBBELL | 142 |
| BARBELL | 121 |
| CABLE | 92 |
| MACHINE | 56 |
| KETTLEBELL | 51 |
| BAND | 45 |
| PULL_UP_BAR | 37 |
| SMITH_MACHINE | 21 |
| BENCH | 17 |
| MEDICINE_BALL | 13 |
| SUSPENSION | 13 |
| FOAM_ROLLER | 13 |
| PLATE | 11 |
| BOX | 10 |
| EZ_BAR | 10 |
| STABILITY_BALL | 9 |
| DIP_BARS | 8 |
| LANDMINE | 8 |
| STRONGMAN_IMPLEMENT | 7 |
| SLED | 6 |
| STRAP | 6 |
| RINGS | 6 |
| HYPER_BENCH | 5 |
| SANDBAG | 4 |
| TREADMILL | 4 |
| TRAP_BAR | 4 |
| STATIONARY_BIKE | 3 |
| JUMP_ROPE | 3 |
| BATTLE_ROPE | 3 |
| STAIR_CLIMBER | 2 |
| STICK | 2 |
| AB_WHEEL | 2 |
| LOW_BAR | 2 |
| GHD | 2 |
| WRIST_ROLLER | 1 |
| ELLIPTICAL | 1 |
| ROWER | 1 |
| CLIMBING_ROPE | 1 |
| WEIGHT_BELT | 1 |

Theo độ khó:

| Mức | Số bài |
|---|---:|
| BEGINNER | 547 |
| INTERMEDIATE | 337 |
| ADVANCED | 89 |

Kiểm tra chất lượng: validator cho từng phần nội dung (schema, nhãn cơ, tổng % = 100, khuôn hướng dẫn, từ
cấm), build_catalog.py kiểm tra trùng tên/khoá toàn cục, họ biến thể, nhãn chip, alias đè tên bài khác;
`ExerciseCatalogTest` kiểm tra lại trong JVM. Đọc tay 50 bài ngẫu nhiên (seed 2027) cả tên, phân loại, cơ và
hướng dẫn: không có lỗi chặn; vài điểm nhỏ (rack chin ghi tư thế HANGING dù chân tì ghế; một số bài
holds dùng nhãn "Vai" chung) để lại.

## 7. Chưa chắc chắn / việc tiếp theo

- ~~Tên cử tạ (clean/snatch bị đảo)~~ — đã sửa bằng đổi tên có kiểm soát, xem §9.
- ~~`seated-barbell-military-press` là đẩy sau gáy~~ — nay là đẩy trước mặt trên ghế không tựa, §9.
- ~~"Air Bike" khớp bài gập bụng~~ — "Air Bike" là tên tiếng Anh của xe đạp gió, §9.
- ~~Thiếu nhãn cơ chày trước / răng cưa trước / chóp xoay~~ — đã thêm, §9.
- Bơi, đạp xe ngoài trời, chạy ngoài trời dùng BODYWEIGHT (không có loại dụng cụ "hồ bơi/xe đạp").
- ~~Deadlift để Lưng dưới chính~~ — nay Mông chính, nhóm vẫn BACK, §9. Một số họ vẫn có thành viên khác
  nhóm cơ (ví dụ sumo deadlift ở LEGS).
- ~~Alias "Kettlebell Deadlift" ở bản sumo~~ — đã có Deadlift tạ ấm kiểu thường, §9.
- Ảnh minh hoạ: các bài mới dùng `ExercisePlaceholder` cho tới khi hệ thống animation theo mẫu chuyển động
  (nhánh khác) dùng `movementPattern` + tham số tư thế.

## 8. Danh sách bỏ (192 mục fedb)

| Tên fedb | Loại | Lý do |
|---|---|---|
| 3/4 Sit-Up | strength | Partial-range clone of existing Sit-Up; adds nothing distinct |
| Adductor/Groin | stretching | partner-assisted PNF stretch; needs a trained partner, not suitable for solo app users |
| Alternate Leg Diagonal Bound | plyometrics | Near-duplicate of Lateral Bound (kept as Skater Jump); diagonal variant adds little |
| Alternating Cable Shoulder Press | strength | Alternating-arm version of the existing standing Cable Shoulder Press; near-duplicate |
| Alternating Deltoid Raise | strength | Just front raises and lateral raises interleaved rep by rep; both exist, adds nothing |
| Alternating Kettlebell Row | strength | near-duplicate: two-arm kettlebell row and dumbbell rows already cover the alternating version |
| Anti-Gravity Press | strength | Obscure prone 'reverse-curl then press forward' drill; overlaps the kept prone incline raise |
| Aqua Jogging | cardio | Pool rehab activity (deep-water running); niche for a gym/home app |
| Atlas Stone Trainer | strongman | Specialty stone-trainer bar almost no gym has; atlas-stones already exists |
| Balance Board | strength | Balance-board standing drill: niche proprioception tool, not a strength exercise |
| Barbell Curls Lying Against An Incline | strength | Unclear/awkward: barbell curl lying back on an incline bench; bar path conflicts with the bench, incline dumbbell curl covers it |
| Barbell Guillotine Bench Press | strength | unsafe: lowering a loaded barbell to the neck (guillotine press) |
| Barbell Rollout from Bench | strength | Obscure bench-kneeling barbell rollout; covered by ab wheel and barbell rollout |
| Bear Crawl Sled Drags | strongman | Niche harness crawl drill; sled drags and bear crawls are covered separately |
| Behind Head Chest Stretch | stretching | partner-assisted PNF stretch; needs a trained partner, not suitable for solo app users |
| Bench Press with Chains | powerlifting | Accommodating-resistance clone (chains) of the barbell bench press |
| Bent Press | strength | Bent press: expert old-time lift with high shoulder/spine risk for unsupervised users |
| Board Press | powerlifting | Needs custom wooden boards held by a partner; pin press covers partial-range bench work |
| Bodyweight Flyes | strength | rolling two loaded EZ bars from a plank: unstable setup with high shoulder strain; fly pattern already covered |
| Bodyweight Mid Row | strength | unclear/obscure: legs hooked over a pull-up bar while rowing; inverted and suspension rows cover it |
| Bosu Ball Cable Crunch With Side Bends | strength | Obscure Bosu + dual-cable combo; covered by cable crunch and side bends |
| Bottoms Up | strength | Near-duplicate of reverse crunch / bent-knee hip raise |
| Box Skip | plyometrics | Track drill needing several boxes spaced 2.5 m apart; obscure and impractical |
| Box Squat with Bands | powerlifting | Accommodating-resistance clone of box squat (bands) |
| Box Squat with Chains | strength | Accommodating-resistance clone of box squat (chains) |
| Brachialis-SMR | stretching | foam rolling the brachialis is rarely used and awkward to load; adds little to the library |
| Bradford/Rocky Presses | strength | Bradford press passes the bar behind the neck every rep; unsafe for unsupervised users |
| Cable Deadlifts | strength | Awkward two-tower cable setup that duplicates trap-bar/dumbbell deadlift; rarely used |
| Cable Incline Pushdown | strength | obscure lying cable pullover on an incline bench; straight-arm pulldown covers the movement |
| Cable Incline Triceps Extension | strength | Ambiguous setup; near-duplicate of kneeling/standing overhead cable extensions |
| Cable Iron Cross | strength | unclear description (pull arms 'to the sides' from a T); near-duplicate of cable crossover |
| Cable Judo Flip | strength | Novelty cable 'judo flip'; covered by cable woodchop and low-to-high chop |
| Cable Russian Twists | strength | Obscure ball-bridge cable twist set-up; covered by Russian twist and cable rotations |
| Cable Seated Lateral Raise | strength | Seated bent-over cable rear raise needing a partner to hand the handles; near-duplicate of kept cable rear-delt raises |
| Calf Raise On A Dumbbell | strength | Standing on a rolling dumbbell handle is an ankle-sprain risk for unsupervised users |
| Car Deadlift | strongman | Car deadlift frame is an inaccessible competition implement |
| Chain Handle Extension | powerlifting | Chains-on-handles powerlifting oddity; lying extension variants cover it |
| Chain Press | powerlifting | chains hung on cable handles: obscure accommodating-resistance clone of the dumbbell bench press |
| Chair Leg Extended Stretch | stretching | unclear seated leg lift-and-abduct sequence; hamstring and adductor stretches kept cover it |
| Chair Upper Body Stretch | stretching | near-duplicate of Standing Biceps Stretch (arms behind, chest opens) done on a chair |
| Chest Push from 3 point stance | plyometrics | Football-specific 3-point-stance throw drill; covered by Medicine Ball Chest Pass |
| Chest Push with Run Release | plyometrics | Sport-specific chest pass + sprint drill; covered by Medicine Ball Chest Pass and Sprints |
| Circus Bell | strongman | Circus dumbbell is an inaccessible competition implement |
| Close-Grip EZ-Bar Curl with Band | strength | Band accommodating-resistance clone of the existing close-grip EZ-bar curl |
| Close-Grip Push-Up off of a Dumbbell | strength | Near-duplicate of close-grip/diamond push-up; balancing on an upright dumbbell adds wrist risk |
| Conan's Wheel | strongman | Conan's wheel is an inaccessible competition implement |
| Crunch - Legs On Exercise Ball | strength | Near-duplicate of crunch / tuck crunch (feet on ball adds nothing) |
| Deadlift with Bands | powerlifting | accommodating-resistance clone of barbell deadlift (bands) |
| Deadlift with Chains | powerlifting | accommodating-resistance clone of barbell deadlift (chains) |
| Decline Close-Grip Bench To Skull Crusher | strength | Combo of close-grip bench and skull crusher, both kept separately; adds nothing distinct |
| Double Kettlebell Jerk | strength | Double kettlebell split jerk; near-duplicate of the kept Double Kettlebell Jerk |
| Double Leg Butt Kick | plyometrics | Obscure track drill; near-duplicate of Tuck Jump |
| Downward Facing Balance | strength | Unclear prone stability-ball balance hold; adds nothing over existing plank/ball work |
| Dumbbell Lying Pronation | strength | Mislabeled: text describes prone shoulder external rotation, not forearm pronation; unclear entry (forearm rotation added as fitviet original) |
| Dumbbell Lying Supination | strength | Mislabeled: text describes side-lying shoulder external rotation, not forearm supination; unclear entry |
| Flexor Incline Dumbbell Curls | strength | Near-duplicate of the existing incline dumbbell curl (only an offset-grip/wrist cue) |
| Floor Press with Chains | powerlifting | Accommodating-resistance clone (chains) of the barbell floor press, which is kept |
| Forward Drag with Press | strongman | Niche sled-strap combo drill; sled drag and press are covered separately |
| Frankenstein Squat | olympic weightlifting | Niche hands-free front-rack balance drill with bar-roll risk; front squat covers it |
| Front Barbell Squat To A Bench | strength | Front squat to a bench adds little over front squat + box squat (near-duplicate) |
| Front Raise And Pullover | strength | obscure 180-degree front raise + pullover hybrid; near-duplicate of the pullover family |
| Full Range-Of-Motion Lat Pulldown | strength | near-duplicate: crossed dual-cable pulldown adds nothing over existing lat pulldown variants |
| Gorilla Chin/Crunch | strength | Niche chin-up + knee-tuck combo; both parts exist separately |
| Hanging Bar Good Morning | powerlifting | Needs bar suspended from chains/straps; near-duplicate of good morning off pins |
| Heavy Bag Thrust | plyometrics | Needs a hanging heavy bag; obscure rotational push drill |
| Hug A Ball | stretching | ball-supported deep squat; near-duplicate of existing deep-squat-hold with an unstable support |
| Hyperextensions With No Hyperextension Bench | strength | partner-dependent (someone must hold the legs); bench and ball back extensions exist |
| Incline Dumbbell Flyes - With A Twist | strength | near-duplicate of incline dumbbell flyes (only adds a wrist twist) |
| Incline Push-Up Depth Jump | plyometrics | Needs special step setup; near-duplicate of Depth Push-Up (kept from Drop Push) |
| Incline Push-Up Reverse Grip | strength | underhand incline push-up on a Smith bar: odd wrist position, adds nothing over incline push-up |
| Incline Push-Up Wide | strength | near-duplicate: wide hands on an incline push-up adds nothing over incline/wide push-ups |
| Iron Cross | strength | fedb entry has no instructions; movement unclear (junk) |
| Isometric Wipers | strength | near-duplicate of the existing archer push-up (side-to-side weight shift) |
| Keg Load | strongman | Kegs are rare; sandbag-load already covers loading to a platform |
| Kettlebell Arnold Press | strength | One-arm kettlebell Arnold press; obscure implement swap of the existing Arnold press, adds little |
| Kettlebell Halo with Overhead Extension | strength | Halo + overhead triceps extension hybrid; near-duplicate of the kept Kettlebell Halo |
| Kettlebell Pass Between The Legs | strength | Near-duplicate of Kettlebell Figure 8 (kept) |
| Kickboard Swimming | cardio | Pool kick-set drill; niche technique drill, swimming strokes are kept instead |
| Kneeling Arm Drill | plyometrics | Sprint arm-mechanics technique drill, not a training exercise for app users |
| Kneeling Jump Squat | olympic weightlifting | Loaded barbell kneel-to-jump drill is risky unsupervised; squat jumps cover power |
| Leg Lift | strength | Standing bodyweight knee flexion with negligible load; covered by band/ball/sliding leg curls |
| Leverage Deadlift | strength | Lever deadlift machine is uncommon and fedb text incomplete; trap bar deadlift covers the movement |
| Linear 3-Part Start Technique | plyometrics | Sprint start technique drill; unclear for unsupervised app users |
| Linear Acceleration Wall Drill | plyometrics | Sprint acceleration technique drill; obscure for app users |
| London Bridges | strength | obscure and fall-prone: standing on a locked Smith bar and lowering hand over hand on a rope |
| Lunge Sprint | strength | Explosive jumping lunge under a Smith bar: unsafe for unsupervised users |
| Lying Bent Leg Groin | stretching | partner-assisted PNF stretch; needs a trained partner, not suitable for solo app users |
| Lying Close-Grip Barbell Triceps Press To Chin | strength | Near-duplicate of EZ-bar skullcrusher (only the touch point differs) |
| Lying Crossover | stretching | partner-assisted PNF stretch; needs a trained partner, not suitable for solo app users |
| Lying Face Down Plate Neck Resistance | strength | unsafe without coaching: plate-loaded neck extension lying face down |
| Lying Face Up Plate Neck Resistance | strength | unsafe without coaching: plate-loaded neck flexion lying face up |
| Lying Glute | stretching | partner-assisted PNF stretch; needs a trained partner, not suitable for solo app users |
| Lying Hamstring | stretching | partner-assisted PNF stretch; needs a trained partner, not suitable for solo app users |
| Lying High Bench Barbell Curl | strength | Near-duplicate of the existing spider curl on a flat high bench; needs an unusually tall bench |
| Lying Machine Squat | strength | Obscure lying squat machine; pendulum/hack/belt squat cover the movement |
| Lying Prone Quadriceps | stretching | partner-assisted PNF stretch; needs a trained partner, not suitable for solo app users |
| Medicine Ball Full Twist | plyometrics | Partner-only medicine ball drill |
| Mixed Grip Chin | strength | near-duplicate: mixed-grip pull-up adds nothing over the pull-up/chin-up family |
| Moving Claw Series | plyometrics | Vague sprint-form drill; cannot be described as a distinct exercise |
| Neck Press | strength | unsafe: barbell lowered onto the neck (same as guillotine press) |
| Neck-SMR | stretching | rolling-pin pressure on the neck next to the cervical spine; unsafe/unsuitable unsupervised |
| One Arm Chin-Up | strength | elite skill progression (towel-assisted one-arm chin-up); pull-up progressions are out of scope |
| One Arm Floor Press | strength | One-arm barbell floor press needs a partner hand-off and is unwieldy; dumbbell floor press exists |
| One Arm Supinated Dumbbell Triceps Extension | strength | Grip near-duplicate of the one-arm lying dumbbell extension (kept from the pronated version) |
| One Half Locust | stretching | yoga half-locust; quad part covered by prone quad stretch, combined back arch adds strain |
| One-Arm Kettlebell Clean and Jerk | strength | Kettlebell clean + jerk combo (long cycle); covered by the kept kettlebell clean and jerk entries |
| One-Arm Kettlebell Para Press | strength | Kettlebell 'para press' differs from the kept single-arm kettlebell press only by elbow flare; near-duplicate |
| One-Arm Kettlebell Split Jerk | strength | One-arm kettlebell split jerk; near-duplicate of the kept Single-Arm Kettlebell Jerk |
| One-Arm Kettlebell Split Snatch | strength | One-arm kettlebell split snatch; obscure, high-skill near-duplicate of the kept kettlebell snatch |
| One-Arm Open Palm Kettlebell Clean | strength | Kettlebell flip-and-throw juggling drill; unsafe unsupervised and obscure |
| Open Palm Kettlebell Clean | strength | Kettlebell flip/release-and-catch drill; unsafe unsupervised and obscure |
| Overhead Lat | stretching | partner-assisted PNF stretch; needs a trained partner, not suitable for solo app users |
| Overhead Triceps | stretching | partner-assisted PNF stretch; needs a trained partner, not suitable for solo app users |
| Peroneals Stretch | stretching | obscure strap ankle-inversion stretch; narrow use, ankle mobility covered by kept drills |
| Plyo Kettlebell Pushups | strength | unsafe: explosive push-up switching hands over a kettlebell handle (wrist/roll risk) |
| Posterior Tibialis Stretch | stretching | obscure strap ankle-eversion stretch; narrow use, ankle mobility covered by kept drills |
| Power Partials | strength | 'Power partials' text describes an ordinary dumbbell lateral raise; duplicate of existing lateral-raise |
| Power Stairs | strongman | Power stairs implement is an inaccessible competition implement |
| Press Sit-Up | strength | Barbell press during decline sit-up: awkward and risky; Otis-Up (plate) kept instead |
| Prone Manual Hamstring | strength | Partner-only manual resistance drill |
| Push Press - Behind the Neck | olympic weightlifting | Loaded behind-the-neck press is a shoulder risk for unsupervised users; push press exists |
| Pushups (Close and Wide Hand Positions) | strength | combo entry: close-grip half is authored by the triceps slice (close-grip-push-up), wide half duplicates existing push-up-wide |
| Pyramid | stretching | obscure stability-ball drape position; child's pose and knees-to-chest cover it |
| Quick Leap | plyometrics | Box jump followed by a jump down off the box; near-duplicate of Box Jump with higher landing risk |
| Rack Delivery | olympic weightlifting | Niche rack-delivery technique drill; adds little over hang clean |
| Rack Pull with Bands | powerlifting | accommodating-resistance clone of rack pulls (bands) |
| Return Push from Stance | plyometrics | Partner-only catch-and-throw drill |
| Reverse Band Bench Press | powerlifting | Reverse-band clone of the barbell bench press |
| Reverse Band Box Squat | powerlifting | Accommodating-resistance clone (reverse band box squat) |
| Reverse Band Deadlift | powerlifting | accommodating-resistance clone of barbell deadlift (reverse bands) |
| Reverse Band Power Squat | powerlifting | Accommodating-resistance clone (reverse band squat) |
| Reverse Band Sumo Deadlift | powerlifting | Accommodating-resistance clone (reverse band) of sumo deadlift |
| Reverse Flyes With External Rotation | strength | Incline reverse fly with a wrist turn; near-duplicate of existing reverse-flyes |
| Rickshaw Deadlift | strongman | Rickshaw frame is rare; deadlift family covers the lift |
| Rocking Standing Calf Raise | strength | Heel-to-toe rocking with a loaded barbell on the back: balance risk, near-duplicate of barbell calf raise |
| Rocky Pull-Ups/Pulldowns | strength | unsafe: alternates behind-the-neck pull-ups/pulldowns |
| Round The World Shoulder Stretch | stretching | near-duplicate of Standing Biceps Stretch and existing stick shoulder drills |
| Rowing, On Water | cardio | Boat sport (rowing/kayaking on water); outside the app's gym/home scope |
| Seated Barbell Twist | strength | Momentum twist with bar behind neck; low value, spine-unfriendly |
| Seated Bent-Over One-Arm Dumbbell Triceps Extension | strength | Near-duplicate: seated one-arm kickback is covered by one-arm and seated kickbacks |
| Seated Biceps | stretching | partner-assisted PNF stretch; needs a trained partner, not suitable for solo app users |
| Seated Dumbbell Inner Biceps Curl | strength | Near-duplicate: seated version of the outward (inner-biceps) dumbbell curl kept from #784 |
| Seated Front Deltoid | stretching | partner-assisted PNF stretch; needs a trained partner, not suitable for solo app users |
| Seated Glute | stretching | partner-assisted PNF stretch; needs a trained partner, not suitable for solo app users |
| Seated Hamstring | stretching | partner-assisted PNF stretch; needs a trained partner, not suitable for solo app users |
| Seated Head Harness Neck Resistance | strength | unsafe without coaching: head-harness neck resistance |
| Seated One-Arm Dumbbell Palms-Down Wrist Curl | strength | Near-duplicate: one-arm version of the existing seated dumbbell palms-down wrist curl |
| Seated One-Arm Dumbbell Palms-Up Wrist Curl | strength | Near-duplicate: one-arm version of the existing seated dumbbell palms-up wrist curl |
| Shoulder Raise | stretching | unweighted shrug up/down; near-duplicate of shoulder rolls, adds nothing |
| Side Hop-Sprint | plyometrics | Near-duplicate of Lateral Cone Hops plus a sprint; adds little |
| Side Wrist Pull | stretching | near-duplicate of existing cross-body shoulder stretch and upper back stretch |
| Single Leg Butt Kick | plyometrics | Obscure single-leg butt-kick hop drill |
| Single-Cone Sprint Drill | plyometrics | Obscure sprint footwork drill |
| Single-Leg High Box Squat | strength | Unclear setup (box in rack plus band); duplicates single-leg step-up / box pistol |
| Single-Leg Stride Jump | plyometrics | Near-duplicate of Single-Leg Box Push-Off (only the facing direction differs) |
| Sit Squats | stretching | partial-range bodyweight squat warm-up; adds nothing over existing bodyweight-squat |
| Skating | cardio | Recreational roller skating; ambiguous type and low value as a library exercise |
| Sled Overhead Backward Walk | strength | Sled overhead backward walk; obscure sled drill with unclear training target |
| Sled Overhead Triceps Extension | strength | Sled-anchored overhead extension; obscure setup covered by cable/band overhead extensions |
| Sled Reverse Flye | strength | Sled reverse fly; obscure sled drill, reverse fly already covered by band/cable/dumbbell versions |
| Smith Incline Shoulder Raise | strength | Smith incline shoulder raise; fedb text is ambiguous (protraction vs press) and barbell/dumbbell versions are kept |
| Smith Machine Hang Power Clean | strength | Hang power clean on a Smith machine; fixed bar path contradicts clean mechanics, uncommon |
| Smith Machine Hip Raise | strength | Obscure loaded Smith hip raise set-up; reverse crunch variants cover it |
| Smith Machine Leg Press | strength | Lying under a Smith bar pressing it with the feet: unsafe for unsupervised users |
| Smith Machine One-Arm Upright Row | strength | Smith machine one-arm upright row; awkward near-duplicate of the kept dumbbell one-arm upright row |
| Smith Machine Pistol Squat | strength | Awkward, uncommon Smith pistol; assisted/box pistol variants cover it |
| Smith Machine Reverse Calf Raises | strength | Smith-bar tibialis raise is awkward; covered by fitviet tibialis-raise original |
| Speed Box Squat | powerlifting | Speed/dynamic-effort clone of box squat (same exercise, different intent) |
| Speed Squats | strength | Speed/dynamic-effort clone of barbell squat (same exercise, different intent) |
| Spell Caster | strength | Momentum-driven dumbbell swing rotation; covered by landmine rotation and woodchops |
| Squat Jerk | strength | Elite-level squat jerk: high skill/risk for unsupervised users; push/split jerk cover it |
| Squat with Bands | powerlifting | Accommodating-resistance clone of barbell squat (bands) |
| Squat with Chains | powerlifting | Accommodating-resistance clone of barbell squat (chains) |
| Squat with Plate Movers | strength | Unclear movement (squat with one foot on a plate); junk entry |
| Standing Alternating Dumbbell Press | strength | Alternating-arm version of the kept Standing Dumbbell Shoulder Press; near-duplicate |
| Standing Barbell Press Behind Neck | strength | Standing barbell press behind the neck; behind-neck loading is unsafe for unsupervised users |
| Standing Bradford Press | strength | Standing Bradford press lowers the bar behind the head each rep; unsafe for unsupervised users |
| Standing Olympic Plate Hand Squeeze | strength | Unclear grip drill (plates held by the rim rolled to the fingertips); finger curls and plate pinch cover it |
| Standing Palm-In One-Arm Dumbbell Press | strength | One-arm neutral-grip standing press; near-duplicate of kept one-arm and neutral-grip dumbbell presses |
| Standing Pelvic Tilt | stretching | vague standing pelvic rock with minimal range; pelvic tilt into bridge and cat-cow cover it |
| Standing Towel Triceps Extension | strength | Partner-only drill (partner supplies towel resistance) |
| Straight Bar Bench Mid Rows | strength | obscure: barbell row while standing on a bench; bent-over and seal rows cover it |
| Sumo Deadlift with Bands | powerlifting | Accommodating-resistance clone (bands) of sumo deadlift |
| Sumo Deadlift with Chains | powerlifting | Accommodating-resistance clone (chains) of sumo deadlift |
| Supine One-Arm Overhead Throw | plyometrics | Near-duplicate of the two-arm sit-up throw (kept as Medicine Ball Sit-Up Throw) |
| Tricep Side Stretch | stretching | near-duplicate of existing cross-body shoulder stretch with the elbow bent |
| Vertical Swing | plyometrics | Unsafe for unsupervised users: jumping while swinging a dumbbell overhead; swings cover the pattern |
| Weighted Sit-Ups - With Bands | strength | Band-resisted clone; Decline Sit-Up added as the clean base instead |
| Wide-Grip Decline Barbell Bench Press | strength | near-duplicate of the existing decline barbell bench press (grip width only) |
| Wide-Grip Pulldown Behind The Neck | strength | unsafe: behind-the-neck pulldown |
| Wide-Grip Rear Pull-Up | strength | unsafe: behind-the-neck pull-up |
| Wrist Rotations with Straight Bar | strength | Obscure free-bar wrist rolling drill; the existing wrist roller does the same job |

## 9. Sửa sau khi gộp (nhánh sửa lỗi, 2026-12-27)

### 9.1 Đổi tên có kiểm soát

`nameVi` từng là khoá seed nên không đổi được. Nay `DatabaseSeeder` dùng `CatalogSync` (thuần, test trên
JVM): mỗi dòng catalog khớp đúng một dòng seed đã có, theo thứ tự **catalogKey → nameVi → tên cũ**. Tên cũ
lấy từ `SeedExerciseNames.FORMER_NAMES` (bài Kotlin) và trường `formerVi` của `catalog.json` (sinh từ mục
`rename` của `fixes.json`; tên gốc được thêm tự động, không bao giờ xoá). Một tên không bao giờ "giành" dòng
đã thuộc catalogKey khác; bài tự tạo không bao giờ bị khớp, đổi tên hay ghi đè. Khi khớp, dòng cũ được đổi
tên tại chỗ: giữ id, uuid, `updatedAt` (trigger tắt trong lúc ghi, như bước refresh), nên set log, PR, biểu
đồ (đều nối theo id) giữ nguyên lịch sử. Không có catalog (asset hỏng) thì chỉ áp tên cũ của bài Kotlin.
File giáo án xuất trước khi đổi tên vẫn nhập được (`ProgramRepository` tra `CURRENT_NAME_BY_FORMER`).
`SeedGate.SEED_REVISION` = 3. Test: `CatalogSyncTest` (máy v29 không có key, máy v30 có key: không chèn trùng,
không tên/khoá trùng, id/uuid/updatedAt giữ nguyên, lần chạy thứ hai không ghi gì, bài tự tạo trùng tên cũ),
`FitVietMigrationTest` (đổi tên bằng SQL khi tắt trigger: set log vẫn nối, `updatedAt` không đổi).

Quy ước tên cử tạ (theo thuật ngữ cử tạ Việt Nam): **snatch = cử giật**, **clean & jerk = cử đẩy**, clean đứng
riêng = **lật tạ** (lên ngực), jerk = **đẩy tạ**, power = **bắt cao**; tên tiếng Anh giữ trong ngoặc để dễ tìm.

| catalogKey | Tên cũ | Tên mới |
|---|---|---|
| `clean-and-jerk` | Cử tạ giật đẩy | Cử đẩy (Clean & Jerk) |
| `clean` | Cử tạ giật (Clean) | Lật tạ lên ngực (Clean) |
| `snatch` | Cử tạ thẳng (Snatch) | Cử giật (Snatch) |
| `hang-clean` | Clean từ đùi (Hang Clean) | Lật tạ từ đùi (Hang Clean) |
| `seated-barbell-military-press` | Đẩy vai tạ đòn ngồi sau gáy | Đẩy vai tạ đòn ngồi ghế không tựa |
| `kettlebell-bottoms-up-clean` | Clean tạ ấm úp ngược (Bottoms-Up Clean) | Lật tạ ấm úp ngược (Bottoms-Up Clean) |
| `kettlebell-clean-and-press` | Clean rồi đẩy vai tạ ấm một tay | Lật rồi đẩy vai tạ ấm một tay |
| `dumbbell-clean-and-press` | Clean rồi đẩy vai tạ đơn | Lật rồi đẩy vai tạ đơn |
| `sandbag-clean` | Clean bao cát | Lật bao cát lên ngực (Sandbag Clean) |
| `clean-deadlift` | Deadlift kiểu clean | Deadlift kiểu lật tạ (Clean Deadlift) |
| `snatch-deadlift` | Deadlift tay rộng kiểu snatch | Deadlift tay rộng kiểu cử giật (Snatch Deadlift) |
| `clean-pull` | Kéo bật clean (Clean Pull) | Kéo bật lật tạ (Clean Pull) |
| `clean-shrug` | Nhún vai bật clean (Clean Shrug) | Nhún vai bật lật tạ (Clean Shrug) |
| `snatch-shrug` | Nhún vai bật snatch tay rộng | Nhún vai bật cử giật (Snatch Shrug) |
| `block-clean` | Clean từ bục kê | Lật tạ từ bục kê (Block Clean) |
| `hang-clean-below-knee` | Clean từ dưới gối | Lật tạ từ dưới gối (Below-Knee Hang Clean) |
| `block-power-clean` | Power clean từ bục kê | Lật tạ bắt cao từ bục kê (Block Power Clean) |
| `split-clean` | Clean tách chân (Split Clean) | Lật tạ tách chân (Split Clean) |
| `hang-power-clean` | Power clean từ đùi (Hang Power Clean) | Lật tạ bắt cao từ đùi (Hang Power Clean) |
| `hang-snatch` | Snatch từ đùi (Hang Snatch) | Cử giật từ đùi (Hang Snatch) |
| `hang-snatch-below-knee` | Snatch từ dưới gối | Cử giật từ dưới gối (Below-Knee Hang Snatch) |
| `block-snatch` | Snatch từ bục kê | Cử giật từ bục kê (Block Snatch) |
| `power-snatch` | Power snatch (nhận tạ cao) | Cử giật bắt cao (Power Snatch) |
| `block-power-snatch` | Power snatch từ bục kê | Cử giật bắt cao từ bục kê (Block Power Snatch) |
| `hang-power-snatch` | Power snatch từ đùi (Hang Power Snatch) | Cử giật bắt cao từ đùi (Hang Power Snatch) |
| `split-snatch` | Snatch tách chân (Split Snatch) | Cử giật tách chân (Split Snatch) |
| `dumbbell-snatch` | Snatch tạ đơn một tay | Cử giật tạ đơn một tay (Dumbbell Snatch) |
| `muscle-snatch` | Snatch không hạ người (Muscle Snatch) | Cử giật không hạ người (Muscle Snatch) |
| `snatch-balance` | Snatch balance (lao người dưới tạ) | Lao người đón tạ cử giật (Snatch Balance) |
| `heaving-snatch-balance` | Snatch balance chân cố định (Heaving) | Đón tạ cử giật chân cố định (Heaving Snatch Balance) |
| `split-jerk` | Jerk tách chân (Split Jerk) | Đẩy tạ tách chân (Split Jerk) |
| `power-jerk` | Power jerk (khuỵu gối nhận tạ) | Đẩy tạ khuỵu gối (Power Jerk) |
| `jerk-balance` | Jerk balance (tập bước tách chân) | Tập bước tách chân đẩy tạ (Jerk Balance) |
| `jerk-dip-squat` | Khuỵu gối đẩy jerk (Jerk Dip) | Khuỵu gối lấy đà đẩy tạ (Jerk Dip) |
| `clean-high-pull` | Kéo cao clean (Clean High Pull) | Kéo cao lật tạ (Clean High Pull) |
| `plyo-push-up` | Hít đất bật tay (Plyo Push-up) | Hít đất vỗ tay (Clap Push-up) |
| `kettlebell-clean` | Clean tạ ấm một tay | Lật tạ ấm một tay (Kettlebell Clean) |
| `double-kettlebell-alternating-clean` | Clean hai tạ ấm luân phiên | Lật hai tạ ấm luân phiên |
| `dumbbell-clean` | Clean tạ đơn | Lật tạ đơn lên vai (Dumbbell Clean) |
| `power-clean` | Clean bắt tạ cao (Power Clean) | Lật tạ bắt cao (Power Clean) |
| `snatch-pull` | Kéo tạ cử giật (Snatch Pull) | Kéo bật cử giật (Snatch Pull) |
| `double-kettlebell-clean` | Clean hai tạ ấm | Lật hai tạ ấm (Double Kettlebell Clean) |
| `single-arm-kettlebell-snatch` | Snatch tạ ấm một tay | Giật tạ ấm một tay (Kettlebell Snatch) |
| `double-kettlebell-snatch` | Snatch hai tạ ấm | Giật hai tạ ấm (Double Kettlebell Snatch) |
| `barbell-clean-and-press` | Cử tạ giật rồi đẩy vai (Clean and Press) | Lật tạ rồi đẩy vai (Clean and Press) |

Nhãn biến thể đi theo: "Bắt cao", "Bắt cao · từ bục/đùi" (clean và snatch), "Khuỵu gối" (power jerk),
"Nắm kiểu lật tạ" / "Nắm rộng cử giật" (deadlift, nhún vai). `power-jerk` thêm alias "Push Jerk".

### 9.2 Đẩy vai ngồi, an toàn

- `seated-barbell-military-press` → "Đẩy vai tạ đòn ngồi ghế không tựa": đẩy **trước mặt** trên ghế phẳng
  không tựa lưng (khác `barbell-shoulder-press` có tựa lưng, khớp ảnh wger 171/172), mức INTERMEDIATE, bỏ alias
  "Behind the Neck Press". Đẩy/kéo sau gáy vẫn không có trong thư viện (test: không alias nào "behind the neck").
- Kiểm tra mọi bài OLYMPIC (46) và mọi bài có "gáy/neck": thêm câu học với thanh nhẹ/huấn luyện viên/đĩa cao su
  cho clean, hang clean, power clean, block power snatch, clean and press; "bắt đầu với tạ nhẹ" cho các bài tạ
  đơn/tạ ấm/bao cát; snatch balance đặt thanh "trên cầu vai phía sau, không đè lên cổ"; overhead squat lấy thanh
  bằng cử giật hoặc push press tạ nhẹ (bỏ "đẩy từ sau gáy"). Squat/lunge "trên cơ cầu vai sau gáy" giữ nguyên
  (cách nói quen, thanh nằm trên cơ cầu vai).

### 9.3 Alias, Air Bike

- `air-bike` (gập bụng đạp xe, giữ catalogKey) có tên tiếng Anh "Bicycle Crunch"; `fan-air-bike` (CARDIO, xe
  đạp tập) có tên "Air Bike" + alias Assault Bike/Fan Bike/Fan Air Bike. Nhập "Air Bike" từ Hevy → xe đạp gió.
- Bài mới `kettlebell-deadlift` (Deadlift tạ ấm, kiểu thường, họ deadlift) giữ "Kettlebell Deadlift"; bản sumo
  bỏ alias đó.
- Mỗi alias chỉ một chủ (build_catalog.py báo lỗi, `ExerciseMatcherCatalogTest` kiểm): bỏ "Muscle Up" khỏi
  muscle-up vòng treo, "Cable Crossover" khỏi bay cáp trên xuống, "Stiff-Legged Dumbbell Deadlift" khỏi RDL tạ
  đơn, "Skullcrusher (Dumbbell)" khỏi bản dốc xuống, "Overhead Triceps Extension (Cable)" khỏi bản quỳ.
- `plyo-push-up` trùng `plyometric-push-up` (hai họ, cùng động tác): nay là "Hít đất vỗ tay (Clap Push-up)",
  bước vỗ tay bắt buộc, vào họ `plyometric-push-up` cùng bản bật từ bục.
- `ExerciseMatcher.ALIAS_SOURCE` (bảng Hevy/Strong dự phòng) trỏ tới biến thể cụ thể: Smith squat/bench, trap
  bar deadlift, máy đẩy vai/kéo xô/row, RDL tạ đơn, lunge đi bộ, OHP = đẩy vai đứng. Test: mọi đích có thật.

### 9.4 Nhãn cơ mới

"Cơ chày trước" (→ vùng Bắp chân trên bản đồ cơ), "Cơ răng cưa trước" (→ Ngực), "Cơ chóp xoay" (→ Vai sau):
bản đồ chưa có hình riêng nên dùng vùng gần nhất. Gán: tibialis raise, lăn ống chân; xoay vai ngoài/trong
(cáp, dây, tạ đơn nằm nghiêng), sleeper stretch, Cuban press (chính); face pull ×3, Y-T-W (phụ); nhô bả vai
ghế nghiêng ×2 và bài mới `scapular-push-up` (răng cưa chính).

### 9.5 Deadlift và thống kê

Deadlift tạ đòn/tạ đơn/deficit/axle (+ tạ ấm mới): **Mông chính**, Đùi sau, Lưng dưới phụ (cơ dựng sống
làm việc giữ thẳng lưng là chủ yếu, lực duỗi hông đến từ mông, đùi sau, khép đùi lớn). Ảnh hưởng thống kê:
- PR, e1RM, biểu đồ theo bài: theo id bài, không đổi.
- Khối lượng/tuần theo nhóm cơ, cơ cấu buổi tập, coach insight, generator, nhóm trong thư viện: theo
  `muscleGroupCode`, **giữ BACK** nên không đổi.
- Bản đồ cơ (`ProgressRepository` tính vùng từ `primaryMuscle` hiện tại): set deadlift cũ chuyển từ Lưng dưới
  sang Mông, cả quá khứ — đúng hơn. Test `ExerciseCatalogTest` (cơ chính, nhóm BACK, vùng GLUTES).

### 9.6 Công cụ

`fixes.json` có thêm `add`, `rename`, `nameEn`, `dropAliases`; `build_catalog.py` kiểm alias một chủ và tên cũ
không trùng tên đang dùng; `validate.py catalog <catalog.json>` kiểm asset đã build (taxonomy, cơ, khuôn hướng
dẫn, tên, alias, tên cũ): 975 dòng, 45 đổi tên, 0 lỗi.
