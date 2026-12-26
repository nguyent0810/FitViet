# FitViet: Audit theo chuẩn hàng đầu và backlog 3 đợt (grilling tự hỏi – tự đáp)

Ngày: 2026-12-27. Người soạn: Fable, đóng cả hai vai người hỏi và người trả lời theo phương pháp grilling. Không có người thật trả lời, nên mỗi câu "Đáp" dựa trên code đã đọc, ảnh chụp màn hình thật trong `docs/ui/` và tài liệu nghiên cứu `docs/research/2026-12-27-enterprise-ux-research.md` (gọi tắt là **NC**, kèm mã mục R1–R4). Chỗ nào chỉ chủ app quyết được thì có đáp án đề xuất và dấu **⚑**.

**Giới hạn của bản audit này**

- Đọc `master` tại commit `e036b98` (đã gộp W3: onboarding, Home, thư viện bài tập, dinh dưỡng, Tiến độ, Health Connect, workout player). Bốn nhánh W4 đang chạy song song và **chưa** gộp: `w4-acra-perf` (ACRA, splash, baseline profile, benchmark), `w4-generated-media` (hình vẽ cho 131 bài), `w4-maestro` (E2E), `w4-icons`. Backlog dưới đây không lặp lại phần việc của các nhánh đó.
- Chỉ đọc code và ảnh chụp, **không build, không chạy thiết bị, không đo hiệu năng**. Điểm hiệu năng và trợ năng là ước lượng từ bằng chứng tĩnh.
- Không sửa code, không commit.

**Quy ước effort cho một agent code:** **S** dưới khoảng 300 dòng thay đổi, một package; **M** 300–1.000 dòng hoặc 2–3 package; **L** trên 1.000 dòng, hoặc có đổi schema, hoặc nặng nội dung.

---

## 1. Kết luận ngắn

FitViet sau W3 đã là một app ghi tạ **đủ chuẩn tối thiểu của Hevy/Strong** ở vòng lặp cốt lõi, có bản sắc hình ảnh riêng và tiếng Việt viết tay. Thứ làm nó chưa "kịch trần" nằm ở ba chỗ:

1. **Ngoài màn hình tập gần như trống.** Không có thông báo thường trực trong buổi tập, không widget, không lối tắt. Hevy và Strong đều có (NC R1 §1).
2. **Khoảnh khắc đáng khoe còn nghèo.** Chia sẻ buổi tập là văn bản thuần; màn "XONG!" chỉ có 4 ô số; không có thành tựu, không có tổng kết tháng/năm. Đây lại đúng là thứ đối thủ đang khoá sau tường phí (NC R1 §7).
3. **Cơ chế giữ chân đang đo sai đơn vị.** Home đếm "Chuỗi ngày" trong khi giáo án là 3–5 buổi/tuần, nên chuỗi của người tập đúng lịch luôn về 0 hoặc 1. Tab Tiến độ thì đã đếm "Chuỗi tuần". Hai con số mâu thuẫn nhau.

Điểm trung bình hiện tại: **6,7/10**. Mục tiêu sau ba đợt: mọi mảng ≥ 8, riêng ghi buổi tập, chia sẻ và thiết kế ≥ 9.

---

## 2. Bảng điểm (0–10, 10 = ngang app tốt nhất trong hạng mục)

| # | Mảng | Điểm | Mốc so sánh | Bằng chứng chính |
|---|---|---|---|---|
| 1 | Onboarding | 7,5 | Hevy, MacroFactor | 4 bước, mọi câu chọn sẵn, không cần tài khoản, hỏi trình độ (`docs/ui/w3-home-onboarding/onboarding-*.png`). Thiếu mục tiêu "tăng cân" và lựa chọn tập xà/công viên: `TrainingGoal` chỉ có `STRENGTH, HYPERTROPHY, GENERAL_FITNESS` (`domain/MonthlyPlanEnums.kt:8`). Câu chữ trộn Anh: "Tạo plan & vào tập". |
| 2 | Home | 7 | Oura Today, Gentler Streak | Hero "Tập ngay", vòng tuần, 4 hành động nhanh, thẻ dinh dưỡng (`home-dark.png`, `home-light-scrolled.png`). Người mới thấy ba ô "0 · 0 · 0". Thẻ gợi ý được tính nhưng không hiển thị (`ui/dashboard/DashboardScreen.kt:103`: "stay wired in the data layer but unrendered"). "Chuỗi ngày" sai đơn vị. |
| 3 | Ghi buổi tập | 8 | Hevy, Strong | Bảng set có cột "Lần trước", giờ nghỉ tự chạy ±15 giây, chuông báo khi app ở nền, bánh tạ, khởi động, superset, báo PR tức thì, mẫu, nhập lùi ngày (`docs/ui/w3-workout-player/`). Thiếu: thông báo thường trực có đếm ngược (chỉ báo khi **hết** giờ nghỉ, `06-rest-notification-shade.png`); drop set/pyramid/rest-pause "informational only" (`ui/workout/WorkoutModels.kt:81-88`); không RPE; đòn tạ chỉ 20/15 kg (`domain/PlateCalculator.kt:26`); mọi haptic đều là `LongPress`. |
| 4 | Giáo án | 6,5 | Ladder, Peloton Strength+ | 15 giáo án sinh từ `MonthlyPlanGenerator`, chia sẻ bằng tệp. Thẻ giáo án dùng một glyph chung trên nền nhạt, nhãn "MIỄN PHÍ" lặp ở mọi thẻ (`docs/ui/foundation/programs-light.png`). Tên buổi tiếng Anh ("Upper A"). `ProgramsListScreen.kt` 1.074 dòng. |
| 5 | Thư viện bài tập | 7 | Hevy, Fitness Online | 155 bài, tìm không dấu, lọc nhóm cơ/dụng cụ/độ khó, bài thay thế, tab tiến độ 1RM (`library-dark.png`, `detail-image-light.png`). Hình là 2 khung vẽ, chưa có video; không có sơ đồ cơ; bài tự tạo chưa sửa/xoá được (PROGRESS.md). |
| 6 | Dinh dưỡng | 7 | MacroFactor, Cronometer | 463 món Việt (`assets/foods/vn_foods.json`), thêm nhanh, yêu thích, gần đây, "lặp lại hôm qua", hoàn tác, màu trung tính khi vượt (`docs/ui/w3-nutrition-ui/`). Chưa có xu hướng tuần, chưa có cỡ tô (nhỏ/vừa/lớn), chưa có chế độ ăn dư cho người tăng cân, không theo dõi nước. Không mã vạch (cần dữ liệu mạng, ngoài phạm vi). |
| 7 | Tiến độ | 7,5 | Hevy, Strong | Hub 4 tuần/12 tuần/tất cả, cột volume, PR kèm sparkline, lưới cân bằng nhóm cơ có gợi ý, số đo 7 chỉ số, ảnh trước/sau có thanh kéo (`docs/ui/w3-progress-health/`). Biểu đồ cột không có trục giá trị; không có lịch nhiệt cả năm; không có thành tựu. |
| 8 | Cài đặt, pháp lý, niềm tin | 7 | MacroFactor (export), Gentler Streak | Sao lưu/khôi phục tệp có kiểm tra và hoàn tác (`data/backup/`), chính sách riêng tư, miễn trừ y tế, credits, giới thiệu, xoá dữ liệu, Health Connect tắt mặc định. Thiếu xuất CSV (không có mã nào liên quan CSV), "Có gì mới", trợ giúp, kênh góp ý, công tắc rung/âm thanh, đơn vị kg/lb. |
| 9 | Hệ thống thiết kế | 7,5 | Material 3 Expressive, Oura | Token riêng `HrColors/HrType/HrShapes/HrDimens`, hai bảng màu sáng/tối, số tabular. Nợ: hai hệ chữ song song (`FitVietTypography` + `HrType`), `labelSmall` 9 sp, 39 chỗ đặt `fontSize` 8–11 sp trực tiếp trong màn hình, khoảng 296 dòng chuỗi tiếng Việt viết cứng trong Kotlin (nhiều nhất `WorkoutViewModel.kt` 22, `ProgramsListScreen.kt` 20). Compose BOM `2024.12.01` đã cũ. |
| 10 | Chuyển động, niềm vui | 5,5 | Duolingo, Apple Fitness+ | Có spring token (`ui/theme/Motion.kt`), confetti tự vẽ, overlay mốc chuỗi, toast PR, tôn trọng giảm chuyển động (18 tệp). Điều hướng chỉ fade 220 ms; shared element chỉ ở thư viện món; không predictive back; không âm thanh; màn "XONG!" thưa (`13-finished-dark.png`). |
| 11 | Trợ năng | 6,5 | WCAG 2.2 AA, Apple Fitness+ | Có semantics ở 49 tệp, heading, role, mô tả vòng tiến độ và biểu đồ (`ui/diary/DiaryScreen.kt:313,418`). Mới thử cỡ chữ 1,3, chưa thử 2,0. Chưa có kiểm tra tương phản tự động cho `TextLow`/`TextFaint`. Nút chữ "Huỷ" chỉ có `clickable` không vùng chạm tối thiểu. Thanh kéo so ảnh chưa rõ có phương án chạm. Ảnh `33-live-pr-light.png` cho thấy thanh nghỉ ở giao diện sáng có chữ "1:00" gần như không đọc được và toast PR đè lên tên bài. |
| 12 | Hiệu năng | 6 (chưa đo) | Android vitals | Baseline profile và benchmark đang ở `w4-acra-perf`, chưa gộp. Chưa có số cold start nào trong repo. APK debug 22 MB. |
| 13 | Chất lượng nội dung | 6,5 | Fitness Online (850+ bài), NTC | 155 bài có hướng dẫn và "lỗi thường gặp", 15 giáo án, 463 món. Mẹo trong app là 8 câu chung chung (`strings.xml:175-188`). Chưa có lộ trình kỹ năng calisthenics. |
| 14 | Bản địa hoá | 7,5 | Gentler Streak | Tiếng Việt là mặc định, bản Anh đủ 1.234 chuỗi song song, số theo locale `vi` ("62,5 kg", "9.884 kg"), tìm không dấu. Còn trộn Anh ở tên buổi và tên bài ("Upper A", "Cable fly", "Deadlift tạ đòn"), chuỗi cứng trong Kotlin. |
| 15 | Gắn kết, giữ chân | 5 | Duolingo, Gentler Streak | Nhắc tập theo lịch, overlay mốc chuỗi, tổng kết tuần. Chuỗi tính theo ngày và không có cơ chế tha thứ (`domain/DashboardStatsCalculator.kt:62`). Thông báo nhắc có một câu cố định. Không widget. |
| 16 | Chia sẻ, xã hội | 4 | Hevy, Strava | Buổi tập chia sẻ bằng văn bản (`util/ShareText.kt`), tổng kết tuần xuất PNG (`ui/diary/WeeklyRecapScreen.kt:170`), giáo án xuất tệp. Không có thẻ ảnh buổi tập, thẻ PR, tổng kết năm. Mã chết: `ShareComposerOverlay.kt`, `ui/community/`. Tệp giáo án không có intent-filter để mở thẳng từ Zalo. |

