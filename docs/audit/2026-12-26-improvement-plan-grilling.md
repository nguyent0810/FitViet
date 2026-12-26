# FitViet: Plan cải thiện (grilling tự hỏi – tự đáp)

Ngày: 2026-12-26. Người soạn: Fable, đóng cả hai vai người hỏi và người trả lời. Không có người thật trả lời, nên mọi câu "Đáp" đều dựa trên code đã đọc, hai tài liệu audit và nghiên cứu đối thủ. Chỗ nào chỉ chủ app mới quyết được thì có đáp án đề xuất kèm dấu **⚑ Cần chủ app quyết**.

Giới hạn: chỉ đọc code, **không build, không chạy thiết bị, chưa đo hiệu năng**. Mọi con số hiệu năng trong file này là mục tiêu, chưa phải kết quả đo.

Quy ước effort cho một dev làm một mình: **S** ≤ 2 ngày, **M** 3–7 ngày, **L** 2–4 tuần, **XL** > 1 tháng.

---

## 1. Tóm tắt plan

**Định vị:** FitViet không đua số lượng nội dung với Fitness Online (850+ bài 3D, 5.000+ món, chợ HLV). FitViet thắng ở chỗ đối thủ bị chê: log tạ nhanh, sửa giáo án tự do, offline, ổn định, không khóa tính năng cơ bản, món Việt, giá VND. Sau đó mở sang PT/phòng gym theo mô hình Hevy Coach.

**Thứ tự làm:**

- **Phase 0 (1–2 tuần, thực tế gần 2 tuần):** sửa các lỗi niềm tin. Khôi phục buổi tập sau khi app bị kill, ẩn Community và Donate giả, mục tiêu dinh dưỡng theo người dùng, quy tắc backup, CI và signing.
- **Phase 1 (khoảng 8–10 tuần):** bản B2C v1.0 đủ lên store. Workout player kiểu "bảng set", buổi tập trống và log lùi ngày, nhập món tự do, 300+ món Việt, thêm bài tập và giáo án, Health Connect, light theme, type scale, baseline profile, test migration và UI.
- **Phase 2 (khoảng 3 tháng):** tài khoản, đồng bộ, gói Pro giá VND, barcode, chia sẻ thật, tiếng Anh đầy đủ.
- **Phase 3 (khoảng 4–6 tháng, không nên bắt đầu trước khi Phase 2 có người dùng thật):** bản cho PT và phòng gym.

**Ba điểm code khác với audit (đã kiểm tra lại):**

1. Audit ghi "mất buổi tập khi app bị kill". Đúng về trải nghiệm, nhưng dữ liệu **không mất khỏi DB**: `WorkoutViewModel.persistSet()` ghi từng set, và dòng session đã tồn tại với `completedAt = null`. Cái mất là vị trí đang tập. Tệ hơn: vào lại màn Workout thì `runMonthlyPlanDaySession()` (dòng 257) tạo **một session mới**, session cũ thành mồ côi và các set đã log không được tính vào thống kê (mọi query thống kê lọc `completedAt IS NOT NULL`). Vì dữ liệu còn nguyên nên sửa rẻ hơn audit ngụ ý.
2. Audit ghi mục tiêu dinh dưỡng hardcode. Đúng cho vòng calo hằng ngày (`NutritionGoals` trong `domain/NutritionCalculator.kt`, dùng ở 4 file, cộng `DashboardViewModel.kt:30`). Nhưng đã có sẵn `domain/NutritionTargetsCalculator.kt` (kcal/kg theo mục tiêu), hiện chỉ dùng để điền sẵn thanh trượt ở wizard tạo meal plan. Nối hai thứ lại là việc cỡ S–M, không phải viết mới.
3. Audit đề xuất "chặn backup dữ liệu sức khỏe". Tôi không đồng ý chặn hẳn: app chưa có đồng bộ, chặn backup nghĩa là đổi máy mất hết lịch sử. Đề xuất: khai báo `dataExtractionRules`, chỉ cho cloud backup khi có mã hóa phía máy (`requireFlags="clientSideEncryption"`), vẫn cho chuyển máy trực tiếp.

Vài số liệu lệch nhỏ: tôi đếm 530 cỡ chữ `.sp` viết cứng trong `app/src/main` (audit ghi 782), 39 file test (audit ghi 37), 373 `@Test` (khớp). Kết luận không đổi.

### Top 10 việc cần làm

1. **Khôi phục buổi tập dang dở** từ DB khi mở lại app, và không tạo session rỗng khi mới vào màn hình (P0-1, P0-2).
2. **Ẩn tab Community và nút Donate** cho đến khi có bản thật; thay tab thứ tư bằng "Tiến độ" (P0-3).
3. **Mục tiêu calo/macro theo từng người** (thêm chiều cao, năm sinh, giới tính, mức vận động) thay cho 2200/140/250/70 (P0-4).
4. **Dựng nền vận hành:** CI GitHub Actions chạy build thật, signing, crash report có xin đồng ý, privacy policy, disclaimer y tế (P0-5 → P0-8).
5. **Workout player dạng bảng set:** thấy số buổi trước, sửa set đã log, bỏ qua/đổi thứ tự/thêm bài giữa buổi, thông báo hết giờ nghỉ khi app ở nền (P1-1, P1-2).
6. **Buổi tập trống và log lùi ngày**, đúng hai điều người dùng Fitness Online đòi mà không có (P1-3).
7. **Nhập món tự do + 300–500 món Việt** có khẩu phần kiểu "1 tô", "1 chén" (P1-5, P1-6).
8. **Nội dung:** 155 → khoảng 250 bài, video ngắn/ảnh động cho 40–60 bài chính, 3 → 12–15 giáo án (P1-7, P1-8).
9. **Chuẩn bị dữ liệu cho đồng bộ trước khi phát hành:** thêm `uuid`, `updatedAt`, `deletedAt` vào các bảng người dùng ngay ở v1.0 (P1-12). Làm sau khi đã có người dùng sẽ đắt gấp nhiều lần.
10. **Đo rồi mới tối ưu:** module Macrobenchmark + baseline profile, đặt ngưỡng cold start, jank, dung lượng (P1-13).

---

## 2. Bản ghi grilling

### Nhánh A. Định vị và chiến lược

**1. Hỏi:** FitViet định đánh Fitness Online ở đâu? Đua 850 bài 3D và chợ HLV có khả thi không?
**Đáp:** Không khả thi với một dev. 3D animation cho 850 bài là việc của studio. Chọn đánh vào 8 điểm bị chê trong `2026-12-26-competitor-fitness-online.md`: paywall lấn dần, không sửa được giáo án có sẵn, không thêm/bớt bài giữa buổi, không log lùi ngày, crash, không xuất dữ liệu, không trợ giúp trong app, giá không theo vùng. FitViet đã hơn ở 3 điểm (sửa giáo án, rest timer miễn phí, offline) và có thể hơn nốt 5 điểm còn lại trong Phase 1. Kiểm chứng: lập bảng 8 điểm này thành checklist phát hành v1.0, mỗi điểm phải có một kịch bản test trên máy thật.

**2. Hỏi:** Vậy app là "logger" (kiểu Hevy/Strong) hay "huấn luyện viên trong máy" (kiểu Fitness Online/Fitbod)?
**Đáp:** Cả hai, nhưng thứ tự rõ ràng: generator là cửa vào, logger là thứ giữ người dùng. Code hiện nghiêng hẳn về generator: `WorkoutViewModel` chỉ còn một đường vào là ngày của monthly plan (comment ở constructor ghi rõ đường `programId` đã bị bỏ), không có buổi tập tự do. Người tập lâu năm (nhóm trả tiền nhiều nhất của Hevy) sẽ rời đi ngay. Thay đổi: thêm đường "buổi tập trống" (câu 17). Kiểm chứng: người dùng chưa có plan vẫn log được một buổi trong dưới 30 giây kể từ lúc mở app.

**3. Hỏi:** Người dùng mục tiêu đầu tiên là ai?
**Đáp:** Người Việt 18–35 tập gym 3–5 buổi/tuần, mới đến trung cấp, dùng Android tầm trung. Lý do: onboarding hiện chọn goal/level/split/số buổi (`ui/onboarding/OnboardingScreen.kt`), generator hỗ trợ đúng nhóm này; minSdk 26 và bản audit trên Android 9 màn 360×640 cho thấy app đã quan tâm máy yếu. Nhóm tập ở nhà (đối thủ mạnh) để sau. ⚑ Cần chủ app quyết nếu muốn ưu tiên nữ/tập ở nhà trước, vì khi đó nội dung cần làm khác hẳn.

**4. Hỏi:** Có nên làm iOS không?
**Đáp:** Chưa. Code là Compose + Room thuần Android. Phần `domain/` là Kotlin thuần (44 file, không phụ thuộc Android ngoài vài chỗ dùng entity) nên sau này tách sang Kotlin Multiplatform được, nhưng UI phải viết lại. Quyết định này phụ thuộc doanh thu Phase 2. ⚑ Cần chủ app quyết, đề xuất: không trước khi có 10.000 người dùng hoạt động hằng tháng trên Android.

**5. Hỏi:** Offline 100% là điểm mạnh hay cái bẫy?
**Đáp:** Là điểm mạnh nếu giữ dưới dạng "offline-first", là cái bẫy nếu giữ "offline-only". Không có mạng thì không có đồng bộ, crash report, thanh toán, HLV. Nguyên tắc đề xuất: mọi tính năng lõi (tập, log, lịch sử, dinh dưỡng cơ bản) chạy không cần mạng mãi mãi; mạng chỉ thêm giá trị (sao lưu, chia sẻ, HLV). Kiểm chứng: bật chế độ máy bay, chạy trọn kịch bản smoke test của v1.0 mà không có lỗi nào.

**6. Hỏi:** "Enterprise" ở đây nghĩa là gì cho cụ thể?
**Đáp:** Với sản phẩm này, enterprise = bán cho PT và phòng gym: tài khoản có vai trò (học viên, PT, chủ phòng), PT giao giáo án và xem log, bảng điều khiển web, hóa đơn theo số học viên, tuân thủ pháp luật về dữ liệu sức khỏe. Không phải wellness cho doanh nghiệp lớn. Điểm audit 0/5 là đúng: chưa có tài khoản nào để gắn vai trò. Vì vậy mọi thứ ở Phase 3 phụ thuộc Phase 2 (tài khoản + đồng bộ).

### Nhánh B. Dữ liệu và niềm tin

**7. Hỏi:** Chính xác thì chuyện gì xảy ra khi app bị kill giữa buổi tập?
**Đáp:** Đọc code thì thấy: (a) các set đã bấm xong nằm trong bảng `set_logs` rồi; (b) dòng `workout_sessions` tồn tại với `completedAt = null`; (c) toàn bộ vị trí (block, set, thời gian nghỉ) nằm trong `MutableStateFlow` của `WorkoutViewModel`, không có `SavedStateHandle` (grep toàn repo: 0 kết quả); (d) mở lại màn Workout thì `runMonthlyPlanDaySession()` kiểm tra `observeIsDayCompleted` (chỉ đúng khi có session hoàn tất), thấy chưa hoàn tất nên **tạo session mới từ set 1**. Session cũ thành mồ côi. Đây là suy luận từ code, cần xác nhận trên máy: log 3 set, chạy `adb shell am kill com.fitviet.app` khi app ở nền, mở lại, rồi xem bảng `workout_sessions` có 2 dòng hay không.

**8. Hỏi:** Sửa bằng `SavedStateHandle` là đủ chưa?
**Đáp:** Không đủ và không phải cách chính. `SavedStateHandle` không sống qua thao tác vuốt bỏ app khỏi recents hay khởi động lại máy. Nguồn sự thật phải là DB. Thay đổi:
- `WorkoutSessionDao`: thêm `findOpenSession()` (session mới nhất có `completedAt IS NULL` và có ít nhất một `set_logs`, trong 12 giờ gần đây).
- `WorkoutRepository`: thêm `resumeSession(sessionId)` trả về session + các set đã log.
- `WorkoutViewModel.runMonthlyPlanDaySession()`: trước khi `startSession`, nếu có session mở cho đúng ngày đó thì dựng lại `blocks`, đánh dấu set đã xong từ `set_logs`, đặt con trỏ vào set chưa làm đầu tiên, tính thời gian đã tập từ `startedAt`.
- Dashboard: thẻ "Tiếp tục buổi tập (đã xong 5/14 set)" với hai nút Tiếp tục / Kết thúc tại đây.
Kiểm chứng: thêm test vào `WorkoutViewModelTest` (đã có 51 test, có fake repository): log 3 set → tạo ViewModel mới → trạng thái phải ở set thứ 4, `sessionId` không đổi, số dòng session vẫn là 1. Trên máy: bật "Don't keep activities" và lặp lại kịch bản ở câu 7.

**9. Hỏi:** Vào màn Workout rồi thoát ngay có để lại rác không?
**Đáp:** Có. `startSession` chạy ngay khi màn hình mở, chưa cần log set nào. PROGRESS.md đã ghi nhận hệ quả này và vá ở tầng query (`countForMonthlyPlanDay` bỏ qua session không có set), nhưng dòng rác vẫn nằm trong DB. Thay đổi: tạo session **lười**, tức chỉ `INSERT` khi set đầu tiên được ghi (trong `persistSet`). Thêm một lần dọn trong migration v27: xóa session có `completedAt IS NULL` và không có `set_logs`. Kiểm chứng: test "mở rồi thoát 5 lần → 0 dòng session".

**10. Hỏi:** Session mồ côi nhưng có set thì xử lý sao? Xóa à?
**Đáp:** Không xóa, đó là mồ hôi của người dùng. Quy tắc: session mở quá 12 giờ mà có set thì tự đóng, `completedAt` = thời điểm set cuối, `durationSeconds` = set cuối − `startedAt`, gắn nhãn "kết thúc sớm" để recap hiển thị trung thực. Cần thêm cột `endedEarly` (migration v27). Kiểm chứng: unit test cho hàm đóng tự động, và test migration.

**11. Hỏi:** Migration chỉ có từ v23. Có rủi ro gì cho người dùng thật?
**Đáp:** Chưa phát hành nên chưa ai bị ảnh hưởng. Rủi ro nằm ở tương lai: `FitVietDatabase` có `fallbackToDestructiveMigrationFrom(1..22)` và `fallbackToDestructiveMigrationOnDowngrade()`. Sau khi lên store, một bản downgrade (hoặc restore backup từ bản mới hơn) sẽ xóa sạch dữ liệu mà không hỏi. Thay đổi: trước v1.0, bỏ `fallbackToDestructiveMigrationOnDowngrade()` và thay bằng màn hình báo lỗi "dữ liệu từ bản mới hơn, hãy cập nhật app". Thêm test `MigrationTestHelper` cho 24→25→26→27. Lưu ý: `app/schemas/` chỉ có 24, 25, 26.json, không có 23.json, nên bước 23→24 không test tự động được; chấp nhận vì chưa có bản nào phát hành ở v23. Kiểm chứng: test migration chạy trong CI (Robolectric hoặc emulator).

**12. Hỏi:** Audit bảo tắt `allowBackup`. Có nên không?
**Đáp:** Không tắt hẳn. Lý do: app chưa có đồng bộ, Android Auto Backup hiện là thứ duy nhất cứu lịch sử tập khi người dùng đổi máy mà quên bấm sao lưu thủ công. Thay đổi trong `AndroidManifest.xml`: thêm `android:dataExtractionRules="@xml/data_extraction_rules"` (và `fullBackupContent` cho Android 11 trở xuống). Trong rules: phần `cloud-backup` chỉ include database với `requireFlags="clientSideEncryption"`; phần `device-transfer` include đầy đủ; loại `cache/images/` (ảnh recap). Ghi rõ điều này trong privacy policy. Kiểm chứng: `adb shell bmgr backupnow com.fitviet.app` rồi gỡ, cài lại, restore trên máy có và không có khóa màn hình.

**13. Hỏi:** Có cần mã hóa DB bằng SQLCipher không?
**Đáp:** Chưa cần cho B2C. Dữ liệu nằm trong sandbox của app; SQLCipher tăng dung lượng vài MB và làm chậm mọi truy vấn, trong khi mối nguy thực tế nằm ở **file backup xuất ra ngoài** (`data/backup/BackupManager.kt` ghi file `.db` thô vào nơi người dùng chọn, có thể là Drive hay Zalo). Thay đổi: cho đặt mật khẩu khi xuất backup (mã hóa AES-GCM, khóa dẫn xuất từ mật khẩu), mặc định hỏi "có đặt mật khẩu không". SQLCipher chỉ xem lại nếu khách B2B yêu cầu. Kiểm chứng: thêm test vào `BackupValidator`/`BackupManager` test hiện có: file mã hóa không mở được bằng SQLite thường, sai mật khẩu thì báo lỗi rõ ràng và không đụng DB hiện tại.

**14. Hỏi:** Đơn vị lb/in "chỉ áp dụng ở Profile" có phải lỗi niềm tin không?
**Đáp:** Có, với người dùng chọn lb. `useImperialUnits` chỉ xuất hiện trong 4 file (Settings entity, `ProfileRepository`, `ProfileScreen`, `SettingsScreen`); màn Workout, Diary, Dashboard luôn hiện kg. PROGRESS.md cũng tự nhận đây là giới hạn. Vì thị trường đầu là VN (dùng kg), đề xuất **ẩn công tắc lb ở v1.0** thay vì làm dở. Làm đầy đủ ở Phase 2 cùng lúc với tiếng Anh, qua một lớp `UnitFormatter` duy nhất. Kiểm chứng: grep không còn chuỗi `"kg"` viết cứng ngoài `UnitFormatter`.

### Nhánh C. Vòng lặp tập luyện lõi

**15. Hỏi:** Màn log hiện tại có đủ nhanh so với Hevy/Strong không?
**Đáp:** Chưa. `ui/workout/WorkoutStraightScreens.kt` hiển thị kiểu "từng set một": ảnh bài tập, chấm tiến độ, một thẻ điều khiển set hiện tại, danh sách set đã xong chỉ để xem (`DoneSetRow` không có `onClick`). Thiếu so với chuẩn ngành: không thấy số của buổi trước ngay cạnh, không sửa được set đã log, không nhảy sang bài khác, không thêm/bớt set. Ưu điểm cần giữ: nút lớn, gợi ý tạ tự động, tự chuyển sang nghỉ. Thay đổi: xem thiết kế ở mục 4.1. Kiểm chứng: đo số lần chạm để log một set giữ nguyên số gợi ý (mục tiêu: 1 chạm) và một set đổi tạ (mục tiêu: ≤ 3 chạm).

**16. Hỏi:** Giữa buổi muốn bỏ qua một bài, đổi thứ tự hay thêm bài thì sao?
**Đáp:** Hiện không làm được trong buổi tập. `WorkoutViewModel` chỉ có `advanceToNextBlock()` đi tuần tự; `AddExerciseToTodayPlanner` chỉ thêm vào plan trước khi bắt đầu. Đây đúng là điều người dùng Fitness Online chê nhiều nhất. Thay đổi: thêm vào ViewModel `skipBlock()`, `jumpToBlock(index)`, `addExerciseToSession(exerciseId)`, `addSet()`, `removeSet()`; mở "danh sách buổi tập" dạng bottom sheet từ thanh trên. `set_logs.exerciseOrder` đã lưu thứ tự thực hiện nên không cần đổi schema cho việc đổi thứ tự. Kiểm chứng: test ViewModel cho từng hành động, đặc biệt là tổng volume và phát hiện PR vẫn đúng sau khi bỏ qua bài.

**17. Hỏi:** Không có plan thì bấm "TẬP" sẽ ra gì? Có buổi tập tự do không?
**Đáp:** `resolveTodaySessionAndStart()` trả về `AwaitingPlanGeneration` và màn hình chuyển sang Quick Generate. Ngày nghỉ thì hiện `NoSessionToday(REST_DAY)`, không tập được gì. Tức là không có buổi tập tự do. Thay đổi: ở các trạng thái `NoSessionToday` và trên nút TẬP (nhấn giữ hoặc sheet chọn) thêm "Buổi tập trống": tạo session với `monthlyPlanDayId = null` (entity đã cho phép null), người dùng tự thêm bài từ thư viện. Thêm "Lưu thành mẫu" ở màn kết thúc. Kiểm chứng: test ViewModel cho đường `monthlyPlanDayId = null`; trên máy: ngày nghỉ vẫn tập được.

**18. Hỏi:** Log lùi ngày (quên log hôm qua) làm thế nào?
**Đáp:** Chưa có. `startedAt` luôn là `System.currentTimeMillis()`. Thay đổi: ở Diary và Calendar thêm "Thêm buổi tập đã qua": chọn ngày, chọn bài, nhập set dạng bảng, không có rest timer; lưu thẳng session đã hoàn tất với `startedAt/completedAt` theo ngày chọn. Lưu ý: streak (`getCurrentStreakDays`) và PR phải tính lại; PR của buổi lùi ngày không bắn confetti. Kiểm chứng: test cho `PersonalRecordCalculator` và streak với session chèn vào quá khứ.

**19. Hỏi:** Hết giờ nghỉ mà người dùng đang ở app khác (nghe nhạc, lướt mạng) thì có báo không?
**Đáp:** Không. Timer tính theo `elapsedRealtime` nên con số đúng khi quay lại, nhưng không có thông báo, không có foreground service (grep `startForeground`, `ForegroundService`: 0 kết quả). Trong phòng gym, đây là tình huống thường gặp nhất. Thay đổi theo hai bước: (1) Phase 1: khi vào trạng thái nghỉ, đặt một alarm chính xác tại `restDeadline` qua hạ tầng sẵn có trong `reminders/` (đã xử lý quyền exact alarm), bắn thông báo có rung "Hết giờ nghỉ – Set 3: 60 kg × 8"; hủy alarm nếu người dùng bỏ qua nghỉ. (2) Phase 2: thông báo thường trực có đếm ngược và nút "Xong set" bằng foreground service. Bước 2 cần chọn loại foreground service và khai báo với Play; phải đọc chính sách hiện hành trước khi làm. Kiểm chứng: máy thật, khóa màn hình trong lúc nghỉ, thông báo phải đến lệch dưới 2 giây khi có quyền exact alarm.

**20. Hỏi:** Superset có màn hình nhưng không ai vào được. Xóa hay nối?
**Đáp:** Nối, vì code đã có (`SupersetScreens.kt` 282 dòng, logic ghép cặp trong `ProgramDayWorkoutPlanner`, đã qua review). PROGRESS.md xác nhận không generator nào gán `supersetGroup`. Thay đổi rẻ nhất: ở màn chi tiết ngày (`ui/monthlyplan`) cho chọn hai bài liền nhau → "Ghép superset"; cần thêm cột `supersetGroup` vào `monthly_plan_exercises` (migration). Generator tự ghép (antagonist: ngực–lưng, tay trước–tay sau) để Phase 2. Kiểm chứng: test planner hiện có + một test end-to-end từ monthly plan day có cặp superset.

**21. Hỏi:** Gợi ý tạ có đáng tin không? Có cần RPE/RIR?
**Đáp:** Logic hiện tại tốt cho người mới: Epley 1RM từ tạ và reps (`domain/LoadCalculator.kt`), set tăng dần, lập lại các set còn lại khi người dùng làm khác gợi ý, tuần deload. Thiếu: (a) không giải thích vì sao gợi ý con số đó; (b) bước tăng không theo dụng cụ (tạ đơn ở VN thường nhảy 2,5 kg, máy nhảy 5 kg); (c) không có RPE. Thay đổi: hiện dòng nhỏ "Buổi trước: 60 × 8 → hôm nay 62,5 × 8"; làm tròn theo `equipment` của bài; RPE là tùy chọn, mặc định tắt, để không làm chậm người mới. Kiểm chứng: test cho hàm làm tròn theo dụng cụ; với bài bodyweight vẫn là 0 kg như đã sửa ngày 25/12.

**22. Hỏi:** Có nên thêm máy tính bánh tạ và set khởi động?
**Đáp:** Có, vì rẻ và người tập tạ đòn dùng hằng ngày. Máy tính bánh tạ là hàm thuần (đầu vào: tổng tạ, tạ đòn 20/15/10 kg, bộ bánh có sẵn), hiện khi chạm vào số kg của bài dùng barbell. Set khởi động: 2–3 set 40/60/80% cho bài compound đầu buổi, không tính vào volume và PR; cần cột `isWarmup` trong `set_logs`. Effort S + S. Kiểm chứng: unit test thuần trong `domain/`.