**Đã kiểm tra và loại khỏi danh sách lỗi:** ảnh `10-plate-calculator-dark.png` hiện "1,3" cho bánh 1,25 kg, nhưng `formatPlate` trong `ui/workout/WorkoutSheets.kt:419` đã giữ đúng "1,25"; ảnh chụp trước bản sửa.

---

## 3. Grilling: cây quyết định

Mỗi vòng hỏi hết các câu mà tiền đề đã chốt. "Đáp" là câu trả lời sau khi đối chiếu code và NC.

### Vòng 1: gốc cây

❓ **Q1 - Định nghĩa "kịch trần"**: Lấy gì làm thước đo để biết đã xong, thay vì cảm tính?

➡️ Ba lớp: (a) 15 tiêu chí đo được ở NC R2 §A8; (b) mọi mảng trong bảng điểm ≥ 8; (c) có ít nhất 5 "khoảnh khắc muốn khoe" hoạt động thật.

**Đáp:** Chấp nhận. Năm khoảnh khắc được chốt ở Q8–Q10: thẻ buổi tập, thẻ PR, màn hoàn thành, thành tựu, tổng kết tháng/năm.

---

❓ **Q2 - Thắng bằng gì**: Có đua số lượng nội dung (850+ bài, video 3D) với Fitness Online không?

➡️ Không. Thắng bằng độ mượt, tiếng Việt, miễn phí thật và các tính năng đối thủ khoá.

**Đáp:** Chấp nhận. Trên Google Play các app dẫn đầu đều 4,8–4,9 sao nên không thể thắng bằng "app kia tệ" (NC R4 §7). Khoảng trống là tổ hợp: ghi tạ + món Việt + miễn phí + offline. Nội dung media do `w4-generated-media` lo.

---

❓ **Q3 - "Xã hội" khi chưa có backend**: Có dựng lại feed cộng đồng không?

➡️ Không. Xã hội ở đợt này nghĩa là **chia sẻ ra ngoài** (Zalo, Facebook, TikTok) và nhận tệp giáo án vào.

**Đáp:** Chấp nhận. Tab Cộng đồng đã bị ẩn vì là feed giả (`ui/navigation/BottomNavBar.kt:61`). Zalo 78–80 triệu MAU (NC R4 §6). Mã `ui/community/` và `ShareComposerOverlay.kt` thành mã chết, dọn ở W3-D.

---

❓ **Q4 - Nâng toolchain trước**: Có nâng `compileSdk` 36, AGP và Compose BOM trước mọi việc khác không?

➡️ Có, làm một mình ở đầu Đợt 1.

**Đáp:** Chấp nhận, kèm điều kiện. Bằng chứng: BOM `2024.12.01`; code ghi rõ `HapticFeedbackType.Confirm isn't available in this project's Compose BOM` (`ui/workout/RestContent.kt:127`); Health Connect phải dùng beta vì "1.1.0 stable needs compileSdk 36 / AGP 8.9.1" (`gradle/libs.versions.toml`); Live Updates cần API 36 (NC R3 §8). Điều kiện: chạy sau khi `w4-acra-perf` gộp vì nhánh đó cũng sửa Gradle. `targetSdk` lên 36 trong cùng mục nếu bộ test và Maestro qua; nếu không thì giữ 35 và ghi lại lý do. **⚑** Chủ app xác nhận cho phép nâng `targetSdk`.

### Vòng 2: giữ chân và khoe

❓ **Q5 - Đơn vị của chuỗi**: Chuỗi tính theo ngày hay theo tuần?

➡️ Theo **tuần đạt mục tiêu** (số buổi ≥ số buổi/tuần đã chọn). Home và Tiến độ dùng chung một con số.

**Đáp:** Chấp nhận. `DashboardStatsCalculator.currentStreak` đếm ngày liên tiếp; `ProgressStatsCalculator.weekStreak` đếm tuần. Ảnh `home-dark.png` ghi "Chuỗi ngày", ảnh `03_hub_week_dark.png` ghi "Chuỗi tuần 11 tuần". Người tập 4 buổi/tuần không bao giờ có chuỗi ngày dài. Duolingo: hạ ngưỡng giữ chuỗi làm tăng giữ chân ngày 14 thêm 3,3% (NC R1 §5).

---

❓ **Q6 - Tha thứ khi đứt chuỗi**: Có làm "đóng băng chuỗi" kiểu vật phẩm không?

➡️ Không vật phẩm. Làm hai thứ: mỗi 4 tuần đạt được tự cộng 1 "tuần dự phòng" (tối đa 2), và trạng thái **Tạm nghỉ** có lý do (ốm, chấn thương, đi xa, Tết) làm chuỗi đứng yên.

**Đáp:** Chấp nhận. Chuỗi đứt làm giảm gắn kết, nhẹ hơn khi sửa được (Silverman & Barasch 2023, NC R1 §7). Gentler Streak có trạng thái ốm/chấn thương/nghỉ (NC R1 §5). `MonthlyPlanDayStatus` đã có `SKIPPED, MISSED, RESCHEDULED` nên khái niệm nghỉ có chủ đích không lạ với mô hình. Lưu trạng thái tạm nghỉ bằng preferences, không đổi schema. Mốc ăn mừng theo tuần: 2, 4, 8, 12, 26, 52; sửa luôn hành vi "đã đạt mốc 30 rồi thì không bao giờ thấy lại mốc 7" (`domain/StreakMilestones.kt:7-13`).

---

❓ **Q7 - Thành tựu**: Lưu bảng mới hay suy ra từ dữ liệu có sẵn?

➡️ Suy ra từ dữ liệu có sẵn, chỉ lưu danh sách "đã xem" trong preferences. Khoảng 30 huy hiệu, không điểm, không cấp, không bảng xếp hạng.