**23. Hỏi:** Sau buổi tập người dùng nhận được gì? Đủ "đã" chưa?
**Đáp:** Phần này đã tốt: confetti, PR badge, tiến độ plan, chia sẻ, recap PNG (`SessionFinishedContent.kt`, `WeeklyRecapScreen.kt`). Việc cần sửa: nút chia sẻ hiện đăng vào Community giả (`shareToCommunity`). Khi ẩn Community (câu 37), đổi thành "Chia sẻ ảnh buổi tập" qua share sheet hệ thống, dùng lại cơ chế xuất PNG và `FileProvider` đã có. Đây là kênh lan truyền thật duy nhất app có thể có khi chưa có backend: ảnh đẹp đăng lên Zalo, Facebook, Instagram kèm tên app. Kiểm chứng: chia sẻ được sang Zalo và Facebook trên máy thật, ảnh không vỡ ở 1080 px.

**24. Hỏi:** Health Connect có đáng làm ở v1.0 không?
**Đáp:** Đáng ở mức tối thiểu: **ghi** buổi tập (ExerciseSession) và **đọc/ghi** cân nặng. Đối thủ có, và người dùng Samsung/Xiaomi có đồng hồ đều mong đợi. Không làm nhịp tim trực tiếp ở v1.0 (đó là chỗ đối thủ bị chê vì lỗi hiển thị). Việc này thêm dependency đầu tiên ngoài AndroidX lõi, thêm quyền, và Play yêu cầu khai báo dữ liệu sức khỏe. Effort M. Kiểm chứng: buổi tập xuất hiện trong Samsung Health/Google Fit qua Health Connect; thu hồi quyền không làm app crash.

### Nhánh D. Nội dung

**25. Hỏi:** 155 bài so với 850+. Cần bao nhiêu thì đủ?
**Đáp:** Số lượng không phải vấn đề chính. Hevy có khoảng vài trăm bài và cho tự tạo bài. Một người tập gym bình thường dùng 40–60 bài. Mục tiêu: khoảng 250 bài phủ đủ máy phổ biến ở phòng gym VN, cộng **"bài tập tự tạo"** để không ai bị kẹt (đối thủ bị chê "thiếu bài"). Cần cột `isCustom` trong `exercises` và form tạo bài (tên, nhóm cơ, dụng cụ). Kiểm chứng: `SeedData` vẫn qua được test tổng phần trăm cơ = 100 đã có; bài tự tạo dùng được trong generator, swap và lịch sử.

**26. Hỏi:** Ảnh tĩnh 2 khung so với 3D animation thì sao?
**Đáp:** Đây là khoảng cách cảm nhận lớn nhất, nhưng không cần 3D để thu hẹp. Phương án theo chi phí tăng dần: (a) giữ 2 ảnh crossfade như hiện tại cho phần lớn bài; (b) quay video ngắn 5–8 giây lặp lại cho 40–60 bài chính, mã hóa nhỏ (mục tiêu ≤ 300 KB/clip), tải về theo nhu cầu để không phình APK; (c) thuê làm 3D. Đề xuất (b), và (b) cần chỗ lưu trữ trên mạng nên thuộc Phase 2; ở Phase 1 chỉ bổ sung **mô tả kỹ thuật tốt hơn** (lỗi thường gặp, cảm nhận cơ) vì tốn công viết chứ không tốn hạ tầng. ⚑ Cần chủ app quyết: tự quay (cần người mẫu, phòng gym, thời gian) hay mua bản quyền bộ video có sẵn. Lưu ý tên cột `gifAsset` trong `ExerciseEntity` cho thấy ý định ban đầu là ảnh động.

**27. Hỏi:** Giấy phép ảnh hiện tại có an toàn để thương mại hóa không?
**Đáp:** Chưa kiểm chứng đầy đủ trong lần này. Repo có `licenses/exercise-photos` và `licenses/fonts`, audit ghi nguồn là free-exercise-db. Trước khi lên store và thu tiền, phải đọc lại điều khoản từng nguồn và đưa màn "Giấy phép mã nguồn mở và nội dung" vào Settings. ⚑ Cần chủ app quyết/kiểm tra pháp lý. Kiểm chứng: mỗi asset trong `res/drawable-nodpi` (310 file) truy được về một dòng giấy phép.

**28. Hỏi:** 3 giáo án có sẵn có đủ không khi đã có generator?
**Đáp:** Không đủ về mặt cảm nhận. Người mới mở tab Giáo án thấy 3 mục sẽ nghĩ app nghèo, dù generator tạo ra vô số biến thể. Thay đổi: đóng gói đầu ra generator thành 12–15 giáo án đặt tên rõ ràng (ví dụ: "PPL 6 buổi tăng cơ", "Toàn thân 3 buổi cho người mới", "Mông–đùi 4 buổi cho nữ", "Tại nhà với tạ đơn", "Giảm mỡ 4 buổi"). Mỗi giáo án là một bộ tham số cho `MonthlyPlanGenerator` cộng mô tả, không phải dữ liệu viết tay. Hiện generator đã tự sinh PPL/UL/FullBody/Bro/PHUL nên việc chính là viết mô tả và thêm test. Kiểm chứng: mỗi giáo án có test sinh plan không rỗng với cả hai equipment profile gym và home.

**29. Hỏi:** Nội dung chỉ có tiếng Việt, giao diện lại có tiếng Anh. Giữ hay bỏ tiếng Anh?
**Đáp:** Giữ nhưng dán nhãn rõ. Bài tập và món ăn đã có `nameEn`; tên giáo án, tag, công thức, cẩm nang thì chưa (PROGRESS.md tự nhận). Ở v1.0: giữ tiếng Anh với ghi chú "Beta – một số nội dung chỉ có tiếng Việt" ở phần chọn ngôn ngữ. Hoàn thiện ở Phase 2, vì v1.0 nhắm thị trường VN. Kiểm chứng: chạy toàn bộ luồng chính ở `values-en`, liệt kê mọi chuỗi tiếng Việt còn lộ.

### Nhánh E. Dinh dưỡng

**30. Hỏi:** Dinh dưỡng có nên giữ không, hay cắt để tập trung vào tập luyện?
**Đáp:** Giữ, vì "món Việt" là một trong bốn mảnh ghép mà thị trường VN chưa ai gộp được. Nhưng thu hẹp tham vọng: v1.0 chỉ cần đếm calo/macro dùng được hằng ngày. Meal plan và công thức đã có thì giữ nguyên. Nếu Phase 1 trễ, thứ đầu tiên được lùi là barcode và mở rộng công thức, không phải nhập món tự do.

**31. Hỏi:** Sửa mục tiêu hardcode cụ thể thế nào?
**Đáp:** (1) Thêm vào hồ sơ: giới tính, năm sinh, chiều cao, mức vận động. Hiện app không có trường nào trong số này, chính comment của `NutritionTargetsCalculator` cũng nói vậy. (2) Tính BMR theo Mifflin–St Jeor × hệ số vận động, cộng/trừ theo `selectedGoal` (đã có trong Settings); thiếu dữ liệu thì dùng lại công thức kcal/kg hiện có. (3) Lưu `kcalTarget`, `proteinTargetG`, `carbTargetG`, `fatTargetG` vào `SettingsEntity` (migration v27), cho sửa tay. (4) Thay hằng số `NutritionGoals` ở `NutritionCalculator.kt` (`NutritionTotals.*Percent`), `NutritionScreen.kt` (dòng 199–279), `NutritionLibraryViewModel.kt:255`, `RecipeDetailViewModel.kt:89`, `DashboardViewModel.kt:30`. Kiểm chứng: unit test cho calculator với 4–5 hồ sơ mẫu; grep `NutritionGoals.` trả về 0 kết quả ngoài giá trị mặc định.

**32. Hỏi:** Hỏi chiều cao, tuổi, giới tính có làm onboarding dài ra không?
**Đáp:** Có, nên không đưa vào onboarding. Onboarding hiện tại một màn hình rồi vào tập ngay, đó là điểm mạnh. Hỏi các trường này **lần đầu người dùng mở tab Dinh dưỡng**, kèm lời giải thích "để tính lượng calo phù hợp với bạn". Đến lúc đó dùng ước lượng theo cân nặng và ghi rõ "ước tính". Kiểm chứng: thời gian từ cài app đến set đầu tiên không tăng so với hiện tại.

**33. Hỏi:** Nhập món tự do khó đến đâu?
**Đáp:** Dễ hơn audit ngụ ý. `MealEntity` đã lưu tên và kcal/macro dạng số thuần, không bắt buộc khóa ngoại tới công thức. Thay đổi: sheet "Thêm nhanh" có 3 cách: (a) tìm trong bảng `foods` rồi nhập gram hoặc khẩu phần (`FoodEntity` đã có `servingSizeG`, `servingUnit`, `normalizedName` để tìm không dấu); (b) nhập tay tên + kcal (+ macro tùy chọn); (c) "Món gần đây" và "Lặp lại bữa hôm qua". Món tự tạo lưu vào `foods` với `source = "USER"` (cột `source` đã có, hiện chỉ có giá trị `SEED`). Effort M. Kiểm chứng: log một món quen trong ≤ 3 chạm; test tìm kiếm không dấu ("pho bo" ra "Phở bò").

**34. Hỏi:** 37 món so với 5.000+. Lấy dữ liệu món Việt ở đâu?
**Đáp:** Không cần 5.000. Mục tiêu 300–500 món phủ bữa ăn thường ngày: cơm, phở, bún, bánh mì, món mặn, rau, trái cây, đồ uống, đồ ăn vặt, thực phẩm tập gym. Điều quan trọng hơn số lượng là **khẩu phần quen thuộc** ("1 tô phở bò", "1 chén cơm", "1 ổ bánh mì thịt"), thứ mà app nước ngoài làm kém. Nguồn tham khảo hợp lý là bảng thành phần thực phẩm Việt Nam của Viện Dinh dưỡng, nhưng quyền sử dụng thương mại phải được xác nhận. ⚑ Cần chủ app quyết/kiểm tra pháp lý về nguồn dữ liệu. Đưa dữ liệu vào bằng file JSON trong assets thay vì nhồi thêm vào `SeedData.kt` (đã 4,6 nghìn dòng). Kiểm chứng: test seed kiểm tra kcal ≈ 4P + 4C + 9F trong sai số 15% cho mọi món.

**35. Hỏi:** Barcode thì sao?
**Đáp:** Lùi sang Phase 2. Lý do: cần quyền camera, thư viện quét, và nguồn dữ liệu trực tuyến (app hiện không có cả quyền `INTERNET`). Độ phủ sản phẩm Việt trong các cơ sở dữ liệu mở chưa rõ, phải đo thử trước khi hứa. Khi làm: quét → tra mạng → không có thì cho người dùng nhập và lưu thành món `USER`. Kiểm chứng trước khi cam kết: quét thử 50 sản phẩm ở một siêu thị VN, nếu tìm thấy dưới 40% thì hạ ưu tiên tiếp.

**36. Hỏi:** Số đo cơ thể còn thiếu gì?
**Đáp:** `MeasurementEntity` có 4 chỉ số (cân nặng, ngực, eo, bắp tay) theo `epochDay`, tức về mặt dữ liệu đã nhập lùi ngày được. Thiếu: mông, đùi, % mỡ, và ảnh tiến độ (đối thủ có). Thêm 3 cột là S. Ảnh tiến độ là M: lưu trong bộ nhớ riêng của app, **không** đưa vào cloud backup mặc định, có so sánh trước/sau dạng trượt. Ảnh cơ thể là dữ liệu nhạy cảm nhất app sẽ giữ, nên phải có trước quy tắc backup ở câu 12. Kiểm chứng: ảnh không xuất hiện trong thư viện ảnh của máy; xóa app thì ảnh mất.

### Nhánh F. Cộng đồng và HLV

**37. Hỏi:** Community giả có được phép phát hành không?
**Đáp:** Không. `SeedData.kt` (dòng 4567 trở đi) cấy 3 bài của người dùng không có thật, lượt thích chỉ là cờ cục bộ. Người dùng sẽ coi đó là lừa, và điều này có thể vi phạm chính sách của store về hành vi gây hiểu lầm. Thay đổi ở Phase 0: bỏ `FitVietDestination.Community` khỏi `BottomNavBar` (hiện là 1 trong 4 tab), xóa seed bài giả, giữ bảng và code sau cờ `BuildConfig` để dùng lại. Tab thứ tư thành **"Tiến độ"** (Diary, lịch, PR, số đo) – những thứ đã có và có giá trị nhưng đang nằm sâu. Kiểm chứng: bản release không còn đường nào dẫn tới màn Community; test điều hướng.

**38. Hỏi:** Donate thì sao?
**Đáp:** Ẩn. `hasDonated` chỉ bật một cờ, không có thanh toán. Một nút "ủng hộ" không nhận tiền vừa vô nghĩa vừa mất uy tín. Khi có Play Billing (Phase 2) thì thay bằng gói Pro hoặc "mời cà phê" thật. Đồng thời xóa hai file chết `ui/common/LockedListItem.kt` và `ui/onboarding/OnboardingComponents.kt`. Kiểm chứng: R8 và lint không báo tham chiếu hỏng; test hiện có vẫn qua.

**39. Hỏi:** Khi nào làm cộng đồng thật? Feed công khai hay bạn bè?
**Đáp:** Phase 2, và bắt đầu nhỏ: **theo dõi bạn bè + chia sẻ buổi tập**, không làm feed công khai. Feed công khai kéo theo kiểm duyệt nội dung, báo cáo vi phạm, chặn người dùng, và trách nhiệm pháp lý mà một người không kham nổi. Bước đầu không cần backend: chia sẻ ảnh buổi tập (câu 23) và chia sẻ giáo án bằng file JSON (đã có `ProgramTransfer`). Kiểm chứng ở Phase 2: tỷ lệ buổi tập được chia sẻ ra ngoài, đo qua analytics có đồng ý.

**40. Hỏi:** Chợ HLV là điểm khác biệt của đối thủ. Có sao chép không?
**Đáp:** Không sao chép chợ. Chợ hai phía cần đủ HLV lẫn học viên, cần xử lý tranh chấp và thanh toán hộ. Làm ngược lại theo Hevy Coach: **PT mang học viên sẵn có của mình vào app**. FitViet chỉ là công cụ: PT giao giáo án, xem log, nhắn nhận xét; PT tự thu tiền học viên như vẫn làm (chuyển khoản), FitViet thu phí phần mềm của PT. Không cần cấp chứng nhận HLV, không giữ tiền hộ. Đây là Phase 3.

### Nhánh G. Hệ thống UI/UX