**Đáp:** Chấp nhận. Mọi dữ liệu cần đã có: buổi tập, set, PR (`PersonalRecordCalculator`), số đo, nhật ký ăn. Không đổi schema thì không tranh chấp migration giữa các agent. Duolingo: bê cơ chế game không hợp ngữ cảnh thì không có tác dụng (NC R1 §5), nên huy hiệu chỉ gắn với hành vi tập thật: tổng tấn đã nâng, số buổi, PR theo bài, tuần đạt mục tiêu, tập trước 7 giờ sáng, mùng 1 Tết vẫn tập.

---

❓ **Q8 - Thẻ chia sẻ**: Một thẻ hay nhiều mẫu, tỉ lệ nào, có gì trên thẻ?

➡️ Ba mẫu (Tổng quan, PR, Tối giản) × hai tỉ lệ (9:16 và 4:5). Mặc định **không** hiện cân nặng cơ thể và ảnh cơ thể. Có nút "Lưu ảnh".

**Đáp:** Chấp nhận. Hạ tầng đã có: `rememberGraphicsLayer` → bitmap → `saveBitmapForSharing` → `shareImageIntent` (`ui/diary/WeeklyRecapScreen.kt:170`, `util/ShareImage.kt`). Tỉ lệ theo NC R4 §6. Thêm `ClipData` thumbnail và `EXTRA_TITLE` theo NC R3 §9. Thẻ vẽ bằng Compose ở kích thước cố định 1080 px để không phụ thuộc mật độ màn hình.

---

❓ **Q9 - Tổng kết năm**: Hôm nay là 27/12. Có làm "Tổng kết 2026" ngay không, khi app chưa có người dùng lâu năm?

➡️ Làm một engine tổng kết theo khoảng thời gian, phát hành hai mặt: **Tổng kết tháng** (dùng được ngay từ tháng đầu) và **Tổng kết năm** (hiện khi có ≥ 10 buổi trong năm).

**Đáp:** Chấp nhận. Hevy yêu cầu tối thiểu 10 buổi; Strava vừa khoá tính năng này sau gói 80 USD/năm và bị phản ứng (NC R1 §1, §4). Người nhập lùi buổi cũ hoặc khôi phục sao lưu vẫn có dữ liệu năm.

---

❓ **Q10 - Thông báo trong buổi tập**: Dùng foreground service hay thông báo thường trực không service?

➡️ Thông báo thường trực **không** foreground service, cập nhật theo sự kiện (bắt đầu buổi, xong set, bắt đầu nghỉ, hết nghỉ), dùng chronometer đếm ngược của hệ thống. Trên API 36+ xin nâng thành Live Update.

**Đáp:** Chấp nhận. Foreground service loại `health` cần quyền `FOREGROUND_SERVICE_HEALTH` kèm điều kiện runtime (NC R3 §8), quá nặng cho việc hiển thị. Chronometer do hệ thống tự đếm nên không cần tiến trình sống. Báo hết giờ đã chạy bằng `AlarmManager` (`reminders/RestTimerAlarm.kt`). Buổi tập đã khôi phục được sau khi bị kill (W1a). Live Update: tài liệu nêu "starting a workout" là hợp lệ; cấm `RemoteViews` và `setColorized` (NC R3 §8). Rủi ro: máy Xiaomi/Oppo diệt tiến trình nền (NC R4 §2); phải thử tay trên máy thật, MuMu không đại diện.

### Vòng 3: thiết kế

❓ **Q11 - Material 3 Expressive**: Có thay component tự làm bằng component Expressive không?

➡️ Không thay. Chỉ lấy ba thứ: motion kiểu spring thống nhất, haptic ngữ nghĩa mới, shared element đã stable.

**Đáp:** Chấp nhận. App tự vẽ mọi màn bằng token `Hr*`; `ui/theme/Theme.kt` ghi rõ không màn nào còn đọc `MaterialTheme` trực tiếp. Thay component là viết lại bản sắc. Google cũng lưu ý một nhóm người dùng thích bản êm hơn (NC R3 §1).

---

❓ **Q12 - Màu động**: Có bật Material You không?

➡️ Không. Giữ màu thương hiệu lime/ô-liu.

**Đáp:** Chấp nhận (NC R3 §2). Việc cần làm là thêm kiểm tra tương phản tự động cho mọi cặp chữ/nền của hai bảng màu.

---

❓ **Q13 - Chữ**: Có đổi phông không? Nhãn VIẾT HOA có dấu thì sao?

➡️ Không đổi phông. Gom về một thang `HrType`, cỡ nhỏ nhất 12 sp. Giữ overline viết hoa cho nhãn ngắn, thêm bộ ảnh kiểm thử dấu.

**Đáp:** Chấp nhận một phần. `HrType.MinTextSize = 11.sp` trong khi `FitVietTypography.labelSmall` là 9 sp và có 39 chỗ đặt 8–11 sp tại màn hình. Chữ hoa mang dấu khó cho khoảng cách dòng (NC R3 §3); ảnh hiện tại ("MẤY BUỔI MỖI TUẦN?", "TIẾP THEO") chưa bị cắt ở 1,0 và 1,3 nhưng chưa thử 2,0. Thêm chuỗi kiểm thử "ĐƯỜNG TRUYỀN · Ễ Ỗ Ự Ặ" ở cỡ chữ 1,0/1,3/2,0.

---

❓ **Q14 - Trộn tiếng Anh**: Dịch hết hay giữ?

➡️ Tiếng Việt trước, tiếng Anh trong ngoặc khi dân tập quen gọi. Giữ "set", "rep", "PR". Tên buổi: "Thân trên A" thay "Upper A". Bỏ từ "plan" trong câu chữ, dùng "lịch tập".

**Đáp:** Chấp nhận. Màn chi tiết bài đã làm đúng mẫu này ("Đẩy ngực tạ đơn" / "Dumbbell Bench Press"). Tên bài seed là khoá ổn định "append, never rename" (PROGRESS.md), nên đổi **nhãn hiển thị** qua lớp ánh xạ, không đổi `nameVi` trong DB. **⚑** Chủ app duyệt bảng thuật ngữ (khoảng 40 mục) trước khi agent sửa hàng loạt.

---

❓ **Q15 - Âm thanh và rung**: Mặc định bật hay tắt?

➡️ Rung ngữ nghĩa bật mặc định. Âm báo hết giờ nghỉ bật mặc định (đi qua kênh thông báo, theo chế độ im lặng của máy). Âm báo PR và hoàn thành buổi tắt mặc định. Có công tắc cho từng loại.

**Đáp:** Chấp nhận. Nguyên tắc "less is more", luôn có công tắc tắt (NC R3 §5). Âm thanh tự tổng hợp hoặc CC0, ghi vào `assets/credits`. **⚑** Chủ app chọn mặc định cuối cùng.

### Vòng 4: nội dung và phạm vi

❓ **Q16 - Mục tiêu "tăng cân" và tập xà**: Có thêm vào onboarding không?

➡️ Có. Thêm mục tiêu thứ tư "Tăng cân" (ánh xạ `HYPERTROPHY` + mục tiêu calo dư) và nơi tập thứ ba "Xà, công viên" (hồ sơ dụng cụ: xà đơn, xà kép, trọng lượng cơ thể).

**Đáp:** Chấp nhận. 17,5% người trưởng thành thiếu cân (2016), calisthenics là cộng đồng Gen Z (NC R4 §3). Không đổi enum lưu trong DB: thêm một lớp `OnboardingGoal` ở tầng UI ánh xạ xuống `TrainingGoal` và `NutritionTargetsCalculator`.

---

❓ **Q17 - Widget**: Bao nhiêu widget, hiện gì?

➡️ Hai: **Hôm nay** (tên buổi + nút bắt đầu) và **Tuần này** (vòng buổi/tuần + chuỗi tuần). Giới thiệu widget ngay sau buổi tập đầu tiên.

**Đáp:** Chấp nhận. Widget Duolingo chỉ hiện hai dữ liệu và lượt cài tăng nhờ màn quảng bá sau bài học (NC R1 §5). Glance stable 1.2.0 (NC R3 §8, kiểm lại số phiên bản). Giọng widget không gây tội lỗi.

---

❓ **Q18 - Xuất và nhập dữ liệu**: Làm đến đâu?

➡️ Đợt 1: xuất CSV (buổi tập, số đo, nhật ký ăn). Đợt 3: nhập CSV từ Hevy và Strong.

**Đáp:** Chấp nhận. Tệp sao lưu hiện là SQLite, người dùng không đọc được. Chuẩn ngành là CSV cho người đọc + định dạng đầy đủ để khôi phục (NC R2 §A2). Nhập cần bảng khớp tên Anh → bài trong app; `nameEn` đã có nên khả thi nhưng nặng kiểm thử.

---

❓ **Q19 - Kỹ thuật set "chỉ để trưng"**: Drop set, pyramid, rest-pause chọn được nhưng không làm gì. Ẩn hay làm thật?

➡️ Làm thật ở mức gắn nhãn từng set: Khởi động, Thường, Drop, Tới ngưỡng. Bỏ pyramid và rest-pause khỏi bộ chọn.

**Đáp:** Chấp nhận. Nguyên tắc "không tính năng giả" đã áp dụng ở W1b. `SetLogEntity.isWarmup` đã có (`data/local/entity/SetLogEntity.kt:40`). Thêm cột `setType` cần migration v29; **chỉ một** mục trong cả ba đợt được đổi schema, là W2-G.

---

❓ **Q20 - Màn hình lớn**: Làm bây giờ không?

➡️ Chỉ đạt mức "Adaptive ready" (không vỡ khi xoay, đa cửa sổ, giữ trạng thái) ở Đợt 3. Chưa làm bố cục hai cột.

**Đáp:** Chấp nhận. Android 17 gỡ đường lui về khoá hướng trên màn ≥ sw600dp (NC R3 §7). Chưa có mã `WindowSizeClass` nào trong app.

---

❓ **Q21 - Trợ năng**: Cam kết mức nào, kiểm bằng gì khi MuMu có thể không chạy TalkBack?

➡️ Tự đánh giá WCAG 2.2 AA. Kiểm bằng ba lớp tự động: test tương phản trên bảng màu, test semantics Compose cho luồng tập, ảnh chụp ở cỡ chữ 2,0. Thêm một kịch bản TalkBack thủ công.

**Đáp:** Chấp nhận. **⚑** Lượt TalkBack thủ công cần máy thật do chủ app hoặc người thử thực hiện.

---

❓ **Q22 - Không làm gì**: Danh sách loại trừ?

➡️ Không: tài khoản, đồng bộ, feed, AI, quét mã vạch, crash analytics, Wear OS, lưu trữ video, thanh toán, in-app review (cần Play).

**Đáp:** Chấp nhận, khớp chỉ đạo của chủ app. Ghi chú pháp lý: khi thêm đồng bộ hay analytics, Luật 91/2025/QH15 coi dữ liệu sức khoẻ là nhạy cảm (NC R2 §A2).

### Vòng 5: tổ chức thi công

❓ **Q23 - Tránh giẫm chân**: Các tệp nóng (`FitVietNavHost.kt`, `AndroidManifest.xml`, `strings.xml`, `libs.versions.toml`, `WorkoutViewModel.kt`, `SettingsScreen.kt`) xử lý thế nào?

➡️ Bốn luật ở mục 4.1.

**Đáp:** Chấp nhận. Cách "thêm một dòng đăng ký route" đã chạy tốt ở W3 (`navigateFirstAvailable`).

---

❓ **Q24 - Định nghĩa xong**: Mỗi mục phải nộp gì?

➡️ Test đơn vị cho logic thuần, test Compose cho luồng chính, ảnh chụp MuMu tối/sáng ở cỡ chữ 1,0 và 1,3 (màn chính thêm 2,0) vào `docs/ui/<mã mục>/`, một đoạn trong `PROGRESS.md`, bản Anh đủ chuỗi.

**Đáp:** Chấp nhận. Thêm: mọi con số hiệu năng phải là số đo, không ước lượng.

Biên cây đã rỗng. Các mục ⚑ gom ở mục 7.

---

## 4. Backlog thi công

### 4.1 Luật chung cho mọi agent

1. **Chuỗi mới** vào tệp riêng `res/values/strings_<mã mục>.xml` và bản `values-en` tương ứng. Không sửa `strings.xml` trừ khi mục đó ghi rõ.
2. **Tệp nóng chỉ thêm dòng**: `FitVietNavHost.kt` (đăng ký route), `FitVietDestination.kt`, `AndroidManifest.xml`, `gradle/libs.versions.toml`, `app/build.gradle.kts`. Mỗi mục liệt kê đúng dòng mình thêm trong mô tả merge. Điều phối viên gộp tuần tự.
3. **Schema**: chỉ W2-G được tăng `SCHEMA_VERSION` (v28 → v29). Mục khác cần lưu trạng thái thì dùng preferences.
4. **Không tính năng giả**: thứ gì chưa hoạt động thì không hiện.

### 4.2 Đợt 1: nền, niềm tin, ra ngoài màn hình tập

W1-0 chạy một mình trước. Sáu mục còn lại chạy song song.

| Mã | Tên | Track | Effort | Phụ thuộc | Package/tệp sở hữu |
|---|---|---|---|---|---|
| W1-0 | Nâng toolchain | Nền | M | `w4-acra-perf` đã gộp | `gradle/`, `build.gradle.kts`, `app/build.gradle.kts`, `lint-baseline.xml` |
| W1-A | Thẻ chia sẻ buổi tập và PR | Wow | M | W1-0 | `ui/share/` (mới), `util/ShareImage.kt`, `ui/workout/SessionFinishedContent.kt` |
| W1-B | Thông báo buổi tập đang diễn ra | Wow | M | W1-0 | `workoutlive/` (mới), `reminders/RestTimer*.kt`, `ui/workout/WorkoutViewModel.kt` |
| W1-C | Chuỗi tuần và thẻ huấn luyện ở Home | Wow | M | không | `domain/Streak*.kt`, `domain/Recommendation.kt`, `domain/DashboardStats*.kt`, `ui/dashboard/` |
| W1-D | Xuất CSV và mục Dữ liệu | Craft | M | không | `data/export/` (mới), `ui/settings/` |
| W1-E | Nền trợ năng và chữ | Craft | M | không | `ui/theme/`, `ui/common/`, `ui/workout/WorkoutRestBar.kt` |
| W1-F | Onboarding: tăng cân, tập xà | Craft | M | không | `ui/onboarding/`, `domain/EquipmentProfiles.kt`, `domain/NutritionTargetsCalculator.kt` |

**W1-0 Nâng toolchain**
- *Mục tiêu:* mở khoá haptic mới, shared element stable, Live Updates, Health Connect stable.
- *Giá trị:* gián tiếp; mọi mục wow phía sau cần nó.
- *Thay đổi:* `compileSdk 36`, AGP ≥ 8.9.1, Compose BOM mới nhất stable, `connect-client` 1.1.0 stable, `core-ktx` ≥ 1.17. Thử `targetSdk 36`. Mở lại trang release notes để xác nhận số phiên bản trước khi ghim.
- *Nghiệm thu:* `./gradlew test lint assembleRelease` xanh; Maestro 01–06 qua; ảnh Home và màn tập tối/sáng không đổi so với `docs/ui/`; ghi kích thước APK release trước/sau vào PROGRESS.md.

**W1-A Thẻ chia sẻ buổi tập và PR**
- *Mục tiêu:* buổi tập nào cũng có một tấm ảnh đáng đăng Zalo.
- *Giá trị:* khoảnh khắc khoe số 1; kênh lan truyền duy nhất khi chưa có backend.
- *Thay đổi:* `ui/share/ShareCardScreen` (bottom sheet toàn màn): ba mẫu Tổng quan / PR / Tối giản, hai tỉ lệ 9:16 và 4:5, nền tối hoặc sáng, vẽ ở 1080 px. Nội dung: tên buổi, ngày, thời lượng, tổng kg, số set, tối đa 3 PR, nhóm cơ, chuỗi tuần, chữ "FitViet" nhỏ. Không hiện cân nặng cơ thể. Nút "Chia sẻ" (kèm `ClipData` thumbnail) và "Lưu ảnh" (MediaStore, không cần quyền từ API 29). Nút "Chia sẻ buổi tập" ở màn hoàn thành mở sheet này; giữ chia sẻ văn bản làm lựa chọn phụ. Thẻ PR mở được từ dòng PR ở tab Tiến độ qua một lambda, không sửa `DiaryScreen` ngoài một dòng gọi.
- *Nghiệm thu:* test đơn vị cho `ShareCardModel` (cắt tên dài, 0 PR, bài bodyweight); test Compose: mở sheet, đổi mẫu, đổi tỉ lệ; 6 ảnh PNG xuất thật đặt ở `docs/ui/w1a-share/`; chữ nhỏ nhất trên thẻ ≥ 28 px ở khổ 1080; chia sẻ thử sang Zalo trên MuMu nếu cài được, không thì ghi rõ chưa thử.