**41. Hỏi:** Chỉ có dark theme. Light theme tốn bao nhiêu công?
**Đáp:** Nhiều hơn tưởng tượng nếu làm "đúng sách", ít hơn nếu làm thực dụng. `HrColors` là `object` hằng số (`ui/theme/Color.kt:56`) được gọi trực tiếp **902 lần**; `FitVietTheme` chỉ có `darkColorScheme`. Chuyển sang `CompositionLocal` là sửa 902 chỗ và gãy các chỗ dùng màu trong lambda vẽ Canvas. Cách thực dụng: giữ nguyên API `HrColors.X`, nhưng mỗi thuộc tính đọc từ một bảng màu đang hoạt động được giữ bằng snapshot state; đổi bảng màu là mọi nơi vẽ lại. Sửa 1 file thay vì 902 chỗ. Phần tốn công thật là **thiết kế bảng màu sáng** (lime #B7F542 trên nền trắng không đủ tương phản để làm chữ, cần tông lime đậm hơn cho chữ và giữ lime sáng cho nền nút) và rà từng màn hình. Effort L. Kiểm chứng: screenshot test (Roborazzi) cho 10 màn chính ở cả hai theme; kiểm tra tương phản ≥ 4,5:1 cho chữ thường.

**42. Hỏi:** Light theme có thật sự cần cho v1.0?
**Đáp:** Cần, nhưng xếp sau các việc về log. Lý do thực tế: phòng gym ngoài trời và giờ tập ban ngày ở VN khiến màn tối khó đọc dưới nắng; nhiều người đặt máy ở chế độ sáng cố định. Nếu Phase 1 trễ, đây là hạng mục được phép lùi sang đầu Phase 2. Tối thiểu ở v1.0: theo hệ thống + công tắc trong Settings.

**43. Hỏi:** Hàng trăm cỡ chữ viết cứng thì xử lý thế nào mà không viết lại app?
**Đáp:** 530 chỗ `.sp` viết cứng (số tôi đếm; audit ghi 782). `Type.kt` có `FitVietTypography` nhưng theo chính comment trong `Theme.kt` thì không màn hình nào dùng; các màn tự ghép `HrBody`/`HrDisplay` với số sp. Thay đổi: định nghĩa một `HrType` gồm khoảng 10 kiểu (xem mục 4.8), rồi thay dần **theo từng màn hình khi màn đó được đụng tới** vì lý do khác; ưu tiên Workout, Dashboard, Nutrition. Thêm luật lint/detekt cấm `.sp` viết cứng trong file mới. Không làm một đợt "đại tu" riêng vì rủi ro hồi quy cao mà người dùng không thấy khác biệt. Kiểm chứng: số `.sp` viết cứng giảm dần qua mỗi bản, theo dõi bằng một dòng grep trong CI.

**44. Hỏi:** Trợ năng đang ở mức nào?
**Đáp:** Thấp nhưng có nền. Có 23 `contentDescription` trên toàn app, có hỗ trợ giảm chuyển động (`ReducedMotion.kt`), `BottomNavBar` đã có `selectableGroup` và cao theo cỡ chữ, `HrBackChip` đạt 44dp. Thiếu: mô tả cho nút biểu tượng (nút ± ở `SetValueSteppers.kt`), vùng chạm tối thiểu 48dp, kiểm tra ở cỡ chữ hệ thống 1,3× và 2×, đọc số liệu biểu đồ cho TalkBack. Thay đổi: rà bằng Accessibility Scanner trên 10 màn chính, sửa theo danh sách. Effort M. Kiểm chứng: Scanner không còn lỗi vùng chạm và tương phản trên 10 màn đó; chạy được một buổi tập hoàn chỉnh bằng TalkBack.

**45. Hỏi:** Lỗi đang báo cho người dùng thế nào?
**Đáp:** Bằng Toast, 7 chỗ: 4 trong `FitVietNavHost.kt` (dòng 175, 227, 304, 335), 2 trong `SettingsScreen.kt`, 1 trong `WeeklyRecapScreen.kt`. Toast biến mất nhanh, không có nút thử lại, và audit ghi nhận có chỗ đưa `e.message` thô ra. Thay đổi: một `HrSnackbarHost` đặt ở Scaffold gốc, có hành động "Thử lại"; lỗi nghiêm trọng (restore backup hỏng, DB không mở được) dùng màn hình lỗi toàn trang; không bao giờ hiện `e.message` cho người dùng mà ghi vào crash report. Kiểm chứng: grep `Toast.makeText` = 0; test cho luồng import giáo án hỏng.

**46. Hỏi:** Điều hướng 25 đích trong một file 632 dòng có phải vấn đề?
**Đáp:** Vấn đề bảo trì, chưa phải vấn đề người dùng. Route là chuỗi (`"workout?monthlyPlanDayId={...}"`), 4 Toast xử lý lỗi nằm lẫn trong NavHost. Navigation Compose 2.8.5 đang dùng đã hỗ trợ route kiểu an toàn. Thay đổi: tách `FitVietNavHost` thành các hàm đồ thị con theo tính năng (workout, nutrition, profile...), chuyển dần sang route có kiểu khi đụng tới. Effort M, ưu tiên thấp, làm xen kẽ. Không tách module Gradle ở giai đoạn này: một dev, một module build nhanh hơn và ít nghi thức hơn. Ngoại lệ: module benchmark và baseline profile bắt buộc là module riêng.

**47. Hỏi:** Design system "Hr" lệch khỏi README của UI Handoff, và tài liệu Tier 1/2 đã mất. Theo cái nào?
**Đáp:** Theo code. `HrColors`, `HrShapes`, `Motion.kt`, `Dimens.kt` là thứ đang chạy; README trong `UI Handoff/` là bản cũ. Thay đổi: viết một trang `docs/design-system.md` mô tả token thực tế (màu, type scale mới, khoảng cách, bo góc, chuyển động) và đánh dấu `UI Handoff/README.md` là tài liệu lịch sử. Đồng thời ghi bổ sung vào `PROGRESS.md` phần redesign "Hit & Run" còn thiếu, và đánh dấu `docs/GATE_35_48_PLAN.md` là lỗi thời. Effort S.

**48. Hỏi:** Hiệu ứng nghiêng thẻ, confetti, overlay streak có đáng giữ?
**Đáp:** Giữ, đó là bản sắc. Nhưng thêm kỷ luật: mọi hiệu ứng phải tôn trọng `ReducedMotion`; hiệu ứng nghiêng đã gây lỗi cuộn một lần (PROGRESS.md ngày 25/12); và phải đo chi phí khung hình trên máy yếu (mục 5). Nếu Macrobenchmark cho thấy Dashboard rớt khung do `TiltCard`, tắt hiệu ứng trên máy có RAM thấp.

### Nhánh H. Hiệu năng

**49. Hỏi:** Audit chấm hiệu năng 3/5 mà chưa đo. Có tin được không?
**Đáp:** Không tin được theo cả hai hướng. Dấu hiệu tốt từ code: không truy vấn DB trên luồng chính, ảnh WebP giải mã ở IO có `LruCache`, danh sách lazy, R8 bật. Dấu hiệu đáng ngờ: chưa có baseline profile (Compose khởi động lạnh chậm rõ khi thiếu), Dashboard gộp 7 luồng dữ liệu, file màn hình 900–1.000 dòng. Việc đầu tiên của nhánh này là **đo**, không phải tối ưu. Xem mục 5.

**50. Hỏi:** Truy vấn nào sẽ chậm khi người dùng có 2 năm dữ liệu?
**Đáp:** `SetLogDao.observeCompletedSetBreakdown()` trả về **mọi set đã hoàn thành từ trước tới nay**, không giới hạn thời gian, và được cả `DashboardRepository` lẫn `DiaryRepository` dùng để tính toán trong bộ nhớ. Hai năm × 4 buổi/tuần × 20 set ≈ 8.000 dòng, mỗi lần bảng thay đổi lại phát lại toàn bộ. Chưa chắc đã chậm, nhưng là điểm tăng tuyến tính duy nhất tôi thấy. Ngoài ra `meals` và `measurements` không có index trên `epochDay`, `workout_sessions` không có index trên `completedAt`. Thay đổi: thêm tham số `sinceEpochMillis` cho breakdown (Dashboard chỉ cần vài tuần), thêm 3 index trong migration v27, gói `distinctUntilChanged()` ở tầng repository. Kiểm chứng: test hiệu năng với DB giả lập 10.000 set, mục tiêu ở mục 5.

**51. Hỏi:** Dung lượng cài đặt thế nào?
**Đáp:** Tài nguyên thô: 13 MB ảnh bài tập (310 file trong `res/drawable-nodpi`) và 1,9 MB font (8 file). Trong 8 font, 5 file Be Vietnam Pro và Anton chỉ còn được tham chiếu bởi `FitVietTypography` cũ trong `Type.kt`; comment trong `Theme.kt` giải thích rằng typography này vẫn cấp kiểu chữ mặc định cho các thành phần Material không tự định kiểu (AlertDialog, bottom sheet). Thay đổi: trỏ `FitVietTypography` sang `HrBody` (Archivo) rồi xóa 6 file font cũ; cần kiểm tra dấu tiếng Việt trong dialog sau khi đổi. Khi thêm bài tập mới, ảnh tăng theo, nên từ khoảng 250 bài trở đi cân nhắc tải ảnh theo nhu cầu (cần mạng, Phase 2). Kiểm chứng: so sánh kích thước AAB trước/sau bằng `bundletool` hoặc APK Analyzer.

**52. Hỏi:** Khởi động lạnh có gì đáng lo?
**Đáp:** `FitVietApp.onCreate()` tạo `AppContainer` đồng bộ; việc seed chạy bất đồng bộ (`databaseReady`), nên luồng chính không bị chặn bởi seed. Lần chạy đầu phải seed 155 bài, món ăn, công thức từ `SeedData.kt` 4,6 nghìn dòng; người dùng mới sẽ thấy shimmer trong lúc đó. Chưa có splash screen API. Thay đổi: thêm `core-splashscreen` giữ màn chờ đến khi có dữ liệu đầu tiên; đo thời gian seed lần đầu; nếu vượt 1 giây trên máy yếu thì chuyển sang DB dựng sẵn (`createFromAsset`). Kiểm chứng: Macrobenchmark `StartupTimingMetric`, tách riêng lần chạy đầu và các lần sau.

### Nhánh I. Chất lượng và vận hành

**53. Hỏi:** "Phần lớn gate chỉ kiểm bằng kotlinc" nghĩa là gì và nguy hiểm tới đâu?
**Đáp:** Nghĩa là trong quá trình phát triển, nhiều thay đổi chỉ được kiểm tra bằng biên dịch Kotlin, không qua bản build Gradle đầy đủ (KSP của Room, xử lý tài nguyên, R8). Rủi ro: lỗi truy vấn Room, lỗi keep rule của R8 (`proguard-rules.pro` chỉ có 3 dòng), lỗi tài nguyên chỉ lộ khi build thật. Đây là lý do CI là việc Phase 0 chứ không phải "làm cho đẹp". Thay đổi: GitHub Actions chạy `./gradlew testDebugUnitTest lintDebug assembleRelease` trên mỗi push; cấm merge khi đỏ. Effort S. Kiểm chứng: lần chạy CI đầu tiên xanh; nếu đỏ thì đó chính là những lỗi đang ẩn.

**54. Hỏi:** 373 unit test rồi, cần thêm loại test nào trước?
**Đáp:** Theo thứ tự giá trị trên chi phí: (1) **test migration** (mất dữ liệu là lỗi không sửa được sau khi phát hành); (2) **test DAO** với Room trong bộ nhớ cho các truy vấn có JOIN/GROUP BY trong `SetLogDao` và `WorkoutSessionDao` (hiện 0 test, mà đây là nơi tính PR, streak, khóa ngày); (3) **một test UI đầu-cuối**: onboarding → sinh plan → log 3 set → nghỉ → kết thúc → thấy trong Diary; (4) **screenshot test** cho 10 màn ở sáng/tối và cỡ chữ 1,0/1,3/2,0. Dùng Robolectric để (1)(2)(4) chạy trên JVM trong CI, không cần emulator. Effort M cho (1)(2), M cho (3), M cho (4).

**55. Hỏi:** Crash report và analytics trong một app "không có mạng" thì làm sao?
**Đáp:** Phải thêm quyền `INTERNET`, và đây là lần đầu app gửi dữ liệu ra ngoài, nên làm cẩn thận: (a) crash report bật sau khi người dùng đồng ý ở lần mở đầu, có công tắc trong Settings; (b) analytics sản phẩm chỉ gồm sự kiện ẩn danh, không có số đo cơ thể hay nội dung bữa ăn; (c) cập nhật privacy policy trước. Không có crash report thì lên store là bay mù, mà "ổn định" lại chính là điểm định vị so với đối thủ. ⚑ Cần chủ app quyết nhà cung cấp (xem câu 62, nên chọn cùng lúc với backend). Kiểm chứng: tạo crash thử ở bản nội bộ, thấy báo cáo có stack trace đã giải mã (cần tải mapping R8 lên).

**56. Hỏi:** Ký và phát hành thế nào?
**Đáp:** `build.gradle.kts` cố ý không có `signingConfig`, `versionCode = 1`, version viết tay. Thay đổi: dùng Play App Signing; khóa upload nằm ngoài repo, đọc qua biến môi trường/secret của CI; `versionCode` lấy từ số lần chạy CI; nhánh `release/*` tạo AAB và đẩy lên kênh Internal testing. Quy trình phát hành: internal → closed test 20–50 người (tài khoản cá nhân mới trên Play phải qua giai đoạn closed test trước khi được phát hành production; cần kiểm tra yêu cầu hiện hành) → production theo phần trăm. Ngoài ra còn icon launcher đang là placeholder. Effort S–M. Kiểm chứng: cài được AAB ký từ kênh internal trên máy thật.

**57. Hỏi:** Có cần detekt/ktlint không?
**Đáp:** Có, cấu hình nhẹ. Bật Android Lint với baseline (chấp nhận lỗi cũ, chặn lỗi mới), ktlint cho định dạng, detekt chỉ bật vài luật có ích (hàm quá dài, số ma thuật trong UI để bắt `.sp` viết cứng). Không bật hết rồi ngồi sửa 2.000 cảnh báo. Effort S.

### Nhánh J. Bảo mật và quyền riêng tư

**58. Hỏi:** Về pháp lý, trước khi lên store cần tối thiểu những gì?
**Đáp:** (1) Privacy policy công khai bằng tiếng Việt và tiếng Anh, có URL; (2) phần Data safety trên Play khai đúng; (3) khai báo ứng dụng sức khỏe theo yêu cầu của Play; (4) disclaimer y tế trong onboarding và Settings: app không thay thế tư vấn y khoa, nên hỏi bác sĩ trước khi tập nếu có bệnh nền; (5) "Xóa toàn bộ dữ liệu của tôi" trong app (đã có `ResetDao`, cần đưa ra Settings rõ ràng). Số đo cơ thể, cân nặng, ảnh tiến độ là dữ liệu sức khỏe và thuộc loại dữ liệu cá nhân nhạy cảm theo pháp luật VN về bảo vệ dữ liệu cá nhân; khi bắt đầu thu về máy chủ (Phase 2) thì nghĩa vụ tăng mạnh (đồng ý rõ ràng, đánh giá tác động, quyền truy cập và xóa). ⚑ Cần chủ app quyết: thuê tư vấn pháp lý trước Phase 2. Tôi không phải luật sư; phần này là danh sách việc cần hỏi, không phải ý kiến pháp lý.

**59. Hỏi:** Import file từ bên ngoài (giáo án JSON, file backup .db) có an toàn không?
**Đáp:** Có ý thức phòng vệ: import giáo án từ chối file trên 1 MB, restore backup được kiểm tra, dàn dựng, áp dụng khi khởi động lại và hoàn tác nếu Room không mở được (`BackupValidator`, `RestoreStaging`). Việc còn lại: (a) backup `.db` thô là SQLite bất kỳ, cần kiểm tra thêm phiên bản schema và chạy `PRAGMA integrity_check` trước khi nhận; (b) giới hạn độ dài chuỗi và số phần tử khi đọc JSON để tránh file độc làm treo máy; (c) thêm vài test với file hỏng có chủ đích. Effort S. Kiểm chứng: bộ file xấu (cắt cụt, schema lạ, chuỗi 10 MB) đều bị từ chối bằng thông báo rõ ràng, không crash.

**60. Hỏi:** `BootReceiver` để `exported="true"` có ổn không?
**Đáp:** Ổn. Manifest giải thích: receiver có intent-filter cho các broadcast hệ thống được bảo vệ, và code bỏ qua mọi action khác. Không có quyền nguy hiểm nào ngoài thông báo và exact alarm. Không cần làm gì thêm, chỉ ghi vào checklist bảo mật để lần rà sau không tốn công xem lại.

### Nhánh K. Backend và mô hình kiếm tiền

**61. Hỏi:** Phase 2 cần backend. Phải chuẩn bị gì ngay từ bây giờ để sau này không đau?
**Đáp:** Chuẩn bị dữ liệu. Mọi bảng dùng `@PrimaryKey(autoGenerate = true) Long`; không có `uuid`, `updatedAt`, `deletedAt`. Đồng bộ nhiều thiết bị với ID tự tăng cục bộ sẽ đụng nhau. Thêm ba cột này **trước khi phát hành v1.0** cho các bảng do người dùng tạo (`workout_sessions`, `set_logs`, `meals`, `measurements`, `monthly_plan*`, `settings`, `foods` loại USER, `reminders`) chỉ là một migration khi chưa có người dùng. Làm sau khi đã có 10.000 máy cài là một dự án riêng đầy rủi ro. Xóa thì chuyển sang xóa mềm ở các bảng này. Effort M. Kiểm chứng: test migration; mọi thao tác ghi cập nhật `updatedAt` (kiểm bằng test DAO).

**62. Hỏi:** Chọn backend nào?
**Đáp:** Đề xuất: một nền tảng Postgres có sẵn xác thực, phân quyền theo dòng và lưu trữ file (kiểu Supabase), vì dữ liệu của app là quan hệ (25 bảng Room, nhiều khóa ngoại) và Phase 3 cần truy vấn kiểu "PT xem log của 30 học viên" – việc mà CSDL quan hệ có phân quyền theo dòng làm tự nhiên. Phương án còn lại là hệ Firebase: mạnh về xác thực, crash report, analytics, thông báo đẩy; nhưng mô hình tài liệu khiến báo cáo cho PT khó hơn. Có thể kết hợp: crash report/analytics/push của một bên, dữ liệu ở bên kia, đổi lại phải quản lý hai nhà cung cấp. Cũng cần xem vị trí máy chủ so với yêu cầu pháp lý về chuyển dữ liệu ra nước ngoài. ⚑ Cần chủ app quyết (chi phí, kinh nghiệm sẵn có, pháp lý). Trước khi quyết, làm một bản thử 2–3 ngày: đăng nhập + đồng bộ riêng bảng `measurements`.

**63. Hỏi:** Mô hình đồng bộ thế nào để vẫn offline-first?
**Đáp:** Room vẫn là nguồn sự thật trên máy. Đồng bộ chạy nền bằng WorkManager: đẩy các dòng có `updatedAt` mới hơn mốc lần trước, kéo thay đổi về, xung đột thì bản ghi sửa sau cùng thắng theo từng dòng (đủ cho dữ liệu một người dùng trên vài thiết bị). Đăng nhập là **tùy chọn**: không tài khoản vẫn dùng đủ như hiện tại. Bước chuyển từ "khách" sang "có tài khoản" phải tải toàn bộ dữ liệu cũ lên. Effort L–XL. Kiểm chứng: test hai thiết bị (sửa ngoại tuyến ở cả hai, rồi nối mạng) không mất và không nhân đôi buổi tập.

**64. Hỏi:** Thu tiền bằng gì mà không lặp lại sai lầm paywall của đối thủ?
**Đáp:** Cam kết công khai: **ghi log, rest timer, lịch sử, generator cơ bản, sao lưu file, xuất dữ liệu miễn phí mãi mãi**. Gói Pro bán thứ có chi phí vận hành hoặc giá trị nâng cao: đồng bộ đám mây nhiều thiết bị, phân tích nâng cao (xu hướng 1RM, khối lượng theo nhóm cơ dài hạn), video kỹ thuật, tùy biến generator sâu, sau này là trợ lý AI. Giá tham chiếu: Hevy Pro khoảng $2,99/tháng, $23,99/năm; Fitness Online $6,99/tháng. Đề xuất khởi điểm: 39.000 đ/tháng, 299.000 đ/năm, 699.000 đ trọn đời; dùng thử 14 ngày. Thanh toán qua Play Billing (bắt buộc với hàng hóa số trên Play). ⚑ Cần chủ app quyết về giá và có bán gói trọn đời hay không. Không gắn quảng cáo: làm hỏng trải nghiệm trong lúc tập và doanh thu ở quy mô nhỏ không đáng.

**65. Hỏi:** Có làm "AI dựng giáo án" như đối thủ không?
**Đáp:** Không ở Phase 1–2. Generator theo luật của FitViet (`MonthlyPlanGenerator`) cho kết quả kiểm soát được, chạy offline, miễn phí cho mỗi lần sinh, và có test. Chat AI tốn tiền mỗi tin nhắn (đối thủ phải giới hạn số tin), cần mạng, và có rủi ro đưa lời khuyên sai về sức khỏe. Cái đáng làm trước là **làm cho generator có cảm giác thông minh**: giải thích vì sao chọn bài này, vì sao tuần này deload, và điều chỉnh theo phản hồi "quá nặng/quá nhẹ". Nếu sau này làm AI: dùng mô hình ngôn ngữ để hiểu yêu cầu bằng lời rồi gọi generator hiện có, không để nó tự bịa giáo án. ⚑ Cần chủ app quyết ở Phase 2 trở đi (ngân sách API).

### Nhánh L. B2B / Enterprise

**66. Hỏi:** Sản phẩm B2B nhỏ nhất bán được là gì?
**Đáp:** "FitViet Coach" cho PT tự do: (1) PT mời học viên bằng mã/QR; (2) PT soạn giáo án trên web hoặc trong app và giao cho học viên; (3) PT xem log, PR, mức tuân thủ theo tuần của từng học viên; (4) nhận xét theo buổi tập. Chưa cần chat thời gian thực (đã có Zalo), chưa cần thanh toán hộ, chưa cần chi nhánh. Giá tham chiếu Hevy Coach khoảng $25/tháng; với PT ở VN cần mức thấp hơn nhiều và tính theo số học viên. ⚑ Cần chủ app quyết về giá B2B sau khi phỏng vấn PT.

**67. Hỏi:** Làm sao biết PT ở VN có trả tiền trước khi bỏ 4–6 tháng ra làm?
**Đáp:** Kiểm chứng trước khi viết code. Trong Phase 1–2: phỏng vấn 10–15 PT và 3–5 chủ phòng gym nhỏ; hỏi họ đang giao bài và theo dõi học viên bằng gì (nhiều khả năng là Zalo + Excel + giấy), điều gì mất thời gian nhất. Thử nghiệm không cần backend: PT xuất giáo án JSON gửi học viên qua Zalo (đã có `ProgramTransfer`), học viên gửi lại ảnh recap tuần. Nếu có ít nhất 5 PT dùng cách thủ công này liên tục 4 tuần và nói sẵn sàng trả tiền, mới bắt đầu Phase 3. ⚑ Cần chủ app quyết: đây là việc của chủ app, không phải việc code.

**68. Hỏi:** Phòng gym chuỗi (kiểu CITIGYM, California) có phải mục tiêu không?
**Đáp:** Không phải lúc này. Chuỗi lớn đã có app riêng và cần tích hợp hệ thống hội viên, đặt lớp, kiểm soát ra vào, hợp đồng, SLA, đội hỗ trợ. Một dev không đáp ứng được. Mục tiêu thực tế theo thứ tự: PT tự do → phòng gym độc lập 1–3 cơ sở (bảng điều khiển chủ phòng xem các PT của mình, gắn logo phòng trong app) → mới tính đến chuỗi. White-label thành app riêng cho từng phòng là việc nặng về vận hành (mỗi khách một bản build, một trang store), chỉ làm khi có hợp đồng trả trước.

**69. Hỏi:** Về kỹ thuật, enterprise cần thêm gì ngoài tính năng?
**Đáp:** Vai trò và phân quyền theo dòng ở backend (học viên chỉ thấy dữ liệu mình; PT chỉ thấy học viên đã đồng ý chia sẻ, và học viên thu hồi được bất cứ lúc nào), nhật ký truy cập dữ liệu học viên, xuất và xóa dữ liệu theo yêu cầu, sao lưu máy chủ có kiểm tra khôi phục, trang trạng thái, quy trình xử lý sự cố, điều khoản dịch vụ và thỏa thuận xử lý dữ liệu cho khách doanh nghiệp. Bảng điều khiển web là một codebase thứ hai. Tổng thể là XL, cần dừng thêm tính năng B2C trong thời gian đó, hoặc cần thêm người. ⚑ Cần chủ app quyết: tiếp tục một mình hay tìm người làm cùng/vốn ở mốc này.

**70. Hỏi:** Câu hỏi cuối: nếu chỉ có 3 tháng buổi tối và cuối tuần, cắt gì?
**Đáp:** Làm trọn Phase 0, rồi từ Phase 1 chỉ lấy: workout player dạng bảng + thông báo hết giờ nghỉ, buổi tập trống + log lùi ngày, nhập món tự do + khoảng 150 món Việt, cột đồng bộ (`uuid`/`updatedAt`), baseline profile, test migration, và phát hành closed test. Lùi lại: light theme, Health Connect, video, 250 bài, ảnh tiến độ, type scale toàn app. Một bản v1.0 hẹp mà chắc, có người dùng thật phản hồi, có giá trị hơn bản đủ tính năng không bao giờ ra mắt.

---

## 3. Roadmap theo phase

### Phase 0 — Sửa lỗi niềm tin (1–2 tuần; với thời gian bán chuyên nên tính 2–3 tuần)

| ID | Mục tiêu | Thay đổi | File/module | Effort | Phụ thuộc | Tiêu chí nghiệm thu |
|---|---|---|---|---|---|---|
| P0-1 | Không mất vị trí buổi tập khi app bị kill | `findOpenSession()`, `resumeSession()`, dựng lại state từ `set_logs`; thẻ "Tiếp tục buổi tập" trên Dashboard | `WorkoutSessionDao`, `WorkoutRepository`, `WorkoutViewModel`, `DashboardScreen/ViewModel` | M | – | Test VM: kill sau 3 set → tiếp tục ở set 4, vẫn 1 session. Máy thật với "Don't keep activities" |
| P0-2 | Không tạo session rác; đóng session mồ côi trung thực | Tạo session khi ghi set đầu tiên; tự đóng session mở > 12 giờ có set; cột `endedEarly`; dọn session rỗng trong migration v27 | `WorkoutViewModel.persistSet`, `WorkoutRepository`, `FitVietDatabase` (v27) | S–M | P0-1 | Mở/thoát 5 lần → 0 dòng session. Test migration 26→27 |
| P0-3 | Không có tính năng giả | Bỏ tab Community, xóa seed bài giả, ẩn Donate; tab thứ tư = "Tiến độ"; xóa 2 file chết; đổi nút chia sẻ sau buổi tập sang share sheet | `BottomNavBar`, `FitVietDestination`, `FitVietNavHost`, `SeedData`, `ProfileScreen`, `SessionFinishedContent`, `ShareComposerOverlay` | S–M | – | Bản release không còn đường tới Community/Donate; test hiện có vẫn xanh |
| P0-4 | Mục tiêu dinh dưỡng theo người dùng | Hồ sơ cơ thể (hỏi khi mở tab Dinh dưỡng lần đầu), Mifflin–St Jeor, lưu target trong Settings, bỏ `NutritionGoals` cố định | `NutritionTargetsCalculator`, `NutritionCalculator`, `SettingsEntity` (v27), `NutritionScreen`, `NutritionLibraryViewModel`, `RecipeDetailViewModel`, `DashboardViewModel`, `ProfileEdit*` | M | chung migration v27 với P0-2 | Unit test 5 hồ sơ mẫu; grep `NutritionGoals.` = 0 ngoài mặc định |
| P0-5 | Build thật trên mỗi thay đổi | GitHub Actions: unit test, lint (có baseline), `assembleRelease` | `.github/workflows/ci.yml`, `lint-baseline.xml` | S | – | CI xanh trên nhánh chính; đỏ thì chặn merge |
| P0-6 | Ký và đánh số bản phát hành | Signing qua biến môi trường, `versionCode` từ CI, icon launcher thật | `app/build.gradle.kts`, `res/mipmap*` | S | P0-5 | AAB đã ký cài được từ kênh Internal testing |
| P0-7 | Quy tắc backup đúng mức | `dataExtractionRules` + `fullBackupContent`; bỏ xóa dữ liệu khi downgrade, thay bằng màn hình lỗi | `AndroidManifest.xml`, `res/xml/`, `FitVietDatabase` | S | – | Thử `bmgr backupnow` → cài lại → restore; mở DB bản mới bằng app cũ không mất dữ liệu |
| P0-8 | Tối thiểu pháp lý | Privacy policy (vi/en, có URL), disclaimer y tế, màn giấy phép, "Xóa toàn bộ dữ liệu" rõ ràng | `SettingsScreen`, `OnboardingScreen`, strings, trang web tĩnh | S–M | ⚑ rà pháp lý | Đủ thông tin điền Data safety trên Play |
| P0-9 | Không khoe tính năng làm dở | Ẩn công tắc lb/in; ghi nhãn "Beta" cho tiếng Anh | `SettingsScreen`, `ProfileScreen` | S | – | Không còn màn nào hiện đơn vị lẫn lộn |

### Phase 1 — B2C v1.0 đủ cạnh tranh (khoảng 8–10 tuần toàn thời gian; bán chuyên thì 4–5 tháng)

| ID | Mục tiêu | Thay đổi | File/module | Effort | Phụ thuộc | Tiêu chí nghiệm thu |
|---|---|---|---|---|---|---|
| P1-1 | Log nhanh ngang app đầu ngành | Workout player dạng bảng set (mục 4.1): số buổi trước, sửa set cũ, thêm/bớt set, bỏ qua/nhảy/thêm bài | `WorkoutStraightScreens`, `WorkoutViewModel`, `WorkoutModels`, `SetValueSteppers` | L | P0-1 | 1 chạm cho set giữ gợi ý, ≤ 3 chạm khi đổi tạ; test VM cho từng hành động |
| P1-2 | Biết hết giờ nghỉ khi app ở nền | Alarm chính xác + thông báo rung tại `restDeadline`, hủy khi bỏ qua | `WorkoutViewModel`, `reminders/` (tái dùng), `RestContent` | S–M | – | Khóa màn hình lúc nghỉ, thông báo lệch < 2 giây |
| P1-3 | Tập tự do và log lùi ngày | "Buổi tập trống", "Thêm buổi đã qua", "Lưu thành mẫu" | `WorkoutViewModel`, `NoSessionTodayContent`, `DiaryScreen`, `WorkoutCalendarScreen`, `WorkoutRepository` | M–L | P1-1 | Ngày nghỉ vẫn tập được; buổi lùi ngày tính đúng streak/PR |
| P1-4 | Dùng được superset; thêm tiện ích tạ đòn | Ghép superset ở chi tiết ngày; máy tính bánh tạ; set khởi động (`isWarmup`) | `ui/monthlyplan`, `MonthlyPlanExerciseEntity`, `ProgramDayWorkoutPlanner`, `domain/` mới, `SetLogEntity` | M | P1-1 | Test planner; warm-up không tính vào volume/PR |
| P1-5 | Đếm calo dùng được hằng ngày | Sheet "Thêm nhanh": tìm món + khẩu phần, nhập tay, món gần đây, lặp lại bữa trước; món `USER` | `NutritionScreen`, `ui/nutrition/library`, `FoodDao`, `MealDao`, `NutritionRepository` | M | P0-4 | ≤ 3 chạm cho món quen; tìm không dấu |
| P1-6 | Dữ liệu món Việt | 300–500 món có khẩu phần quen thuộc, nạp từ JSON trong assets | `data/local/seed`, assets, `DatabaseSeeder` | M–L (phần lớn là nhập liệu) | ⚑ nguồn dữ liệu | Test kcal ≈ 4P+4C+9F (±15%) |
| P1-7 | Thư viện bài tập đủ dùng | ~250 bài, bài tự tạo (`isCustom`), mô tả kỹ thuật và lỗi thường gặp | `SeedData`/assets, `ExerciseEntity`, `ui/exercise`, `ui/handbook` | L (nhập liệu) | ⚑ giấy phép ảnh | Bài tự tạo dùng được ở generator, swap, lịch sử |
| P1-8 | Tab Giáo án không còn nghèo | 12–15 giáo án đặt tên, mỗi cái là một bộ tham số cho generator | `SeedData`, `ProgramsListScreen`, `MonthlyPlanGenerator` (chỉ thêm test) | M | – | Mỗi giáo án sinh plan hợp lệ cho gym và home |
| P1-9 | Số đo đầy đủ hơn | Thêm mông, đùi, % mỡ; ảnh tiến độ lưu riêng, so sánh trước/sau | `MeasurementEntity`, `ProfileScreen`, bộ nhớ trong | M | P0-7 | Ảnh không vào thư viện máy, không vào cloud backup |
| P1-10 | Kết nối hệ sinh thái sức khỏe | Health Connect: ghi buổi tập, đọc/ghi cân nặng | module/gói mới `health/`, `SettingsScreen` | M | P0-8 | Buổi tập hiện ở app sức khỏe khác; thu hồi quyền không crash |
| P1-11 | Nền UI: lỗi, type, trợ năng, light theme | `HrSnackbarHost`; `HrType` + áp vào Workout/Dashboard/Nutrition; rà Accessibility Scanner 10 màn; bảng màu sáng | `ui/theme/*`, `ui/common/*`, các màn chính | L | – | Toast = 0; Scanner sạch trên 10 màn; screenshot test 2 theme × 3 cỡ chữ |
| P1-12 | Sẵn sàng cho đồng bộ | Thêm `uuid`, `updatedAt`, `deletedAt` + xóa mềm cho bảng người dùng; 3 index; giới hạn thời gian cho breakdown | entity + DAO liên quan, `FitVietDatabase` (v28) | M | trước khi phát hành | Test migration; test DAO xác nhận `updatedAt` đổi khi ghi |
| P1-13 | Đo và đạt mục tiêu hiệu năng | Module `:macrobenchmark` + `:baselineprofile`, splash screen, dọn font | module mới, `MainActivity`, `Type.kt`, `res/font` | M | P0-5 | Đạt ngưỡng ở mục 5 trên máy tham chiếu |
| P1-14 | Lưới an toàn test | Test migration, test DAO (Robolectric), 1 test UI đầu-cuối, screenshot test | `app/src/test`, `app/src/androidTest` | M–L | P0-5 | Tất cả chạy trong CI |
| P1-15 | Nhìn thấy lỗi ngoài thực địa | Crash report có đồng ý, tải mapping R8; mã hóa file backup bằng mật khẩu | `FitVietApp`, `SettingsScreen`, `data/backup` | M | ⚑ nhà cung cấp, P0-8 | Crash thử hiện đúng stack trace; file backup mã hóa không mở được bằng SQLite |
| P1-16 | Phát hành | Internal → closed test 20–50 người → production theo phần trăm; trang store, ảnh chụp, mô tả | Play Console | M | tất cả mục trên ở mức tối thiểu | Tỷ lệ phiên không crash ≥ 99,5% trong closed test |

### Phase 2 — Tăng trưởng và kiếm tiền (khoảng 3 tháng)

| ID | Mục tiêu | Thay đổi | File/module | Effort | Phụ thuộc | Tiêu chí nghiệm thu |
|---|---|---|---|---|---|---|
| P2-1 | Tài khoản tùy chọn | Đăng nhập Google/email; chế độ khách vẫn đầy đủ | lớp `auth/` mới, `AppContainer` | M | ⚑ backend | Khách → có tài khoản không mất dữ liệu |
| P2-2 | Đồng bộ đám mây | WorkManager, đẩy/kéo theo `updatedAt`, sửa sau cùng thắng | lớp `sync/` mới, mọi repository ghi | L–XL | P1-12, P2-1 | Test 2 thiết bị không mất, không nhân đôi |
| P2-3 | Gói Pro | Play Billing, màn hình gói, kiểm tra quyền lợi; cam kết phần miễn phí | lớp `billing/` mới, `ProfileScreen` | M–L | P2-1, ⚑ giá | Mua, khôi phục, hủy hoạt động với tài khoản test |
| P2-4 | Video kỹ thuật | 40–60 clip ngắn, tải theo nhu cầu, cache | `ExerciseMedia`, lưu trữ trên mạng | L (chủ yếu là sản xuất nội dung) | ⚑ nguồn video, backend | Clip ≤ 300 KB, phát mượt, không có mạng thì rơi về ảnh |
| P2-5 | Barcode | Quét, tra trực tuyến, không có thì tạo món `USER` | `ui/nutrition`, quyền camera | M | thử độ phủ 50 sản phẩm | Tỷ lệ tìm thấy được công bố trung thực |
| P2-6 | Rest timer thường trực | Thông báo đếm ngược có nút "Xong set" | service mới, manifest | M | P1-2, rà chính sách Play | Hoạt động khi khóa màn hình trên Android 9–mới nhất |
| P2-7 | Chia sẻ thật | Theo dõi bạn bè, chia sẻ buổi tập/giáo án bằng liên kết; có báo cáo và chặn | `ui/community` (bật lại), backend | L | P2-2 | Không có nội dung giả; có luồng báo cáo vi phạm |
| P2-8 | Quốc tế hóa đầy đủ | Nội dung tiếng Anh, `UnitFormatter` cho lb/in | `SeedData`/assets, mọi màn hiện số đo | M–L | – | Luồng chính bằng tiếng Anh không lộ tiếng Việt |
| P2-9 | Generator "thông minh" hơn | Giải thích lựa chọn, phản hồi nặng/nhẹ, tự ghép superset, analytics nâng cao | `MonthlyPlanGenerator`, `LoadCalculator`, `ui/diary` | M–L | – | Test generator; người dùng thấy lý do của mỗi điều chỉnh |
| P2-10 | Widget và tiện ích | Widget "buổi hôm nay"/streak, lối tắt nhanh | Glance, manifest | M | – | Widget cập nhật sau khi hoàn thành buổi tập |

### Phase 3 — B2B: PT và phòng gym (4–6 tháng; chỉ bắt đầu sau khi câu 67 có kết quả tích cực)

| ID | Mục tiêu | Thay đổi | File/module | Effort | Phụ thuộc | Tiêu chí nghiệm thu |
|---|---|---|---|---|---|---|
| P3-1 | Vai trò và quan hệ PT–học viên | Vai trò, lời mời bằng mã/QR, đồng ý chia sẻ có thể thu hồi, phân quyền theo dòng | backend, `auth/`, màn hình mới | L | P2-1, P2-2 | Test phân quyền: PT không đọc được dữ liệu người chưa đồng ý |
| P3-2 | PT giao giáo án | Soạn và giao giáo án, học viên nhận như một monthly plan | tái dùng `ProgramTransfer`, `MonthlyPlanRepository`, backend | L | P3-1 | Giáo án giao đến máy học viên, tập offline được |
| P3-3 | PT theo dõi học viên | Bảng điều khiển web: mức tuân thủ, PR, khối lượng, nhận xét theo buổi | codebase web mới | XL | P3-1 | PT xem 30 học viên, tải trang < 2 giây |
| P3-4 | Thu tiền B2B | Gói theo số học viên, hóa đơn | cổng thanh toán, backend | L | ⚑ giá, ⚑ pháp nhân | Chu kỳ thanh toán đầu tiên với khách thử nghiệm |
| P3-5 | Phòng gym nhỏ | Tổ chức nhiều PT, bảng điều khiển chủ phòng, logo phòng trong app | backend, web, theming | XL | P3-3 | 1 phòng gym thí điểm dùng 8 tuần |
| P3-6 | Sẵn sàng vận hành doanh nghiệp | Nhật ký truy cập, xuất/xóa dữ liệu, sao lưu có diễn tập khôi phục, trang trạng thái, điều khoản và thỏa thuận xử lý dữ liệu | backend, pháp lý | L | ⚑ pháp lý | Diễn tập khôi phục thành công; có tài liệu ký với khách |

---

## 4. Đề xuất UI/UX theo màn hình

### 4.1. Workout player

Hiện tại (`WorkoutStraightScreens.kt`): ảnh bài tập, chấm tiến độ, một thẻ set hiện tại, danh sách set xong chỉ để xem.

Đề xuất:
- **Thanh trên:** tên buổi, thời gian đã tập, tiến độ "5/14 set"; chạm vào mở danh sách bài của buổi (nhảy tới bài, bỏ qua, đổi thứ tự bằng kéo thả, thêm bài).
- **Thân màn hình là bảng set** của bài hiện tại, mỗi set một hàng: số set · "Lần trước 60 × 8" (chữ mờ) · ô kg · ô reps · nút tích lớn. Hàng đang làm được phóng to với nút ± như hiện có. Set đã xong chạm vào là sửa được.
- **Một nút chính ở đáy** "Xong set 3", trong vùng ngón cái, cao tối thiểu 56dp. Giữ nguyên hành vi 1 chạm khi theo gợi ý.
- **Ảnh/clip bài tập thu gọn** thành dải ngang phía trên, chạm để mở rộng; người đã quen bài không mất nửa màn hình cho ảnh.
- **Nghỉ:** không chuyển hẳn sang màn khác mà là thanh đếm ngược dính ở đáy (±15 giây, bỏ qua), bảng set vẫn hiện để sửa. Hết giờ: rung + âm ngắn + thông báo nếu app ở nền.
- **Dòng giải thích gợi ý** dưới tên bài: "Lần trước 60 × 8 → hôm nay 62,5 × 8".
- **Chạm vào số kg** của bài tạ đòn mở máy tính bánh tạ.
- **Thoát giữa chừng:** hộp thoại có ba lựa chọn rõ ràng: Tiếp tục tập · Kết thúc và lưu · Hủy buổi tập (xóa).
- Kiểm chứng: đo số chạm; thử một tay trên màn 360×640; thử cỡ chữ 1,3×.

### 4.2. Onboarding

Giữ nguyên tinh thần một màn hình rồi vào tập (đây là lợi thế). Thêm:
- Dòng disclaimer y tế ngắn và liên kết privacy policy ở chân màn.
- Lựa chọn "Tôi đã có giáo án riêng" → bỏ qua generator, vào thẳng buổi tập trống hoặc import JSON.
- Sau khi sinh plan: hiện tóm tắt 1 màn ("PPL 4 buổi/tuần, 4 tuần, tuần 4 giảm tải") với nút "Bắt đầu buổi đầu tiên" và "Xem trước", thay vì vào thẳng set đầu khi người dùng có thể chưa ở phòng gym.
- Xin quyền thông báo đúng lúc: sau buổi tập đầu tiên, kèm lý do ("nhắc lịch tập và báo hết giờ nghỉ"), không xin ngay lúc mở app.

### 4.3. Home (Dashboard)

`DashboardScreen.kt` 940 dòng, đã có các công tắc ẩn/hiện thẻ trong Settings. Đề xuất thứ bậc:
1. Thẻ **"Tiếp tục buổi tập"** nếu có session mở (P0-1); nếu không thì thẻ **Hôm nay** với một nút chính.
2. Dải tuần (đã tập / hôm nay / sắp tới) và streak.
3. Tối đa 2 thẻ phụ mặc định (gợi ý, dinh dưỡng hôm nay); phần còn lại chuyển sang tab "Tiến độ".
- Tách file thành các composable theo thẻ để mỗi thẻ có preview và screenshot test riêng.
- Ngày nghỉ: thẻ Hôm nay hiện "Ngày nghỉ" kèm hai hành động "Tập tự do" và "Dời buổi sang hôm nay".

### 4.4. Chi tiết bài tập

Đã có các tab (Cách tập, Tiến bộ...) và nhớ tab qua xoay màn hình. Đề xuất:
- Trên cùng: media (clip nếu có, không thì 2 ảnh crossfade) với nút phát lại chậm.
- "Lỗi thường gặp" và "Cảm nhận cơ" dạng gạch đầu dòng ngắn, đặt trước phần hướng dẫn dài.
- Tab Tiến bộ: biểu đồ 1RM ước tính, bảng 5 buổi gần nhất, PR.
- Hành động: "Thêm vào buổi hôm nay" (đã có), "Bài thay thế" (cùng nhóm cơ, khác dụng cụ), "Ghi chú riêng" (ví dụ: chỉnh ghế nấc 4).

### 4.5. Ghi dinh dưỡng

- Nút "+" cho từng bữa mở sheet **Thêm nhanh**: ô tìm kiếm đặt tiêu điểm sẵn, bên dưới là "Gần đây" và "Hay dùng".
- Chọn món → chọn khẩu phần bằng chip ("1 tô", "½ tô", "100 g") hoặc nhập gram; hiện ngay kcal/macro sẽ cộng thêm.
- "Lặp lại bữa sáng hôm qua" một chạm.
- Vòng calo dùng mục tiêu cá nhân; chạm vào vòng để sửa mục tiêu.
- Vượt mục tiêu thì đổi màu trung tính, không dùng màu đỏ cảnh báo để tránh cảm giác bị phán xét.

### 4.6. Trạng thái rỗng và lỗi

- Mỗi trạng thái rỗng gồm: một câu nói rõ vì sao trống + **một hành động chính**. Ví dụ Diary: "Chưa có buổi tập nào" → "Bắt đầu buổi đầu tiên"; Số đo: "Thêm cân nặng hôm nay".
- Chuẩn hóa thành một component `HrEmptyState(icon, title, body, action)` thay cho khoảng 23 kiểu tự làm.
- Lỗi: `HrSnackbarHost` có "Thử lại"; lỗi nặng dùng màn hình riêng có "Gửi báo cáo lỗi" và "Khôi phục từ bản sao lưu".
- Shimmer chỉ hiện nếu tải lâu hơn khoảng 150 ms, tránh nháy.

### 4.7. Light theme

- Bảng màu sáng: nền trắng ngà, bề mặt xám rất nhạt; lime sáng giữ cho nền nút và điểm nhấn; chữ và biểu tượng trên nền sáng dùng tông lime/olive đậm để đạt tương phản.
- Mặc định theo hệ thống; Settings có Sáng / Tối / Theo hệ thống.
- Biểu đồ, confetti, overlay streak phải có bản màu cho nền sáng.
- Kiểm tra dưới nắng thật trên máy tầm trung, không chỉ trong giả lập.

### 4.8. Type scale và trợ năng

Đề xuất `HrType` (thay cho số sp viết cứng):

| Token | Font | Cỡ / dòng | Dùng cho |
|---|---|---|---|
| displayXL | Bricolage 800 | 56 / 60 | Số đếm ngược, số lớn trong buổi tập |
| displayL | Bricolage 800 | 36 / 40 | Số liệu nổi bật |
| titleL | Bricolage 800 | 26 / 32 | Tiêu đề màn hình |
| titleM | Bricolage 800 | 20 / 26 | Tiêu đề thẻ |
| titleS | Archivo 700 | 16 / 22 | Tiêu đề mục, tên bài tập |
| bodyL | Archivo 400 | 16 / 24 | Nội dung chính |
| bodyM | Archivo 400 | 14 / 20 | Nội dung phụ |
| labelL | Archivo 600 | 14 / 18 | Nút |
| labelM | Archivo 600 | 12 / 16 | Chip, nhãn |
| caption | Archivo 500 | 11 / 14 | Chú thích (cỡ nhỏ nhất được phép) |

- Không dùng cỡ dưới 11sp (hiện `labelSmall` là 9sp).
- Mọi vùng chạm ≥ 48dp; nút ± trong buổi tập ≥ 56dp.
- Mọi nút biểu tượng có `contentDescription`; biểu đồ có mô tả bằng chữ cho TalkBack.
- Kiểm tra ở cỡ chữ hệ thống 1,3× và 2,0×: không cắt chữ, không chồng lấn; `HrAutoShrinkText` chỉ dùng cho số lớn, không dùng cho nội dung đọc.
- Dấu tiếng Việt: kiểm tra chiều cao dòng với chữ hoa có dấu chồng (ví dụ "Ễ", "Ẩ") ở các token tiêu đề.

---

## 5. Hiệu năng

Chưa có số đo nào. Bước đầu tiên là đo trên **hai máy tham chiếu**: một máy yếu (cỡ Android 9, màn 360×640 như lần audit ngày 24/12) và một máy tầm trung hiện hành. Các ngưỡng dưới đây là mục tiêu đề xuất; nếu số đo ban đầu cách quá xa thì điều chỉnh mục tiêu trước khi cam kết.

| Chỉ số | Mục tiêu | Cách đo |
|---|---|---|
| Khởi động lạnh tới khung hình đầu (TTID), máy tầm trung | ≤ 700 ms | Macrobenchmark `StartupTimingMetric`, `StartupMode.COLD`, có baseline profile |
| Khởi động lạnh, máy yếu | ≤ 1.500 ms | như trên |
| Tới lúc hiện đủ nội dung Dashboard (TTFD) | ≤ 1.200 ms tầm trung / ≤ 2.500 ms máy yếu | gọi `reportFullyDrawn()` khi thẻ Hôm nay có dữ liệu |
| Lần chạy đầu tiên (có seed) | thêm ≤ 1.000 ms so với các lần sau | Macrobenchmark với dữ liệu app đã xóa |
| Lợi ích của baseline profile | cải thiện khởi động ≥ 20% | so `CompilationMode.None` với `Partial(BaselineProfileMode.Require)` |
| Khung hình khi cuộn Dashboard, Diary, thư viện bài tập | P50 ≤ 8 ms, P90 ≤ 16 ms, P99 ≤ 32 ms; khung giật < 5% | Macrobenchmark `FrameTimingMetric` với kịch bản cuộn UiAutomator |
| Phản hồi khi bấm "Xong set" | khung hình kế tiếp hiện trạng thái mới (< 100 ms cảm nhận) | `FrameTimingMetric` + `TraceSectionMetric` quanh `completeCurrentSet` |
| Ghi một set vào DB | P95 ≤ 20 ms | test đo thời gian trên thiết bị, DB có 10.000 set |
| Truy vấn dữ liệu Dashboard với 2 năm dữ liệu (≈ 400 buổi, 8.000–10.000 set) | lần phát đầu ≤ 100 ms máy tầm trung / ≤ 250 ms máy yếu | DB giả lập + trace section trong `DashboardRepository.observe()` |
| Lịch sử một bài tập (`observeHistoryForExercise`) | ≤ 30 ms | như trên; xem kế hoạch truy vấn bằng `EXPLAIN QUERY PLAN` |
| Kích thước tải về (AAB, sau khi Play tách) | ≤ 20 MB ở v1.0 | `bundletool get-size total`, số liệu trên Play Console |
| Bộ nhớ trong buổi tập 60 phút | không tăng đều (không rò rỉ); PSS ổn định | Android Studio Profiler, LeakCanary ở bản debug |
| Pin trong buổi tập 60 phút màn hình sáng | ghi nhận mức cơ sở, không có wakelock ngoài ý muốn | Battery Historian / thống kê pin của hệ thống |
| Tỷ lệ phiên không crash | ≥ 99,5% (closed test), ≥ 99,8% (production) | crash report, Android vitals |
| ANR | < 0,2% phiên | Android vitals |

Việc cần làm để đo được:
1. Thêm module `:macrobenchmark` và `:baselineprofile` (plugin `androidx.baselineprofile`); kịch bản sinh profile: khởi động → Dashboard → mở buổi tập → log 2 set → mở Diary → mở thư viện bài tập.
2. Thêm build type `benchmark` (như release nhưng ký bằng khóa debug, không debuggable).
3. Bọc các điểm nóng bằng `trace("...")`: `DashboardRepository.observe`, `MonthlyPlanGenerator.generate`, `completeCurrentSet`, giải mã ảnh trong `ExerciseMedia`.
4. Viết công cụ tạo DB giả lập 2 năm dữ liệu (dùng cho cả test hiệu năng lẫn screenshot).
5. Bật báo cáo Compose compiler (độ ổn định tham số) cho `DashboardScreen` và `ProgramsListScreen`; sửa các tham số không ổn định (danh sách thường, lambda tạo mới mỗi lần vẽ) ở những chỗ đo được là giật.
6. Chạy benchmark trong CI ở mức kiểm tra khói (emulator), còn số liệu chính thức lấy từ máy thật trước mỗi bản phát hành và ghi vào `docs/perf/`.

Các tối ưu đã biết nên làm, theo thứ tự: baseline profile → giới hạn thời gian cho `observeCompletedSetBreakdown` + index → splash screen → dọn font → rà hiệu ứng nghiêng/confetti trên máy yếu → DB dựng sẵn nếu seed lần đầu chậm.

---

## 6. Rủi ro và các quyết định còn mở

### 6.1. Quyết định cần chủ app (⚑)

| # | Quyết định | Đề xuất của tôi | Cần trước mốc | Hệ quả nếu chậm |
|---|---|---|---|---|
| 1 | Nhóm người dùng ưu tiên (câu 3) | Người tập gym 18–35, mới đến trung cấp | Phase 1 | Nội dung làm ra lệch hướng |
| 2 | Có làm iOS không (câu 4) | Chưa, cho tới khi Android có 10.000 MAU | Cuối Phase 2 | Không ảnh hưởng sớm |
| 3 | Video bài tập: tự quay hay mua bản quyền (câu 26) | Tự quay 40–60 bài chính nếu có người mẫu và phòng tập; nếu không thì mua | Phase 2 | Khoảng cách cảm nhận với đối thủ còn nguyên |
| 4 | Giấy phép ảnh bài tập hiện có cho mục đích thương mại (câu 27) | Rà lại `licenses/` từng nguồn trước khi thu tiền | Trước phát hành | Rủi ro bị gỡ khỏi store |
| 5 | Nguồn dữ liệu món Việt và quyền sử dụng (câu 34) | Xác nhận quyền dùng bảng thành phần thực phẩm VN, hoặc tự biên soạn từ nhãn sản phẩm | P1-6 | Dinh dưỡng vẫn chỉ 37 món |
| 6 | Nhà cung cấp crash report/analytics (câu 55) | Chọn cùng lúc với backend, bật có đồng ý | P1-15 | Phát hành mà không thấy lỗi thực địa |
| 7 | Tư vấn pháp lý về dữ liệu sức khỏe (câu 58) | Thuê rà một lần trước Phase 2 | Trước khi thu dữ liệu về máy chủ | Rủi ro pháp lý khi có tài khoản |
| 8 | Backend (câu 62) | Nền tảng Postgres có auth + phân quyền theo dòng; thử 2–3 ngày trước khi quyết | Đầu Phase 2 | Chặn toàn bộ Phase 2 và 3 |
| 9 | Giá gói Pro và có bán trọn đời không (câu 64) | 39.000 đ/tháng, 299.000 đ/năm, 699.000 đ trọn đời, thử 14 ngày | P2-3 | Chưa có doanh thu |
| 10 | Có làm AI dựng giáo án không, ngân sách API (câu 65) | Không ở Phase 1–2; làm generator biết giải thích trước | Phase 2 trở đi | Không ảnh hưởng sớm |
| 11 | Giá và gói B2B cho PT (câu 66) | Tính theo số học viên, thấp hơn nhiều so với $25/tháng; chốt sau phỏng vấn | Trước Phase 3 | Làm sai sản phẩm |
| 12 | Phỏng vấn 10–15 PT và thử nghiệm thủ công (câu 67) | Làm song song Phase 1–2 | Trước Phase 3 | Rủi ro bỏ 4–6 tháng cho thứ không ai mua |
| 13 | Tiếp tục một mình hay tìm người/vốn ở mốc B2B (câu 69) | Tìm ít nhất một người làm web/backend trước Phase 3 | Trước Phase 3 | Phase 3 kéo dài gấp đôi, B2C đứng yên |
| 14 | Pháp nhân để ký hợp đồng và xuất hóa đơn B2B (P3-4) | Lập khi có khách thí điểm đầu tiên | Phase 3 | Không thu được tiền B2B |

### 6.1b. Chủ app đã quyết (2026-12-26)

| # | Quyết định |
|---|---|
| 1, 2, 7, 11–14 | Theo đề xuất ở bảng trên |
| 3 | Video bài tập: dùng nguồn công cộng CC BY/BY-SA/CC0 (wger, Commons). Không có thì dựng bằng repo explainer-video (chưa chốt repo cụ thể) |
| 4, 5 | Ảnh bài tập và ảnh món Việt làm tương tự video. Dữ liệu dinh dưỡng: công thức tự viết + USDA FDC (CC0) + barcode Open Food Facts. **Ảnh free-exercise-db đang dùng không phải public domain, phải thay (đưa vào Phase 0)** |
| 6 | Crash report: ACRA (dialog + mail, không cần mạng). Khi có backend thì chuyển sang Sentry free |
| 8 | Backend: Supabase free (có keep-alive ping và pg_dump). Dự phòng: PocketBase tự host |
| 9 | Chưa làm gói giá. App miễn phí cho cộng đồng trước. P2-3 tạm hoãn |
| 10 | Chưa làm AI |

Chi tiết nguồn xem `2026-12-26-free-sources.md`.

### 6.2. Rủi ro

| Rủi ro | Khả năng | Tác động | Giảm thiểu |
|---|---|---|---|
| Phạm vi Phase 1 quá lớn cho một người, không bao giờ phát hành | Cao | Cao | Bản cắt gọn ở câu 70; phát hành closed test sớm; mỗi 2 tuần rà lại phạm vi |
| CI lần đầu lộ ra nhiều lỗi build do trước nay chỉ kiểm bằng kotlinc | Trung bình | Trung bình | Làm P0-5 đầu tiên, dành 1–2 ngày dự phòng |
| Sửa luồng session (P0-1, P0-2) làm hỏng khóa ngày, PR, streak | Trung bình | Cao | Dựa vào 51 test `WorkoutViewModelTest` có sẵn; thêm test DAO trước khi sửa |
| Migration làm mất dữ liệu người dùng sau phát hành | Thấp nếu có test | Rất cao | Test migration bắt buộc trong CI; không còn đường xóa dữ liệu âm thầm |
| Nhập liệu nội dung (món ăn, bài tập) tốn thời gian hơn code | Cao | Trung bình | Chuyển seed sang JSON để người không code cũng nhập được; chấp nhận 150 món ở v1.0 |
| Thêm mạng (crash report, đồng bộ) làm mất định vị "riêng tư, offline" | Trung bình | Trung bình | Mọi thứ có mạng đều tùy chọn và có đồng ý; nói rõ trong onboarding và policy |
| Light theme và type scale gây hồi quy giao diện diện rộng | Trung bình | Trung bình | Screenshot test trước khi bắt đầu; làm theo từng màn |
| Chính sách Play thay đổi (khai báo sức khỏe, foreground service, yêu cầu closed test) | Trung bình | Trung bình | Đọc lại chính sách hiện hành ở đầu P0-8, P1-10, P2-6, P1-16 |
| Đối thủ hạ giá theo vùng hoặc mở lại tính năng miễn phí | Thấp–trung bình | Trung bình | Lợi thế bền hơn nằm ở món Việt, offline và B2B cho PT, không chỉ ở giá |
| Bắt đầu B2B khi chưa có bằng chứng nhu cầu | Trung bình | Cao | Cổng kiểm soát ở câu 67: không đủ 5 PT dùng thủ công 4 tuần thì chưa làm |

### 6.3. Những điều tôi chưa kiểm chứng

- Chưa build, chưa chạy trên máy. Kịch bản "session thứ hai sau khi app bị kill" (câu 7) là suy luận từ code.
- Chưa đo bất kỳ chỉ số hiệu năng nào.
- Chưa đọc điều khoản trong `licenses/`.
- Các điểm về chính sách Play và pháp luật VN là danh sách cần kiểm tra lại với nguồn chính thức tại thời điểm làm, không phải khẳng định.
- Số liệu đối thủ lấy từ `2026-12-26-competitor-fitness-online.md`; tài liệu đó tự ghi nhận một số mục chưa xác minh (số giáo án, barcode, offline, thời gian dùng thử).