**W1-B Thông báo buổi tập đang diễn ra**
- *Mục tiêu:* thấy bài hiện tại và đồng hồ nghỉ mà không mở app.
- *Giá trị:* ngang Hevy/Strong ở điểm đang thua rõ nhất.
- *Thay đổi:* `workoutlive/WorkoutLiveNotifier`: một thông báo `setOngoing(true)`, kênh riêng mức thấp, không âm. Khi đang tập: tiêu đề = tên bài, nội dung = "Set 3/4 · 60 kg × 8". Khi nghỉ: `setUsesChronometer` + `setChronometerCountDown` tới mốc hết nghỉ, hai action "+15 giây" và "Bỏ qua". Chạm mở lại màn tập. API 36+: `ProgressStyle`, `setRequestPromotedOngoing(true)`, quyền `POST_PROMOTED_NOTIFICATIONS`, kiểm `canPostPromotedNotifications()`. Không foreground service. Huỷ khi kết thúc hoặc thoát buổi. `WorkoutViewModel` chỉ thêm lời gọi qua một interface `WorkoutLiveSink`.
- *Nghiệm thu:* test đơn vị cho bộ ánh xạ trạng thái → nội dung thông báo; `dumpsys notification` và ảnh khay thông báo ở 3 trạng thái vào `docs/ui/w1b-live/`; kill tiến trình giữa giờ nghỉ, thông báo vẫn đếm và chuông hết giờ vẫn kêu; chưa cấp quyền thông báo thì không crash và có gợi ý bật ngay trong màn tập, không hỏi ở lần mở đầu.

**W1-C Chuỗi tuần và thẻ huấn luyện ở Home**
- *Mục tiêu:* một con số chuỗi đúng với cách người ta tập tạ, và Home biết nói điều có ích.
- *Giá trị:* giữ chân không gây tội lỗi.
- *Thay đổi:* `domain/WeekStreak` thuần: tuần đạt khi số buổi ≥ mục tiêu; tuần dự phòng tự cộng mỗi 4 tuần đạt (tối đa 2), tự dùng khi hụt; trạng thái Tạm nghỉ có lý do và ngày kết thúc. Home thay ô "Chuỗi ngày" bằng "Chuỗi tuần"; Tiến độ đọc cùng nguồn. `StreakMilestones` chuyển sang mốc tuần 2/4/8/12/26/52 và cho phép ăn mừng lại sau khi chuỗi về 0. Người mới: thay ba ô "0" bằng một dòng "Buổi đầu tiên sẽ mở các chỉ số này". Hiện lại thẻ gợi ý với `CoachInsights` thay 8 mẹo chung: (1) nhóm cơ bị bỏ quên 2 tuần, (2) bài chững 3 buổi liền, (3) còn N buổi là đạt tuần, (4) sắp chạm mốc tổng tấn, (5) đạm trung bình tuần thấp hơn mục tiêu, (6) tuần giảm tải sắp tới. Mỗi gợi ý có một hành động.
- *Nghiệm thu:* test đơn vị ≥ 25 ca cho `WeekStreak` (qua năm, tuần đầu chưa trọn, tuần dự phòng, tạm nghỉ, đổi mục tiêu giữa chừng) và mỗi loại insight; ảnh Home 4 trạng thái (mới, giữa tuần, đạt tuần, tạm nghỉ) tối/sáng; không còn chữ "Chuỗi ngày" trong app.

**W1-D Xuất CSV và mục Dữ liệu**
- *Mục tiêu:* dữ liệu thật sự thuộc về người dùng.
- *Giá trị:* niềm tin; lịch sử không giới hạn và xuất được là điều Hevy bản miễn phí không có.
- *Thay đổi:* `data/export/CsvExporter`: ba tệp `buoi_tap.csv` (mỗi dòng một set: ngày, buổi, bài tên Việt và Anh, set, kg, rep, khởi động, ghi chú), `so_do.csv`, `dinh_duong.csv`; UTF-8 có BOM để Excel đọc đúng dấu; phân cách `;`; gói thành một zip qua `ACTION_CREATE_DOCUMENT`. Cài đặt › Dữ liệu: gom Sao lưu, Khôi phục, Xuất CSV, Xoá dữ liệu, kèm một đoạn "Dữ liệu của bạn ở đâu". Thêm dòng nhắc sao lưu khi đã quá 30 ngày và có buổi mới.
- *Nghiệm thu:* test đơn vị: thoát ký tự (`;`, ngoặc kép, xuống dòng), số theo locale, 0 dòng; test xuất 5.000 set dưới 2 giây trên JVM; ảnh mục Dữ liệu tối/sáng; tệp mẫu mở bằng trình bảng tính hiện đúng dấu.

**W1-E Nền trợ năng và chữ**
- *Mục tiêu:* chặn lỗi trợ năng từ gốc, trước khi quét từng màn ở Đợt 3.
- *Giá trị:* đọc được ngoài nắng, dùng được với chữ to.
- *Thay đổi:* test đơn vị tính tương phản cho mọi cặp chữ/nền của `HrPalettes.Dark` và `Light` (chữ ≥ 4,5:1, thành phần ≥ 3:1); chỉnh token chưa đạt. `HrType.MinTextSize` lên 12 sp; `FitVietTypography.labelSmall` lên 11–12 sp. `Modifier.hrMinTouchTarget()` 48 dp trong `ui/common/`. Test quét mã nguồn: cấm `fontSize = <12.sp` mới ngoài `ui/theme/`, kèm danh sách nợ hiện có. Sửa thanh nghỉ ở giao diện sáng và vị trí toast PR đè tên bài. Bộ ảnh kiểm thử dấu tiếng Việt.
- *Nghiệm thu:* test tương phản xanh, có bảng tỉ lệ trong PROGRESS.md; ảnh thanh nghỉ sáng/tối ở trạng thái đang nghỉ và đã xong; ảnh "phòng thử chữ" ở cỡ 1,0/1,3/2,0; danh sách nợ cỡ chữ được ghi thành tệp cho W3-A/B/C xử lý.

**W1-F Onboarding: tăng cân, tập xà**
- *Mục tiêu:* người gầy và người tập xà thấy mình trong câu hỏi đầu tiên.
- *Giá trị:* trúng hai nhóm người dùng Việt mà app quốc tế bỏ qua.
- *Thay đổi:* bước 1 thêm "Tăng cân" (mô tả: "Ăn dư có kiểm soát, tăng cơ là chính"). Bước 2 thêm "Xà, công viên". Lớp `OnboardingGoal` ánh xạ xuống `TrainingGoal` và mức calo dư. Màn tóm tắt hiện một câu giải thích vì sao lịch này hợp. Đổi "Tạo plan & vào tập" thành "Tạo lịch & vào tập". Không hỏi quyền thông báo ở đây.
- *Nghiệm thu:* test đơn vị ánh xạ mục tiêu → giáo án và calo; lịch sinh cho "Xà, công viên" không có bài cần máy hay tạ đòn; vẫn hoàn tất được bằng 4 lần chạm; ảnh 4 bước tối/sáng và cỡ chữ 1,3.

### 4.3 Đợt 2: thứ khiến người ta muốn mở app

| Mã | Tên | Track | Effort | Phụ thuộc | Package/tệp sở hữu |
|---|---|---|---|---|---|
| W2-A | Widget Hôm nay và Tuần này | Wow | M | W1-0, W1-C | `widget/` (mới), `res/xml/*widget*`, `res/layout` nếu cần |
| W2-B | Thành tựu | Wow | M | W1-C | `domain/achievements/` (mới), `ui/achievements/` (mới) |
| W2-C | Tổng kết tháng và năm | Wow | L | W1-A | `domain/recap/` (mới), `ui/recap/` (mới), `ui/diary/WeeklyRecap*.kt` |
| W2-D | Màn hoàn thành buổi tập | Wow | M | W1-A, W1-C | `ui/workout/SessionFinishedContent.kt`, `ui/workout/finish/` (mới) |
| W2-E | Hệ chuyển động và điều hướng | Craft | M | W1-0 | `ui/navigation/`, `ui/theme/Motion.kt`, `ui/common/EntranceAnimation.kt`, `ui/common/PressScale.kt` |
| W2-F | Rung và âm thanh có ngữ nghĩa | Wow | S | W1-0 | `feedback/` (mới), `ui/common/HrHaptics.kt` (mới), `ui/settings/` |
| W2-G | Chiều sâu ghi set (schema v29) | Craft | L | W1-B | `ui/workout/` trừ `SessionFinishedContent.kt`, `data/local/` (migration), `domain/PlateCalculator.kt`, `domain/LoadCalculator.kt` |
| W2-H | Tiến độ: lịch nhiệt, trục, sơ đồ cơ | Wow | L | không | `ui/diary/DiaryScreen.kt`, `ui/calendar/`, `ui/common/charts/` (mới), `ui/common/musclemap/` (mới) |
| W2-I | Giáo án: thẻ, tên Việt, nhận tệp | Craft | M | ⚑ bảng thuật ngữ | `ui/programs/`, `ui/monthlyplan/`, `util/ProgramFile.kt` |
| W2-J | Dinh dưỡng: tuần, cỡ tô, ăn dư | Craft | M | W1-F | `ui/nutrition/`, `domain/Nutrition*.kt`, `domain/FoodLog.kt` |

**W2-A Widget Hôm nay và Tuần này**
- *Mục tiêu:* app hiện diện trên màn hình chính.
- *Thay đổi:* Glance. "Hôm nay" 4×2 co về 2×2: tên buổi, số bài, nút "Tập"; ngày nghỉ hiện "Hôm nay nghỉ, mai: …". "Tuần này" 2×2: vòng buổi/tuần và chuỗi tuần. Cập nhật khi xong buổi và lúc qua ngày. Có `previewImage` và generated preview (API 35+). Màu thương hiệu, sáng/tối. Sau buổi tập đầu tiên, màn hoàn thành hiện một lần lời mời ghim widget (`requestPinAppWidget`).
- *Nghiệm thu:* test đơn vị cho bộ dựng trạng thái widget (có lịch, ngày nghỉ, đang tập dở, chưa onboarding); ảnh launcher MuMu tối/sáng hai kích thước; câu chữ không có "bạn đã bỏ lỡ".

**W2-B Thành tựu**
- *Mục tiêu:* ghi nhận thành quả thật, không game hoá rỗng.
- *Thay đổi:* `AchievementCatalog` khoảng 30 huy hiệu trong 5 nhóm: Bền bỉ (tuần đạt), Khối lượng (tổng tấn, có so sánh vui: "bằng một con voi"), Kỷ lục (PR theo bài chính, mốc theo trọng lượng cơ thể), Thói quen (tập sáng sớm, ghi ăn 7 ngày), Dấu mốc (buổi 1/10/50/100, Tết vẫn tập). Tính thuần từ dữ liệu; preferences lưu "đã xem". Màn Thành tựu: lưới huy hiệu, cái chưa đạt hiện tiến độ. Huy hiệu vẽ bằng Compose vector. Mỗi huy hiệu chia sẻ được qua `ui/share/`. Lối vào: một dòng ở Hồ sơ và một dòng ở Tiến độ.
- *Nghiệm thu:* test đơn vị cho từng quy tắc (≥ 60 ca); không huy hiệu nào đạt được nếu không tập hoặc không ghi thật; ảnh lưới và chi tiết tối/sáng, cỡ chữ 1,3.

**W2-C Tổng kết tháng và năm**
- *Mục tiêu:* thứ Strava vừa khoá, ở đây miễn phí.
- *Thay đổi:* `RecapEngine(range)` thuần: số buổi, tổng kg, giờ tập, tháng/tuần năng suất nhất, top 3 bài, PR lớn nhất, nhóm cơ ưu ái, chuỗi tuần dài nhất, giờ hay tập, một "danh hiệu" vui theo kiểu tập. `ui/recap/`: 6–8 trang dạng story vuốt ngang, mỗi trang một số lớn có hoạt ảnh đếm, trang cuối là thẻ tổng hợp. Mỗi trang chia sẻ được. Tổng kết năm hiện từ 15/12 đến 31/1 khi có ≥ 10 buổi; tổng kết tháng có từ ngày 1 tháng sau. Tổng kết tuần hiện có chuyển sang dùng chung engine và thẻ.
- *Nghiệm thu:* test đơn vị cho engine (0 buổi, 1 buổi, qua năm, chỉ bodyweight); test Compose vuốt hết trang và chia sẻ; giảm chuyển động thì số hiện tĩnh; bộ ảnh story tối/sáng; dữ liệu mẫu 120 buổi dựng trong dưới 300 ms trên JVM.

**W2-D Màn hoàn thành buổi tập**
- *Mục tiêu:* 10 giây đáng nhớ nhất của mỗi buổi.
- *Thay đổi:* thay bố cục thưa hiện tại bằng trình tự: tiêu đề + confetti chỉ khi có PR hoặc đạt mục tiêu tuần → 3 số chính đếm lên → danh sách PR của buổi → so với lần trước cùng buổi ("+450 kg, +2 rep") → vòng tuần nhích thêm một nấc → huy hiệu mới nếu có → Chia sẻ / Lưu thành mẫu / Về Home. Ghi chú và đánh giá cảm nhận buổi tập (3 mức) tuỳ chọn.
- *Nghiệm thu:* test Compose cho 4 biến thể (không PR, có PR, đạt tuần, buổi đầu tiên); không khoảng trống lớn ở màn 360×640 dp; cỡ chữ 2,0 không cắt chữ; ảnh 4 biến thể tối/sáng.

**W2-E Hệ chuyển động và điều hướng**
- *Mục tiêu:* mỗi chuyển cảnh trả lời "từ đâu đến, đi đâu".
- *Thay đổi:* `Motion` thêm token thời lượng và easing, bỏ số rời. NavHost: tab cấp một fade-through; đi sâu thì trượt ngang nhẹ kèm fade; sheet giữ nguyên. Shared element: ảnh bài tập từ thư viện → chi tiết, thẻ giáo án → chi tiết (thêm modifier qua một hàm dùng chung, mỗi màn một dòng). Bật predictive back và kiểm từng `BackHandler`. Thang thời lượng hệ thống = 0 thì mọi chuyển cảnh thành cắt.
- *Nghiệm thu:* video ngắn hoặc chuỗi ảnh cho 3 chuyển cảnh; `dumpsys gfxinfo` khi chuyển tab và mở chi tiết, ghi tỉ lệ khung chậm vào PROGRESS.md; Maestro 01–06 vẫn qua; nút Back ở onboarding và màn tập không đổi hành vi.

**W2-F Rung và âm thanh có ngữ nghĩa**
- *Mục tiêu:* tay cảm nhận được "xong set" khác "sai" khác "PR".
- *Thay đổi:* `HrHaptics` với các sự kiện `setDone` (Confirm), `reject`, `tick` (SegmentTick cho nút ±), `toggle`, `milestone`; `restEnd` giữ mẫu rung hiện có. `feedback/SoundPlayer` bằng `SoundPool`: hết nghỉ, PR, hoàn thành; âm tự tổng hợp hoặc CC0 dưới 60 KB mỗi tệp, ghi nguồn vào credits. Cài đặt › Phản hồi: ba công tắc. Mục này chỉ tạo API và gắn vào màn tập; các màn khác chuyển dần ở Đợt 3.
- *Nghiệm thu:* test đơn vị cho bảng sự kiện → loại rung và việc tôn trọng công tắc; không còn `HapticFeedbackType.LongPress` trong `ui/workout/`; âm không phát khi máy im lặng; ảnh mục Phản hồi.

**W2-G Chiều sâu ghi set (schema v29)**
- *Mục tiêu:* bỏ tính năng giả, thêm thứ người tập lâu cần.
- *Thay đổi:* migration v29: `SetLogEntity.setType` (WARMUP, NORMAL, DROP, FAILURE; điền từ `isWarmup`), `rpe` nullable; bảng nhỏ cho đòn tạ tuỳ chỉnh hoặc lưu preferences. Bộ chọn kỹ thuật chỉ còn thứ hoạt động thật. Chạm số thứ tự set để đổi loại; set khởi động không tính vào volume và PR. RPE tuỳ chọn, tắt mặc định. Bánh tạ: thêm đòn tuỳ chỉnh (Smith, EZ, 10 kg) và bộ bánh sẵn có. Gợi ý tăng tiến kép: đủ rep trần ở mọi set thì đề xuất +2,5 kg lần sau, hiện ở dòng "Lần trước". Sắp xếp lại bài trong buổi bằng nút lên/xuống (không chỉ kéo). Tách `WorkoutViewModel.kt` (1.634 dòng) theo trách nhiệm nếu làm được mà không đổi hành vi.
- *Nghiệm thu:* test migration v28 → v29 trên schema JSON đã lưu; test đơn vị cho PR/volume bỏ qua khởi động, cho gợi ý tăng tiến, cho bánh tạ với đòn lạ; sao lưu v28 khôi phục được vào v29; Maestro luồng tập qua; ảnh bộ chọn loại set, RPE, đòn tuỳ chỉnh.

**W2-H Tiến độ: lịch nhiệt, trục, sơ đồ cơ**
- *Mục tiêu:* biểu đồ nói được một câu, và nhìn là muốn lấp đầy.
- *Thay đổi:* `ui/common/charts/`: cột có trục giá trị 3 vạch và nhãn đỉnh, đường có chấm PR chú thích trực tiếp, sparkline có đường nền. Lịch nhiệt 52 tuần × 7 ngày (4 bậc màu, chạm xem ngày) ở Tiến độ và màn Lịch. `MuscleMap` trước/sau tự vẽ bằng vector, tô theo số set; thay lưới ô ở "Cân bằng nhóm cơ" và dùng lại ở chi tiết bài tập, màn hoàn thành. Mỗi biểu đồ có một câu kết luận và `contentDescription` tóm tắt.
- *Nghiệm thu:* test đơn vị cho việc chia bậc màu và sinh nhãn trục; test semantics: mỗi biểu đồ có mô tả; đọc được khi chuyển ảnh sang thang xám; 2 năm dữ liệu mẫu cuộn không giật (ghi số `gfxinfo`); ảnh tối/sáng.

**W2-I Giáo án: thẻ, tên Việt, nhận tệp**
- *Mục tiêu:* chọn giáo án bằng mắt, và nhận giáo án từ Zalo bằng một chạm.
- *Thay đổi:* thẻ giáo án: bỏ nhãn "MIỄN PHÍ", thay glyph bằng `MuscleMap` thu nhỏ hoặc hình bài tiêu biểu, thêm dòng "hợp với ai". Lớp nhãn hiển thị cho tên buổi ("Thân trên A"), không đổi dữ liệu lưu. Chi tiết giáo án: lộ trình tuần, tuần giảm tải được đánh dấu. Intent-filter cho tệp giáo án (`.fitviet.json`, `application/json`) mở màn xem trước rồi mới nhập; kiểm tra kích thước và `schemaVersion`; nhập trùng thì hỏi. Tách `ProgramsListScreen.kt`.
- *Nghiệm thu:* test đơn vị cho bộ đọc tệp (hỏng, quá lớn, phiên bản mới hơn, trùng); `adb shell am start -a VIEW` với tệp mẫu mở đúng màn xem trước; ảnh danh sách và chi tiết tối/sáng; không còn "Upper A" trên giao diện tiếng Việt.

**W2-J Dinh dưỡng: tuần, cỡ tô, ăn dư**
- *Mục tiêu:* ghi món Việt sát thực tế hơn và có góc nhìn tuần.
- *Thay đổi:* cỡ khẩu phần nhanh Nhỏ/Vừa/Lớn cho món nước và cơm (hệ số trên khẩu phần chuẩn, sửa được gram). Thẻ "Tuần này": trung bình calo và đạm, số ngày đã ghi, không dùng màu đỏ. Chế độ ăn dư cho mục tiêu tăng cân: vòng calo đổi câu chữ thành "còn thiếu … để đạt". Sao chép cả ngày sang ngày khác. Sửa hiển thị món tự tạo không dấu nếu do dữ liệu seed.
- *Nghiệm thu:* test đơn vị cho hệ số khẩu phần và trung bình tuần (ngày không ghi không tính là 0); ảnh thẻ tuần, bộ chọn cỡ, chế độ ăn dư tối/sáng; tìm "pho bo" vẫn ra kết quả trong 100 ms với 463 món.

### 4.4 Đợt 3: mài bóng toàn bộ và chiều sâu

Ba mục quét A/B/C chia theo package nên không trùng tệp. Mỗi mục quét làm cùng một danh sách: vùng chạm 48 dp, cỡ chữ ≥ 12 sp, cỡ chữ hệ thống 2,0, semantics và thứ tự đọc, trạng thái rỗng/lỗi có hành động, chuyển chuỗi cứng sang `strings`, áp bảng thuật ngữ, chuyển haptic sang `HrHaptics`, gắn `MuscleMap` và shared element nơi hợp lý.

| Mã | Tên | Track | Effort | Phụ thuộc | Package/tệp sở hữu |
|---|---|---|---|---|---|
| W3-A | Quét: tập và bài tập | Craft | L | W1-E, W2-F, W2-G, W2-H | `ui/workout/`, `ui/exercise/`, `ui/handbook/`, `ui/quickgenerate/` |
| W3-B | Quét: dinh dưỡng | Craft | M | W1-E, W2-F, W2-J | `ui/nutrition/` |
| W3-C | Quét: Home, Tiến độ, Hồ sơ, Giáo án, Onboarding, Nhắc nhở | Craft | L | W1-E, W2-F | `ui/dashboard/`, `ui/diary/`, `ui/profile/`, `ui/programs/`, `ui/monthlyplan/`, `ui/onboarding/`, `ui/reminders/`, `ui/calendar/`, `ui/health/` |
| W3-D | Dọn mã chết, ngân sách hiệu năng | Craft | M | mọi mục Đợt 2 | `ui/community/` (xoá), `ui/workout/ShareComposerOverlay.kt` (xoá), `domain/CommunityFilter.kt`, `benchmark/`, `PROGRESS.md` |
| W3-E | Trợ giúp, Có gì mới, Góp ý | Craft | M | ⚑ địa chỉ góp ý | `ui/help/` (mới), `ui/legal/AboutScreen.kt`, `assets/help/` |
| W3-F | Lộ trình kỹ năng calisthenics | Wow | L | W2-B | `domain/skills/` (mới), `ui/skills/` (mới), `data/local/seed/` (tệp mới) |
| W3-G | Nhập CSV từ Hevy và Strong | Wow | L | W1-D, W2-G | `data/importer/` (mới), `ui/settings/` |
| W3-H | Thông báo nhắc thông minh, lối tắt | Wow | M | W1-C | `reminders/Reminder*.kt`, `res/xml/shortcuts.xml` |
| W3-I | Sẵn sàng màn hình lớn | Craft | M | W2-E | `ui/navigation/BottomNavBar.kt`, `MainActivity.kt` |

**W3-A, W3-B, W3-C Quét từng nhóm màn**
- *Mục tiêu:* đạt 15 tiêu chí NC R2 §A8 trên mọi màn.
- *Nghiệm thu chung:* danh sách nợ cỡ chữ của W1-E về 0 trong package mình giữ; không còn chuỗi tiếng Việt viết cứng trong package (test quét mã nguồn); test semantics Compose: mọi phần tử bấm được có nhãn và vùng chạm ≥ 48 dp; ảnh mọi màn chính ở cỡ chữ 2,0 không cắt chữ, không mất nút; mỗi danh sách có trạng thái rỗng kèm hành động; bản Anh không lẫn tiếng Việt.
- *Riêng W3-A:* test semantics đi hết luồng bắt đầu → ghi set → nghỉ → kết thúc; thanh kéo và sắp xếp có phương án chạm; bài tự tạo sửa và xoá được.
- *Riêng W3-C:* thanh kéo so ảnh trước/sau có nút bước; màn Nhắc nhở giải thích sẽ gửi gì trước khi xin quyền.

**W3-D Dọn mã chết, ngân sách hiệu năng**
- *Thay đổi:* xoá Community, `ShareComposerOverlay`, trường share composer trong `WorkoutUiState`, chuỗi không dùng, phông không dùng (nếu `w4-acra-perf` chưa xoá). Giữ bảng `CommunityPostEntity` trong schema, không migration. Chạy macrobenchmark của `w4-acra-perf`, ghi cold start, khung chậm khi cuộn thư viện và Tiến độ, kích thước APK release.
- *Nghiệm thu:* build và toàn bộ test xanh; bảng số đo thật trong PROGRESS.md với tên máy; ngân sách đề xuất: cold start < 1,5 giây trên MuMu có baseline profile, APK release ≤ 12 MB, không khung > 700 ms. Vượt ngân sách thì mở mục sửa, không tự hạ ngưỡng.

**W3-E Trợ giúp, Có gì mới, Góp ý**
- *Thay đổi:* `ui/help/`: 15–20 câu hỏi thường gặp, offline, tìm được (chuyển máy, sao lưu, cách tính 1RM, cách tính calo, vì sao chuỗi theo tuần, quyền riêng tư). "Có gì mới" hiện một lần sau cập nhật, tối đa 3 mục, đọc từ `assets/help/changelog.json`. "Gửi góp ý": mở ứng dụng thư với tiêu đề và thông tin phiên bản điền sẵn, không gửi gì tự động. Trang Giới thiệu thêm cam kết ngắn: miễn phí, không quảng cáo, dữ liệu trên máy.
- *Nghiệm thu:* test đơn vị bộ đọc changelog và điều kiện hiện một lần; ảnh ba màn tối/sáng; nội dung trợ giúp khớp hành vi thật của app (đối chiếu từng câu).

**W3-F Lộ trình kỹ năng calisthenics**
- *Thay đổi:* 6 cây kỹ năng (hít xà, chống đẩy, dip, squat một chân, treo gập bụng, trồng chuối), mỗi cây 5–7 bậc dùng bài có sẵn trong thư viện; bậc mở khi đạt tiêu chí rep × set ghi trong nhật ký. Màn cây kỹ năng với trạng thái đã mở/đang tập/khoá; mở bậc mới thì ăn mừng và có huy hiệu.
- *Nghiệm thu:* test đơn vị cho luật mở bậc; mọi bậc trỏ tới bài tồn tại trong seed (test); nội dung có nguồn tham khảo ghi trong credits; ảnh cây kỹ năng tối/sáng.

**W3-G Nhập CSV từ Hevy và Strong**
- *Thay đổi:* đọc hai định dạng CSV, khớp tên bài Anh với `nameEn` (chuẩn hoá, bảng bí danh), bài không khớp thì cho người dùng chọn hoặc tạo bài riêng; xem trước số buổi/set trước khi ghi; nhập hai lần không nhân đôi.
- *Nghiệm thu:* tệp mẫu tự dựng theo định dạng công khai của hai app (không dùng dữ liệu người thật); test đơn vị cho bộ đọc, bộ khớp, chống trùng; đơn vị lb đổi đúng; ảnh luồng nhập.

**W3-H Thông báo nhắc thông minh, lối tắt**
- *Thay đổi:* nội dung nhắc theo ngữ cảnh: tên buổi hôm nay và thời lượng; "còn 1 buổi là đạt tuần"; không nhắc khi đã tập hoặc đang Tạm nghỉ; tối đa 1 thông báo mỗi ngày; không câu chữ gây tội lỗi. Hành động nhanh "Bắt đầu" và "Để mai". App shortcuts: Bắt đầu buổi tập, Ghi bữa ăn, Ghi cân nặng.
- *Nghiệm thu:* test đơn vị cho bộ chọn nội dung (8 ngữ cảnh) và trần 1 thông báo/ngày; ảnh khay thông báo và menu lối tắt.

**W3-I Sẵn sàng màn hình lớn**
- *Thay đổi:* không khoá hướng; giữ trạng thái khi xoay và đổi kích thước (đặc biệt màn tập và sheet đang mở); nội dung giới hạn bề rộng 600 dp và canh giữa trên màn rộng; thanh điều hướng chuyển sang rail khi rộng.
- *Nghiệm thu:* MuMu ở độ phân giải máy tính bảng và chế độ ngang: 5 màn chính không vỡ; xoay giữa buổi tập không mất set và không làm lại đồng hồ nghỉ.

### 4.5 Hai track xuyên suốt

- **Wow:** W1-A, W1-B, W1-C, W2-A, W2-B, W2-C, W2-D, W2-F, W2-H, W3-F, W3-G, W3-H.
- **Craft:** W1-0, W1-D, W1-E, W1-F, W2-E, W2-G, W2-I, W2-J, W3-A, W3-B, W3-C, W3-D, W3-E, W3-I.

### 4.6 Thứ tự gộp đề xuất

- Đợt 1: W1-0 → (W1-E, W1-C, W1-D, W1-F song song) → W1-A → W1-B.
- Đợt 2: W2-F → W2-G → (W2-H, W2-B, W2-I, W2-J, W2-A song song) → W2-C → W2-D → W2-E. W2-E gộp cuối vì chạm NavHost nhiều nhất.
- Đợt 3: (W3-A, W3-B, W3-C song song) → W3-E, W3-F, W3-G, W3-H → W3-I → W3-D.

Điểm chạm chung cần điều phối viên để ý: `SessionFinishedContent.kt` (W1-A rồi W2-D), `ui/settings/` (W1-D rồi W2-F rồi W3-G), `ui/workout/WorkoutViewModel.kt` (W1-B rồi W2-G rồi W3-A), `ui/diary/DiaryScreen.kt` (W2-H rồi W3-C). Các cặp này nằm ở đợt khác nhau hoặc đã xếp tuần tự ở trên.

---

## 5. Dự kiến điểm sau ba đợt

| Mảng | Hiện tại | Sau Đợt 1 | Sau Đợt 2 | Sau Đợt 3 |
|---|---|---|---|---|
| Onboarding | 7,5 | 8,5 | 8,5 | 9 |
| Home | 7 | 8 | 8,5 | 9 |
| Ghi buổi tập | 8 | 8,5 | 9,5 | 9,5 |
| Giáo án | 6,5 | 6,5 | 8 | 8,5 |
| Thư viện bài tập | 7 | 7 | 7,5 | 8,5 |
| Dinh dưỡng | 7 | 7 | 8 | 8,5 |
| Tiến độ | 7,5 | 7,5 | 9 | 9 |
| Cài đặt, niềm tin | 7 | 8 | 8,5 | 9 |
| Hệ thống thiết kế | 7,5 | 8 | 8,5 | 9 |
| Chuyển động, niềm vui | 5,5 | 6 | 8,5 | 9 |
| Trợ năng | 6,5 | 7,5 | 7,5 | 9 |
| Hiệu năng | 6 | 6,5 | 7 | 8,5 (khi có số đo) |
| Nội dung | 6,5 | 6,5 | 7 | 8 |
| Bản địa hoá | 7,5 | 8 | 8,5 | 9 |
| Gắn kết | 5 | 7 | 8,5 | 9 |
| Chia sẻ | 4 | 7 | 9 | 9 |

Đây là dự kiến, không phải kết quả. Sau mỗi đợt nên chấm lại bằng ảnh chụp thật.

---

## 6. Ngoài phạm vi và hướng tương lai

- **Không làm ở ba đợt này:** tài khoản, đồng bộ, feed cộng đồng, AI, quét mã vạch, crash analytics, thanh toán, Wear OS, lưu trữ video, in-app review.
- **Giữ cửa cho bản PT/phòng tập** (Hevy Coach, Trainerize, Everfit định giá theo số học viên, NC R2 §B): dữ liệu đã có `uuid`, `updatedAt`, xoá mềm; tệp giáo án có phiên bản. W2-I thêm nhận tệp từ Zalo, là bước đầu của "PT giao giáo án". Giả định PT đang giao giáo án qua Zalo/Excel **chưa có nguồn xác nhận** (NC R4 §5); nên phỏng vấn 5–10 PT trước khi đầu tư bản B2B.
- **Media bài tập:** video hoặc hoạt ảnh do nhánh media riêng xử lý; backlog này chỉ thêm sơ đồ cơ.
- **Pháp lý khi mở backend:** Luật 91/2025/QH15 và Nghị định 356/2025; cần màn đồng thuận riêng và luật sư xem trước.

---

## 7. Việc cần chủ app quyết (⚑)

1. **`targetSdk 36`** trong W1-0. Đề xuất: đồng ý nếu test và Maestro qua.
2. **Bảng thuật ngữ Việt/Anh** (khoảng 40 mục: tên buổi, "lịch tập" thay "plan", set/rep/PR giữ nguyên). Chặn W2-I và phần câu chữ của Đợt 3. Đề xuất: agent soạn bảng, chủ app duyệt một lần.
3. **Mặc định âm thanh:** hết giờ nghỉ bật, PR và hoàn thành tắt.
4. **Địa chỉ nhận góp ý** cho W3-E (thư điện tử hoặc nhóm Zalo). Chưa có thì W3-E phát hành không có nút góp ý.
5. **Thử trên máy thật:** TalkBack trọn luồng tập, và thông báo/chuông nghỉ trên một máy Xiaomi hoặc Oppo. MuMu không thay được hai phép thử này.
6. **Tên trạng thái "Tạm nghỉ"** và việc có lý do "Tết" sẵn trong danh sách.

---

## 8. Điều bản audit này chưa kiểm được

- Chưa chạy app: mọi nhận xét về cảm giác chuyển động, độ trễ, rung là suy từ code.
- Chưa xem ảnh của các màn: Tổng kết tuần, Lịch tập, Chi tiết giáo án tháng, Nhắc nhở, Hồ sơ (bản mới), vì `docs/ui/` chưa có.
- Ảnh `33-live-pr-light.png` (thanh nghỉ khó đọc ở giao diện sáng) có thể là khung hình giữa lúc mờ dần; W1-E phải tái hiện trước khi sửa.
- Chưa đọc đánh giá gốc của người dùng trên Google Play về đối thủ; các "lỗ hổng đối thủ" dựa trên App Store, Trustpilot và báo chí (NC R1, phần giới hạn).
- Số phiên bản thư viện trong NC R3 cần mở lại trang gốc trước khi ghim.
