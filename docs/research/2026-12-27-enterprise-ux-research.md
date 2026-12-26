# FitViet: Nghiên cứu chuẩn "enterprise" và UX hàng đầu (2026-12-27)

Người soạn: Fable (điều phối 4 lượt nghiên cứu web song song, ngày tra cứu 26/12/2026). Tài liệu này là đầu vào cho bản audit và backlog ở `docs/research/2026-12-27-audit-and-plan-grilling.md`.

**Cách đọc**

- Mỗi nhận định có URL nguồn ngay sau nó. Mục ghi **(chưa kiểm chứng)** là điều chưa xác nhận được từ nguồn sơ cấp trong lượt tra cứu này; đừng dùng làm căn cứ duy nhất cho một quyết định.
- Số phiên bản thư viện (Compose Material 3, Glance, Vico…) được đọc qua công cụ tóm tắt trang release notes. Phải mở lại trang gốc trước khi ghim vào `gradle/libs.versions.toml`.
- Phần pháp lý tóm tắt bản tin của hãng luật và kiểm toán, không phải tư vấn pháp lý.
- Số liệu Duolingo là số tự công bố. Số liệu thị trường từ báo cáo thương mại chỉ là ước tính và lệch nhau nhiều lần.

## 0. Mười kết luận dùng để ra quyết định

1. **Vòng ghi set của FitViet đã ngang chuẩn tối thiểu của Hevy/Strong** (điền sẵn lần trước, giờ nghỉ tự chạy ±15 giây, máy tính bánh tạ, khởi động, superset, báo PR tức thì). Khoảng cách còn lại nằm ngoài màn hình tập: thông báo thường trực có đồng hồ đếm ngược, widget, thẻ chia sẻ, tổng kết năm. Xem mục R1 §1 và §7.
2. **Lợi thế của app miễn phí là thứ đối thủ đang khoá**: Hevy giới hạn 4 routine và khoảng 3 tháng lịch sử, Strong 3 routine, Strava khoá tổng kết năm từ 12/2025, MyFitnessPal thu phí quét mã vạch. Tổng kết năm và lịch sử không giới hạn, miễn phí, là thông điệp bán hàng có sẵn. Xem R1 §7.
3. **Streak phải "mềm"**. Chuỗi đứt làm giảm gắn kết về sau, nhẹ hơn khi sửa được (Silverman & Barasch, JCR 2023). Duolingo tăng giữ chân ngày 14 thêm 3,3% khi hạ ngưỡng giữ chuỗi. Người tập tạ 3–4 buổi/tuần không thể có chuỗi ngày, nên đơn vị đúng là **tuần đạt mục tiêu**. Xem R1 §5.
4. **Thông báo là kênh phải bảo vệ**: không xin quyền ở lần mở đầu, nói rõ sẽ gửi gì, có cài đặt tắt từng loại trong app (NN/g). Xem R1 §7.
5. **Android 16 có Live Updates và tài liệu nêu đích danh "starting a workout" là trường hợp hợp lệ**. Cần `compileSdk 36`; máy cũ dùng thông báo thường trực có chronometer. Xem R3 §8.
6. **Chia sẻ ở Việt Nam là Zalo trước** (78–80 triệu MAU), rồi Facebook và TikTok; Instagram nhỏ hơn 6–7 lần. Thẻ ảnh cần hai tỉ lệ 9:16 và 4:5, chữ to để còn đọc được sau khi nén. Xem R4 §6.
7. **Khủng hoảng niềm tin phòng gym 2024–2026** (California Fitness đóng hơn 10 chi nhánh, thẻ trả trước tới 2027–2029 có nguy cơ mất) làm cho "miễn phí thật, dữ liệu của bạn, xuất được, không ép mua" thành định vị trúng nỗi đau. Xem R4 §1.
8. **Tăng cân là mục tiêu thật ở Việt Nam** (17,5% người trưởng thành thiếu cân năm 2016) và calisthenics là cộng đồng Gen Z có động lực "mở khoá kỹ năng". Onboarding hiện chỉ có tăng cơ, giảm mỡ, khoẻ mạnh. Xem R4 §3.
9. **Chuẩn "enterprise" áp vào app miễn phí quy về 15 tiêu chí đo được** (mất 0 set khi bị kill, xuất CSV + JSON khứ hồi, chạm ≥ 48 dp, tương phản ≥ 4,5:1, cỡ chữ 200%, TalkBack đi hết luồng tập, cold start có Baseline Profile…). Xem R2 §A8.
10. **Luật Bảo vệ dữ liệu cá nhân 91/2025/QH15 đã có hiệu lực từ 1/1/2026** và dữ liệu sức khoẻ là dữ liệu nhạy cảm. Khi dữ liệu chỉ nằm trên máy thì chưa phát sinh nghĩa vụ thu thập; nghĩa vụ xuất hiện ngay khi thêm tài khoản, đồng bộ hoặc analytics. Đây là lý do giữ offline-first ở đợt này. Xem R2 §A2.

## Mục lục

- R1: Benchmark UX các app dẫn đầu
- R2: Chuẩn "enterprise-grade" và sản phẩm B2B (hướng tương lai)
- R3: UI craft 2025–2026 cho Android/Compose
- R4: Thị trường Việt Nam

---

## R1 — Benchmark UX các app dẫn đầu (fitness, dinh dưỡng, thói quen)

> Phạm vi: nghiên cứu web ngày 26/12/2026. Mỗi nhận định kèm URL nguồn. Mục ghi "(chưa kiểm chứng)" là điều tôi không xác nhận được từ nguồn đã đọc. Lưu ý: trang hevyapp.com và bài tổng hợp tính năng trên help.hevyapp.com chặn truy cập tự động (HTTP 403), nên phần Hevy dựa trên App Store listing, các bài trợ giúp riêng lẻ qua kết quả tìm kiếm và review bên thứ ba. Giá cả thay đổi theo vùng và thời điểm.

### 1. Nhóm ghi nhật ký tập tạ (đối thủ trực tiếp)

#### Hevy
- **Vòng lặp cốt lõi:** hiển thị mức tạ/số rep buổi trước cho từng bài; ghi được superset, drop set, set khởi động, set tới ngưỡng; hẹn giờ nghỉ tự động giữa các set; chạy offline rồi đồng bộ. https://apps.apple.com/us/app/hevy-workout-tracker-gym-log/id1458862350
- **Ngoài app:** "Live Activity" trên cả iOS và Android cho xem buổi tập, theo dõi giờ nghỉ, đánh dấu xong set mà không cần mở khoá; có nút ±15 giây và bỏ qua. https://help.hevyapp.com/hc/en-us/articles/35649846517399
- **Widget:** nhiều widget màn hình chính, gồm widget streak và widget bắt đầu buổi tập. https://help.hevyapp.com/hc/en-us/articles/36956630666647
- **Khoảnh khắc vui:** "Live PR" báo kỷ lục ngay trong buổi tập (1RM ước tính, tạ nặng nhất, volume set, nhiều rep nhất, thời lượng); là tuỳ chọn bật/tắt trong cài đặt. https://help.hevyapp.com/hc/en-us/articles/36012016405655
- **Chia sẻ:** tổng kết năm phát hành mỗi tháng 12 (tháng năng suất nhất, lịch tập cả năm, streak dài nhất, PR), chia sẻ được, cần tối thiểu 10 buổi. https://help.hevyapp.com/hc/en-us/articles/35700454899991 — Có feed bạn bè, so sánh mức tạ. https://apps.apple.com/us/app/hevy-workout-tracker-gym-log/id1458862350
- **Trực quan hoá:** biểu đồ tiến triển sức mạnh và PR theo từng bài, lịch tháng/năm/nhiều năm kèm streak, theo dõi cân nặng và số đo. (cùng URL App Store trên)
- **Ranh giới miễn phí:** bản free giới hạn 4 routine, 7 bài tập tự tạo, xem lịch sử khoảng 3 tháng; Pro mở khoá hết, thêm máy tính khởi động và thống kê nâng cao (theo kết quả tìm kiếm trích từ trang trợ giúp và review). https://help.hevyapp.com/hc/en-us/articles/33106320824727 và https://www.whistleout.com/CellPhones/Apps/hevy-app-review
- **Giá (Mỹ):** Pro 2,99–3,99 USD/tháng, 23,99 USD/năm, 74,99 USD trọn đời; 4,9★ trên 111 nghìn đánh giá. https://apps.apple.com/us/app/hevy-workout-tracker-gym-log/id1458862350
- **Phàn nàn:** bài bodyweight không được tính vào volume; chỉnh ngày cũ khi nhập lịch sử chậm (review trên cùng trang App Store). Hevy cảnh báo gỡ app khi đang tập dở sẽ mất buổi tập chưa lưu. https://help.hevyapp.com/hc/en-us/articles/38223672272791
- Máy tính đĩa tạ của Hevy: (chưa kiểm chứng).

#### Strong
- **Vòng lặp cốt lõi:** nhãn set (khởi động, failure, drop), superset, đếm ngược nghỉ tự động, máy tính khởi động và máy tính đĩa tạ, 1RM ước tính, biểu đồ volume/1RM, xuất CSV, cloud sync, đơn vị kg/lb hoặc trộn. https://apps.apple.com/us/app/strong-workout-tracker-gym-log/id464254577
- **Ngoài app:** Live Activity/Dynamic Island cho giờ nghỉ (bản 6.5.0), widget lịch và hoạt động (6.4.1). (cùng URL)
- **Ranh giới miễn phí:** lưu buổi tập không giới hạn nhưng chỉ 3 routine tự tạo; PRO 4,99 USD/tháng, 29,99 USD/năm, trọn đời 79,99–99,99 USD. (cùng URL)
- **Phàn nàn:** giới hạn 3 routine; máy tính đĩa không hỗ trợ thanh đòn lạ (thanh Smith 25 lb); không gộp được tạ + thời lượng (plank có tạ); phí thuê bao. (review trên cùng URL)

#### Fitbod
- Tự sinh buổi tập thích ứng; có màn "Recovery" hiển thị nhóm cơ đã hồi phục, người dùng sửa được danh sách nhóm cơ "tươi". https://apps.apple.com/app/id1041517543
- Giá khoảng 12,99 USD/tháng, gói năm 95,99 USD. https://www.techradar.com/health-fitness/fitbod-app-review
- **Phàn nàn:** hết dùng thử thì khoá toàn bộ, người dùng muốn có bản free hạn chế nhưng dùng được; có báo cáo bị khoá dù đã trả tiền, app chậm và hay treo. https://www.trustpilot.com/review/fitbod.me
- Số buổi miễn phí chính xác: (chưa kiểm chứng).

#### Ladder, Future, Peloton Strength+
- **Ladder:** chương trình theo "đội" do HLV dẫn dắt; app đồng hồ hiển thị động tác, timer, rep, nhịp tim. Không có gói miễn phí lâu dài: 29,99 USD/tháng hoặc 179,99 USD/năm, dùng thử 7 ngày. Điểm trừ: chỉ theo một lộ trình mỗi lúc, chỉ iOS, không hợp người mới hoàn toàn. https://www.garagegymreviews.com/ladder-app-review và https://apps.apple.com/us/app/ladder-strength-training-plans/id1502936453
- **Future:** HLV thật lên giáo án hằng tuần, nhắn tin trong app, hỏi thăm nhiều lần mỗi tuần; khoảng 199 USD/tháng (149 USD/tháng nếu trả năm); điểm giá trị/giá chỉ 3,5/5. https://www.garagegymreviews.com/future-app-review — Bài học: thứ người ta trả tiền là trách nhiệm giải trình với con người, không phải thư viện bài tập.
- **Peloton Strength+:** chương trình tự chọn nhịp nhiều tuần, bộ sinh buổi tập theo nhóm cơ/thời lượng/dụng cụ/trình độ, clip hướng dẫn, theo dõi tiến độ. https://www.onepeloton.com/press/articles/strength-app-dedicated-to-strength-training-launches-out-of-beta — Không tự đếm rep, người dùng tự nhập. https://www.pelobuddy.com/strength-plus-available-cost/ — Ra mắt giá 1 USD/tháng trong 6 tháng đầu, chỉ iOS tại Mỹ. https://t3.com/active/peloton-strength-app-launches-with-gym-ready-features-for-usd1

### 2. Nhóm nội dung dẫn dắt

- **Apple Fitness+:** "Custom Plans" dựng sẵn lịch theo hoạt động, thời lượng, HLV bạn hay chọn; "Stacks" xếp nhiều bài chạy liên tiếp; "Burn Bar" so nỗ lực với người đã tập cùng bài, xuất hiện sau 2 phút. https://support.apple.com/108761
- **Trợ năng:** "Audio Hints" là mô tả bằng lời bổ sung cho người mù/thị lực kém, tự bật khi dùng VoiceOver, chỉnh tốc độ đọc riêng. https://applevis.com/blog/apple-makes-fitness-workouts-more-accessible-blind-low-vision-subscribers-addition-audio-hints — Có "audio focus" (ưu tiên giọng HLV hoặc nhạc) và phụ đề. https://support.apple.com/en-ie/111096 — Phiên dịch ngôn ngữ ký hiệu, SharePlay: (chưa kiểm chứng).
- **Nike Training Club:** miễn phí hoàn toàn, thư viện khoảng 480–546 bài lọc theo nhóm cơ/dụng cụ/thời lượng. Phàn nàn: ít chương trình có cấu trúc và ngày càng ít đi, chỉ theo được một chương trình mỗi lúc, không tuỳ biến, không tương tác với HLV. https://www.garagegymreviews.com/nike-training-club-review và https://www.tomsguide.com/au/reviews/nike-training-club-app

### 3. Nhóm dinh dưỡng

- **MacroFactor:** onboarding ước tính TDEE bằng công thức chuẩn, sau đó thuật toán so lượng ăn với xu hướng cân nặng để tính mức tiêu hao thật. Thiết kế "trung lập với tuân thủ": bỏ ghi hoặc ăn lố không làm hỏng điều chỉnh hằng tuần, không cảnh báo, không số đỏ. Ghi nhanh: quét mã vạch, quét nhãn dinh dưỡng, sao chép bữa/cả ngày, lịch sử thông minh, nhập bằng giọng nói. https://macrofactor.com/macrofactor/ và https://apps.apple.com/app/id1553503471 — Tuyên bố "ít chạm nhất thị trường" là lời tự quảng cáo (chưa kiểm chứng độc lập).
- **MyFitnessPal:** từ 1/10/2022 quét mã vạch chuyển sang Premium (19,99 USD/tháng, 79,99 USD/năm); bản free vẫn tìm kiếm thủ công. https://digitaltrends.com/phones/myfitnesspal-barcode-scanning-not-free-premium-subscription — Phân tích review Google Play: người dùng phản đối việc gỡ quét mã miễn phí và tăng quảng cáo. https://kimola.com/reports/myfitnesspal-removes-free-barcode-scanner-feature-140890
- **Cronometer:** dữ liệu đã kiểm định thay vì do cộng đồng nhập, theo dõi tới 84 chất, bản free có quét mã vạch và mục tiêu vi chất tuỳ chỉnh. https://fortune.com/article/cronometer-review/ — Bản free có quảng cáo, Gold gỡ quảng cáo. https://cronometer.com/gold

### 4. Nhóm thiết bị đeo và cộng đồng

- **Whoop:** Strength Trainer cho xem volume, lịch sử và PR theo từng bài; Journal theo dõi hơn 140 thói quen và ảnh hưởng tới điểm Recovery. https://www.whoop.com/us/en/thelocker/2026-whats-new/ — Bắt buộc thuê bao, 199–359 USD/năm. https://whoop.com/us/en/membership/
- **Oura:** bản thiết kế lại (10/2025) gộp 5 tab thành 3 (Today, Vitals, My Health); Today là "tin chính trong ngày", xu hướng dài hạn mở từ 1 lên 12 tháng. https://ouraring.com/blog/new-oura-app-experience/ và https://9to5google.com/2025/10/20/oura-app-redesign/ — Phí thành viên 5,99 USD/tháng theo nguồn bên thứ ba (chưa kiểm chứng từ trang chính thức).
- **Strava:** năm 2020 đưa bảng xếp hạng segment đầy đủ, lập lộ trình, nhật ký tập luyện sang trả phí. https://www.bikeradar.com/news/strava-leaderboards-routes-subscription/ — Tháng 12/2025 khoá luôn "Year in Sport" sau gói khoảng 80 USD/năm, người dùng free phản ứng mạnh. https://road.cc/content/news/strava-year-sport-now-only-subscribers-317425 và https://www.t3.com/tech/dear-strava-we-have-a-paywall-problem-thats-gone-a-step-too-far

### 5. Nhóm thói quen và gamification

#### Duolingo (số liệu tự công bố)
- Tách streak khỏi mục tiêu ngày: chỉ cần 1 bài học là giữ streak. Kết quả: giữ chân ngày 14 tăng 3,3%, số người học hằng ngày có streak tăng 10,5% (người mới: 19%). Đánh đổi: ít người đạt mục tiêu ngày hơn. https://blog.duolingo.com/improving-the-streak
- Người đạt streak 7 ngày có khả năng học xong khoá cao gấp 3,6 lần; cho trang bị 2 Streak Freeze cùng lúc tăng người học hằng ngày 0,38%; hoạt ảnh mốc streak tăng giữ chân ngày 7 của người mới 1,7%. Chuỗi ngắn tạo động lực nhờ cảm giác thành tựu, chuỗi dài nhờ sợ mất. https://blog.duolingo.com/how-duolingo-streak-builds-habit
- Widget chỉ hiện 2 dữ liệu (hôm nay đã học chưa, streak bao nhiêu), linh vật hoảng dần khi gần nửa đêm; một nửa người cài widget có streak từ 6 tháng; lượt cài tăng vọt nhờ màn quảng bá sau bài học. https://blog.duolingo.com/widget-feature
- Thông báo: nguyên tắc "bảo vệ kênh", tăng số lượng phải được CEO duyệt, còn giờ gửi, câu chữ, hình ảnh thì thử nghiệm tự do. Thông báo "cứu streak" tối muộn là thắng lợi lớn đầu tiên. Bảng xếp hạng tăng thời gian học 17%. Sao chép cơ chế "đếm lượt" từ game khác: không có tác dụng. https://www.lennysnewsletter.com/p/how-duolingo-reignited-user-growth

#### Gentler Streak và Streaks
- **Gentler Streak** (Apple Design Award 2024, hạng mục Social Impact): https://developer.apple.com/design/awards/2024 — Đặt trạng thái ốm, chấn thương, nghỉ; đổi số liệu thành trạng thái thể lực bằng lời thường thay vì chỉ số dày đặc; giọng văn "ủng hộ nhưng không sến"; dữ liệu sức khoẻ ở trên máy; mỗi bản dịch thử với 15–20 người bản địa khoảng một tháng để chỉnh giọng. https://sketch.com/blog/gentler-streak
- **Streaks:** tối đa 24 thói quen, widget, tự tích khi dữ liệu Health đạt mục tiêu, thống kê streak hiện tại/tốt nhất và tỉ lệ hoàn thành; giá 5,99 USD. https://apps.apple.com/us/app/streaks/id963034692 — "Mua một lần" dựa trên lời người dùng (chưa kiểm chứng từ nhà phát triển).

### 6. Bối cảnh Việt Nam / Đông Nam Á

- **"Fitness Online":** trên Google Play, kết quả khớp là "Fitness: Gym & Bài Tập Thể Dục" của **FITNESS ONLINE LLC** (4,8★). https://play.google.com/store/search?q=Fitness%20Online%20t%E1%BA%ADp%20gym&c=apps&hl=vi — Liên hệ với TTM hay VTC: **(chưa kiểm chứng)**, không nguồn nào xác nhận; nhiều khả năng đây là nhà phát triển nước ngoài có bản dịch tiếng Việt.
- **WeFit:** mô hình thẻ tập đa phòng (hơn 300 phòng), ngừng toàn bộ dịch vụ 11/5/2020 và nộp đơn phá sản; nợ đối tác từ cuối 2019. https://saigoneer.com/saigon-technology/24641-gym-booking-startup-wefit-declares-bankruptcy-after-4-years-in-operation — Đây là marketplace, không phải app ghi nhật ký tập.
- **LEEP.APP:** nền tảng kết nối người tập, PT và địa điểm (nhà sáng lập CMG Asia), công bố hơn 25.000 người dùng khi ra mắt. https://bizhub.vietnamnews.vn/founder-of-cmg-asia-launches-fitness-app-post311188.html
- **App calo tiếng Việt có thật:** Wao (món đường phố, món nhà, đồ uống chuỗi; nhận diện ảnh AI, giọng nói, mã vạch) https://apps.apple.com/us/app/wao-calo-dinh-d%C6%B0%E1%BB%A1ng/id6737834587 ; Caloer (hàng nghìn thực phẩm Việt) https://apps.apple.com/us/app/caloer-t%C3%ADnh-calo-gi%E1%BA%A3m-c%C3%A2n/id6474173293 ; Eatsy (món ba miền, công thức tính sẵn calo) https://apps.apple.com/bt/app/eatsy-gi%E1%BA%A3m-c%C3%A2n-healthy/id1537221492 . Chất lượng dữ liệu chưa có đánh giá độc lập (chưa kiểm chứng). "iCare", "CaloFit": không tìm thấy (chưa kiểm chứng).
- **Khoảng trống:** không tìm thấy app Việt nào kết hợp ghi tạ kiểu Hevy/Strong với dinh dưỡng món Việt, miễn phí và offline (suy luận từ các kết quả trên, chưa kiểm chứng toàn diện).

### 7. Tổng hợp chéo

#### Chuẩn tối thiểu (thiếu là bị chê)
1. Điền sẵn mức tạ/rep buổi trước ngay trên dòng set. (Hevy, Strong — URL App Store ở mục 1)
2. Hẹn giờ nghỉ tự chạy khi tích xong set, chỉnh theo từng bài, có ±15 giây. https://help.hevyapp.com/hc/en-us/articles/35649846517399
3. Loại set (khởi động, drop, failure) và superset. https://apps.apple.com/us/app/strong-workout-tracker-gym-log/id464254577
4. Thông báo thường trực điều khiển buổi tập ngoài màn hình khoá. Android 16 có API thông báo tiến trình chính thức (`Notification.ProgressStyle`), tài liệu nêu ví dụ gọi xe/giao hàng; áp dụng cho giờ nghỉ là suy luận của tôi. https://developer.android.com/about/versions/16/features/progress-centric-notifications
5. Biểu đồ tiến triển theo bài, 1RM ước tính, danh sách PR. (Strong, Hevy)
6. Lịch tập tháng/năm kèm streak. (Hevy)
7. Máy tính đĩa tạ và máy tính khởi động, cho khai báo thanh đòn tuỳ ý. (Strong, kèm phàn nàn về thanh Smith)
8. Xuất dữ liệu CSV và sao lưu. (Strong)
9. Chạy offline. (Hevy)
10. Ghi món ăn nhanh: mã vạch, sao chép bữa, lịch sử. (MacroFactor, Cronometer)

#### Điểm khác biệt (tạo ham muốn dùng)
11. Báo PR tức thì ngay trong buổi tập. https://help.hevyapp.com/hc/en-us/articles/36012016405655
12. Thẻ chia sẻ sau buổi tập và tổng kết năm; Strava vừa khoá tính năng này, nên bản miễn phí là lợi thế rõ. https://road.cc/content/news/strava-year-sport-now-only-subscribers-317425
13. Widget streak tối giản, quảng bá ngay sau khi xong buổi. https://blog.duolingo.com/widget-feature
14. Streak "mềm": ngưỡng giữ chuỗi thấp, có đóng băng, có trạng thái ốm/chấn thương/nghỉ. https://blog.duolingo.com/improving-the-streak và https://sketch.com/blog/gentler-streak
15. Dinh dưỡng không phán xét (không số đỏ, không cảnh báo). https://macrofactor.com/macrofactor/
16. Bản đồ hồi phục nhóm cơ. https://apps.apple.com/app/id1041517543
17. Diễn giải số liệu bằng lời thường, một màn "hôm nay" duy nhất. https://sketch.com/blog/gentler-streak và https://ouraring.com/blog/new-oura-app-experience/
18. Bản địa hoá có kiểm thử giọng văn với người bản xứ. https://sketch.com/blog/gentler-streak
19. Hoạt ảnh mốc thành tích (tác động đo được 1,7% ở Duolingo). https://blog.duolingo.com/how-duolingo-streak-builds-habit
20. Trợ năng âm thanh: gợi ý bằng lời, tách âm lượng giọng và nhạc. https://support.apple.com/en-ie/111096

#### Lỗ hổng của đối thủ mà app miễn phí khai thác được
- Giới hạn routine (Strong 3, Hevy 4) và lịch sử 3 tháng của Hevy.
- Khoá cứng sau dùng thử (Fitbod, Ladder); thu phí tính năng từng miễn phí (MyFitnessPal mã vạch, Strava tổng kết năm).
- Quảng cáo ở bản free (Cronometer, MyFitnessPal).
- Chỉ có iOS (Ladder, Peloton Strength+): Android là khoảng trống.
- Thiếu món Việt và tiếng Việt chuẩn trong các app tạ quốc tế (suy luận, chưa kiểm chứng).

#### Phản mẫu cần tránh
- **Xin quyền thông báo ngay lần mở đầu**, không nói sẽ gửi gì, gửi dồn dập, gửi nội dung không liên quan, khó tắt: 5 lỗi NN/g nêu; nên có cài đặt thông báo ngay trong app. https://www.nngroup.com/articles/push-notification/
- **Tăng số lượng thông báo để kéo chỉ số:** người đã tắt thì không bật lại. https://www.lennysnewsletter.com/p/how-duolingo-reignited-user-growth
- **Tutorial dạng lật thẻ khi mở app:** NN/g thử với 70 người trên 4 app, nhóm bỏ qua tutorial hoàn thành tốt hơn (94% so với 91%) và thấy dễ hơn; khuyến nghị tránh onboarding khi có thể, chỉ hỏi thông tin bắt buộc. https://www.nngroup.com/articles/mobile-tutorials/ và https://www.nngroup.com/articles/mobile-app-onboarding/
- **Nhấn mạnh chuỗi bị đứt:** nghiên cứu Journal of Consumer Research (Silverman & Barasch, 2023, 7 thí nghiệm) cho thấy chuỗi đứt làm giảm gắn kết về sau, nặng hơn khi người dùng tự trách, nhẹ đi khi được "sửa" chuỗi. https://www.colorado.edu/business/faculty-research/2023/04/19/or-track-how-broken-streaks-affect-consumer-decisions và https://www.psychologytoday.com/us/blog/ulterior-motives/202306/how-broken-streaks-sap-motivation
- **Thông báo gây tội lỗi** ("chúng tôi nhớ bạn", linh vật thất vọng). https://thedecisionlab.com/insights/consumer-insights/streak-creep-the-perils-of-too-much-gamification
- **Gắn streak với mục tiêu cao:** gần 40% người dùng hai ngày liền mà không có streak là người đặt mục tiêu cao nhất. https://blog.duolingo.com/improving-the-streak
- **Bê cơ chế game không hợp ngữ cảnh.** https://www.lennysnewsletter.com/p/how-duolingo-reignited-user-growth
- **Tính PR sai ngữ cảnh** (kéo xà có trợ lực nhiều hơn vẫn báo PR): cần ghi rõ loại PR. https://help.hevyapp.com/hc/en-us/articles/36012016405655

#### Giới hạn của nghiên cứu này
- Chưa đọc được chủ đề Reddit hay review Google Play gốc; phần phàn nàn dựa trên review App Store, Trustpilot và báo chí.
- Haptics, chuyển động chi tiết và trợ năng (TalkBack, cỡ chữ) của Hevy/Strong: không có nguồn (chưa kiểm chứng).
- Số liệu Duolingo là tự công bố; riêng lợi ích widget chỉ là tương quan.


---

## R2 — Chuẩn "enterprise-grade" cho một ứng dụng fitness miễn phí, offline-first

Ngày tra cứu: 26/12/2026. Mỗi nhận định có URL nguồn; mục chưa kiểm chứng được từ nguồn gốc ghi "(chưa kiểm chứng)". Phần pháp lý là tóm tắt từ bản tin của hãng luật/kiểm toán, không phải tư vấn pháp lý.

### Phần A — Phẩm chất "enterprise-grade" áp dụng cho app tiêu dùng miễn phí

#### A1. Độ tin cậy và an toàn dữ liệu

- **Auto Backup của Android**: mặc định bật với app target API 23+, sao lưu SharedPreferences, `getFilesDir()`, database, `getExternalFilesDir()`; giới hạn **25 MB/app/người dùng**; vượt 25 MB thì hệ thống gọi `onQuotaExceeded()` và **không sao lưu gì**. Chỉ giữ bản mới nhất. Sao lưu chạy khi: người dùng bật backup, đã qua ≥24 giờ, máy rảnh, có Wi-Fi — "một thiết bị có thể không bao giờ sao lưu". Mã hoá đầu-cuối từ Android 9 nếu có khoá màn hình. Nguồn: https://developer.android.com/identity/data/autobackup
- Từ target API 31 phải khai `android:dataExtractionRules` (tách `<cloud-backup>` và `<device-transfer>`), đồng thời vẫn giữ `fullBackupContent` cho Android ≤11; có cờ `disableIfNoEncryptionCapabilities` để chỉ sao lưu đám mây khi mã hoá được. Google khuyên khai `allowBackup` tường minh. Nguồn: như trên.
- Hệ quả: Auto Backup **không đủ** làm cam kết an toàn dữ liệu (phụ thuộc tài khoản Google, Wi-Fi, 25 MB, không kiểm soát được thời điểm). App offline-first cần thêm sao lưu/khôi phục thủ công ra tệp do người dùng giữ.
- **Tự lưu và khôi phục phiên đang tập**: không có chuẩn chính thức; đây là kỳ vọng thị trường (Hevy/Strong đều giữ buổi tập đang dở khi app bị đóng) (chưa kiểm chứng bằng tài liệu chính thức). Tiêu chí kiểm tra đề xuất ở A8.

#### A2. Quyền sở hữu và xuất dữ liệu

- **Hevy**: xuất tại Profile > Settings > Export & Import Data, chọn workouts hoặc measurements (CSV); có nhập CSV từ Strong. Nguồn: https://help.hevyapp.com/hc/en-us/articles/38001424401943 (trang chặn truy cập tự động, nội dung lấy qua kết quả tìm kiếm).
- **Strong**: xuất CSV trong Settings; tệp xuất được cho là không nhập ngược lại vào Strong (chưa kiểm chứng — nguồn thứ cấp): https://repstack.pages.dev/import/strong-csv/
- **MacroFactor**: More > Data Management > Data Export, có "Quick Export" (một bảng tính tổng quan) và "Granular Export" (chọn từng tập dữ liệu). Nguồn: https://help.macrofactorapp.com/en/articles/356-export-your-data
- **Cronometer**: xuất CSV theo loại dữ liệu (servings, exercises, biometrics, notes); việc miễn phí hay trả phí có nguồn mâu thuẫn (chưa kiểm chứng). Nguồn: https://forums.cronometer.com/discussion/460/exporting-data
- Chuẩn ngành rút ra: **CSV cho người dùng đọc/Excel + một định dạng đầy đủ (JSON) để khôi phục không mất dữ liệu**; nhập được CSV của Hevy/Strong là lợi thế chuyển đổi.
- **Luật Việt Nam — đã xác minh trạng thái**: Luật Bảo vệ dữ liệu cá nhân số **91/2025/QH15** thông qua 26/6/2025, **có hiệu lực 1/1/2026**. Nghị định **356/2025/NĐ-CP** (31/12/2025, hiệu lực 1/1/2026) hướng dẫn thi hành và **thay thế Nghị định 13/2023/NĐ-CP**. Nguồn: https://www.ey.com/en_vn/technical/tax/tax-and-law-updates/legal-alert-march-2026-decree-no-356-2025-nd-cp-providing-detailed-guidance-for-implementation-of-personal-data-protection-law ; https://english.luatvietnam.vn/dan-su/law-on-personal-data-protection-law-no-91-2025-qh15-405135-d1.html
- **Dữ liệu sức khoẻ là dữ liệu nhạy cảm**; theo EY, NĐ 356 mở rộng "thông tin sức khoẻ" thành tình trạng sức khoẻ nói chung, không chỉ hồ sơ bệnh án. Cân nặng, số đo cơ thể, lịch sử tập luyện nên được coi là "gần sức khoẻ" và xử lý như nhạy cảm (diễn giải thận trọng của người viết). Nguồn: EY như trên.
- **Đồng thuận** phải kiểm chứng được (ghi lại thời điểm, nội dung), không được mặc định sẵn. **Thời hạn xử lý yêu cầu của chủ thể dữ liệu**: phản hồi trong 2 ngày làm việc; thực hiện truy cập/chỉnh sửa/cung cấp trong 10 ngày; xoá trong 20 ngày; rút đồng thuận/hạn chế/phản đối trong 15 ngày. Nguồn: EY như trên.
- **Miễn trừ**: hộ kinh doanh và doanh nghiệp siêu nhỏ được miễn; doanh nghiệp nhỏ và startup miễn 5 năm từ 1/1/2026 — **nhưng không áp dụng nếu trực tiếp xử lý dữ liệu nhạy cảm**, cung cấp dịch vụ xử lý dữ liệu, hoặc đạt ≥100.000 chủ thể dữ liệu. Nguồn: EY như trên. Phạm vi chính xác của miễn trừ (miễn nghĩa vụ nào) cần đọc văn bản gốc (chưa kiểm chứng).
- **Chế tài**: tối đa 5% doanh thu năm trước với vi phạm chuyển dữ liệu xuyên biên giới; tối đa 3 tỷ đồng với vi phạm khác; mua bán dữ liệu tối đa 10 lần khoản thu. Nguồn: https://www.pwc.com/vn/en/publications/2025/250811-personal-data-protection-law.pdf ; https://www.tilleke.com/insights/vietnam-issues-personal-data-protection-law
- **Ý nghĩa với app chưa có backend**: dữ liệu chỉ nằm trên máy thì nhà phát triển chưa thu thập gì; rủi ro pháp lý phát sinh **ngay khi thêm đồng bộ/tài khoản/analytics**, và khi đó miễn trừ cho startup nhiều khả năng không dùng được vì là dữ liệu sức khoẻ (diễn giải, chưa kiểm chứng với luật sư). Thiết kế sẵn: màn hình đồng thuận tách riêng, nút "xoá toàn bộ dữ liệu", xuất dữ liệu.

#### A3. Tư thế quyền riêng tư trên Google Play

- **Data safety**: mọi app phải điền biểu mẫu và có liên kết chính sách quyền riêng tư, **kể cả khi không thu thập dữ liệu**. "Thu thập" = truyền dữ liệu ra khỏi thiết bị; dữ liệu chỉ xử lý trên máy không phải khai. Chỉ được khai "mã hoá khi truyền" nếu áp dụng cho toàn bộ dữ liệu app và SDK gửi đi. Nguồn: https://support.google.com/googleplay/android-developer/answer/10787469
- **Chính sách Health apps**: mọi nhà phát triển phải điền **Health apps declaration** trong Play Console (Policy > App content). Chính sách quyền riêng tư phải ở URL công khai, không chặn theo vùng, **không phải PDF**. App sức khoẻ không phải thiết bị y tế phải ghi trong mô tả rằng app "không phải thiết bị y tế và không chẩn đoán, điều trị, chữa khỏi hay phòng ngừa bệnh", kèm nhắc người dùng hỏi ý kiến chuyên gia y tế. Nguồn: https://support.google.com/googleplay/android-developer/answer/13996823
- **Health Connect** (nếu tích hợp sau): chỉ cho các trường hợp sử dụng được duyệt (fitness, wellness, coaching, corporate wellness…); chỉ xin loại dữ liệu cần thiết; cấm bán/chuyển dữ liệu, cấm dùng cho quảng cáo, tín dụng, bảo hiểm, tuyển dụng; phải giải trình từng quyền trong Play Console. Nguồn: https://support.google.com/googleplay/android-developer/answer/12991134

#### A4. Khả năng tiếp cận (WCAG 2.2 AA trên di động)

- **2.5.8 Target Size (Minimum), AA**: mục tiêu chạm ≥ **24×24 CSS px**, có 5 ngoại lệ (khoảng cách, tương đương, nội dòng, do user agent, thiết yếu). Nguồn: https://www.w3.org/WAI/WCAG22/Understanding/target-size-minimum.html
- **Android khắt khe hơn**: khuyến nghị ≥ **48×48 dp**, cách nhau ≥ 8 dp. Nguồn: https://support.google.com/accessibility/android/answer/7101858 . Dùng 48 dp làm chuẩn; 24 là sàn pháp lý.
- **Tương phản**: 1.4.3 văn bản ≥ 4,5:1 (chữ lớn ≥ 3:1); 1.4.11 thành phần giao diện và đồ hoạ có nghĩa ≥ 3:1. Nguồn: https://www.w3.org/WAI/WCAG22/Understanding/contrast-minimum.html ; https://www.w3.org/WAI/WCAG22/Understanding/non-text-contrast.html
- **1.4.1 Use of Color**: không truyền thông tin chỉ bằng màu — biểu đồ cần nhãn, hoa văn hoặc hình dạng điểm. Nguồn: https://www.w3.org/WAI/WCAG22/Understanding/use-of-color.html
- **2.5.7 Dragging Movements, AA**: mọi thao tác kéo (sắp xếp bài tập, slider) phải có phương án chạm đơn. Nguồn: https://www.w3.org/WAI/WCAG22/Understanding/dragging-movements.html
- **1.4.4 Resize Text**: phóng chữ tới 200% không mất nội dung/chức năng. Nguồn: https://www.w3.org/WAI/WCAG22/Understanding/resize-text.html
- **Android 14 co giãn phông phi tuyến tới 200%**: dùng `sp` cho cỡ chữ và line height; **không dùng `sp` cho padding/chiều cao**; không tự tính bằng `fontScale`/`scaledDensity`; phải thử với cỡ chữ tối đa trong Accessibility > Display size and text. Nguồn: https://developer.android.com/about/versions/14/features#non-linear-font-scaling
- **TalkBack với Compose**: mọi phần tử tương tác có `contentDescription`/nhãn, gộp ngữ nghĩa (`mergeDescendants`), khai báo heading, `stateDescription`, custom actions. Nguồn: https://developer.android.com/develop/ui/compose/accessibility
- **Giảm chuyển động**: tôn trọng cài đặt "Remove animations" của hệ thống; WCAG 2.3.3 là mức AAA nên đây là thực hành tốt, không bắt buộc ở AA. Nguồn: https://www.w3.org/WAI/WCAG22/Understanding/animation-from-interactions.html

#### A5. Chất lượng bản địa hoá tiếng Việt

- CLDR `vi`: dấu thập phân là **phẩy**, phân nhóm nghìn là **chấm** (ví dụ "1,5 ngày", "1.100"). Nguồn: https://unicode.org/cldr/charts/48/verify/numbers/vi.html . Luôn định dạng qua `NumberFormat`/`DateTimeFormatter` theo locale, không nối chuỗi thủ công; ô nhập số phải nhận cả "62,5" lẫn "62.5".
- Số nhiều: tiếng Việt truyền thống chỉ có dạng `other` trong CLDR; có đề xuất CLDR-14273 thêm dạng thứ hai, trạng thái phát hành (chưa kiểm chứng). Nguồn: https://bugzilla.mozilla.org/show_bug.cgi?id=1426808 ; https://www.unicode.org/cldr/charts/49/supplemental/language_plural_rules.html . Vẫn nên dùng `plurals` của Android để không phụ thuộc giả định.
- Ngày tháng dạng dd/MM/yyyy, tuần bắt đầu thứ Hai, đơn vị kg/cm (chưa kiểm chứng trực tiếp trên bảng CLDR; là quy ước phổ biến).
- Giọng văn: xưng hô nhất quán "bạn", câu ngắn, động từ trước ("Bắt đầu buổi tập"), giữ thuật ngữ phòng tập quen dùng (set, rep, PR) thay vì dịch gượng; không có nguồn chuẩn chính thức — đây là khuyến nghị biên tập (chưa kiểm chứng).

#### A6. Ngân sách hiệu năng

- **Android vitals — ngưỡng hành vi xấu**: tỉ lệ crash người dùng cảm nhận **1,09%** và ANR **0,47%** trên toàn bộ thiết bị; **8%** trên một mẫu máy. Vượt ngưỡng có thể bị giảm hiển thị và gắn cảnh báo trên trang cửa hàng. Nguồn: https://developer.android.com/topic/performance/vitals ; https://android-developers.googleblog.com/2022/10/raising-bar-on-technical-quality-on-google-play.html
- **Khởi động quá chậm**: cold ≥ **5 s**, warm ≥ **2 s**, hot ≥ **1,5 s**. Nguồn: https://developer.android.com/topic/performance/vitals/launch-time . Mục tiêu nội bộ nên chặt hơn nhiều (ví dụ cold < 1,5 s trên máy tầm thấp — con số đề xuất, không phải chuẩn).
- **Khung hình**: chậm khi > 16 ms; **đóng băng khi > 700 ms**, "không khung hình nào nên vượt 700 ms". Nguồn: https://developer.android.com/topic/performance/vitals/render
- **Baseline Profiles**: tăng tốc thực thi khoảng 30% từ lần chạy đầu; profile có sẵn của Compose chỉ phủ thư viện Compose, nên cần tự tạo bằng Macrobenchmark cho các hành trình chính. Nguồn: https://developer.android.com/develop/ui/compose/performance/baseline-profiles
- **Dung lượng**: phân tích Google Play 2017 — mỗi 6 MB tăng thêm tương quan giảm 1% tỉ lệ cài; ở thị trường mới nổi, bớt 10 MB tương quan tăng ~2,5%. Là tương quan, dữ liệu cũ. Nguồn: https://medium.com/googleplaydev/shrinking-apks-growing-installs-5d3fcba23ce2

#### A7. Hệ thống thiết kế, lỗi, trạng thái rỗng, trợ giúp, tín hiệu tin cậy

- **Trạng thái rỗng** (NN/g): dùng để giải thích trạng thái hệ thống, hướng dẫn theo ngữ cảnh và đưa lối vào hành động chính. Nguồn: https://www.nngroup.com/articles/empty-state-interface-design/
- **Thông báo lỗi** (NN/g): hiện gần nơi phát sinh, không báo sớm, không chỉ dựa vào màu, ngôn ngữ dễ hiểu, **đưa cách khắc phục**, giữ lại dữ liệu người dùng đã nhập. Nguồn: https://www.nngroup.com/articles/error-message-guidelines/ ; thang chấm điểm: https://www.nngroup.com/articles/error-messages-scoring-rubric/
- **Trợ giúp, phản hồi, tín hiệu tin cậy**: không có chuẩn bắt buộc; đề xuất tối thiểu gồm màn hình Giới thiệu (phiên bản, giấy phép mã nguồn mở, chính sách quyền riêng tư), "Có gì mới" theo phiên bản, kênh góp ý trong app (chưa kiểm chứng — khuyến nghị của người viết).
- **Độ chín hệ thống thiết kế**: một nguồn token duy nhất (màu, chữ, khoảng cách, bo góc), không mã màu/cỡ chữ cứng trong màn hình, component dùng chung cho nút, thẻ, ô nhập, trạng thái rỗng/lỗi/đang tải (khuyến nghị, không có nguồn chuẩn).

#### A8. Danh sách kiểm tra (tiêu chí đo được)

1. Tắt nóng tiến trình giữa buổi tập → mở lại khôi phục đủ mọi set đã nhập (mất 0 set).
2. `allowBackup`, `dataExtractionRules`, `fullBackupContent` khai tường minh; dữ liệu sao lưu < 25 MB sau 3 năm sử dụng mô phỏng.
3. Xuất CSV + JSON đầy đủ; nhập lại JSON cho kết quả giống hệt (round-trip).
4. Có nút "Xoá toàn bộ dữ liệu" hoạt động thật.
5. Có chính sách quyền riêng tư dạng trang web (không PDF), liên kết trong app.
6. Có câu miễn trừ y tế trong app và mô tả cửa hàng.
7. Mọi mục tiêu chạm ≥ 48×48 dp.
8. Tương phản chữ ≥ 4,5:1, thành phần/biểu đồ ≥ 3:1, ở cả giao diện sáng và tối.
9. Cỡ chữ hệ thống 200%: không cắt chữ, không mất chức năng trên mọi màn hình chính.
10. TalkBack hoàn thành trọn luồng "bắt đầu → ghi set → kết thúc buổi tập".
11. Mọi thao tác kéo có phương án chạm thay thế.
12. Biểu đồ đọc được khi không có màu (nhãn/hình dạng) và có mô tả cho TalkBack.
13. Cold start đo bằng Macrobenchmark trên máy tầm thấp, có Baseline Profile; không khung hình > 700 ms.
14. Không chuỗi cứng trong code; số/ngày định dạng theo locale `vi`; nhập được "62,5".
15. Mọi màn hình danh sách có trạng thái rỗng kèm hành động; mọi lỗi có cách khắc phục và không làm mất dữ liệu đã nhập.

### Phần B — Sản phẩm B2B/enterprise fitness (chỉ là hướng tương lai)

#### B1. Các sản phẩm và giá

| Sản phẩm | Tính năng định hình | Giá công bố |
|---|---|---|
| **Hevy Coach** | Trình dựng giáo án gán hàng loạt, app khách (khách được Hevy Pro miễn phí), chat, theo dõi tuân thủ và số đo | Từ 25 USD/tháng, bậc theo số khách (1–10 đến 501–1.000), dùng thử 30 ngày — https://hevycoach.com/pricing/ |
| **ABC Trainerize** | Giáo án, theo dõi bữa ăn, nhắn tin, thanh toán Stripe, app thương hiệu riêng | Miễn phí 1 khách; Grow 9 USD/tháng; Pro từ 23 USD/tháng (5 khách); Studio Plus 248 USD/tháng/cơ sở; app thương hiệu riêng phí cài 169 USD; thanh toán +10 USD/tháng — https://www.trainerize.com/pricing/ |
| **TrueCoach (Xplor)** | Giao giáo án, video, nhắn tin, theo dõi tuân thủ | Khoảng 20–107 USD/tháng theo số khách, nguồn mâu thuẫn (chưa kiểm chứng) — https://www.truecoach.co/pricing |
| **Everfit** | Dựng bài tập, số đo, nhắn tin, tự động hoá (Autoflow), on-demand, thanh toán, white label | Miễn phí tới 5 khách; Pro từ 19 USD/tháng; Studio từ 105 USD/tháng; Enterprise 500+ khách báo giá riêng — https://everfit.io/pricing/ |
| **Mindbody** | Quản lý phòng tập/studio: đặt lịch, thành viên, thanh toán | Từ 79 USD/tháng/cơ sở — https://www.mindbodyonline.com/business/pricing |
| **Wellhub (Gympass)** | Phúc lợi doanh nghiệp: công ty trả phí theo đầu nhân viên, nhân viên mua gói truy cập phòng tập/app | Theo nhân viên/tháng, cần báo giá; trang Anh ghi từ 7 GBP — https://wellhub.com/en-uk/companies/plans-pricing/ |

- **Everfit có phải công ty Việt Nam?** Chưa xác nhận đúng như vậy. Nguồn cho thấy Everfit do Long Nguyen và Jonathan Wang sáng lập **tại San Francisco** (khoảng 2019–2020): https://startout.org/aanhpi-founder-feature-long-nguyen/ . Công ty tuyển dụng tại Việt Nam (https://jobs.everfit.io/about); văn phòng kỹ thuật chính ở Đà Nẵng theo trang tuyển dụng bên thứ ba (chưa kiểm chứng): https://topdev.vn/companies/everfit-2-89262 . Mô tả chính xác hơn: công ty Mỹ do người gốc Việt đồng sáng lập, đội kỹ thuật đặt tại Việt Nam.
- **Corporate wellness tại Việt Nam**: các báo cáo trả phí ước tính khoảng 285–300 triệu USD năm 2025, phạm vi định nghĩa khác nhau nhiều, chỉ xem được phần tóm tắt (chưa kiểm chứng): https://www.imarcgroup.com/vietnam-corporate-wellness-market ; https://www.kenresearch.com/industry-reports/vietnam-corporate-wellness-market . Rào cản nêu ra: chi phí với doanh nghiệp vừa và nhỏ.

#### B2. Mẫu số chung của nhóm B2B

Giao giáo án từ huấn luyện viên tới học viên; theo dõi tuân thủ (buổi đã giao so với buổi đã tập); nhắn tin; thương hiệu riêng/white label; thanh toán; định giá **theo số khách đang hoạt động**, miễn phí cho học viên.

#### B3. Lựa chọn mô hình dữ liệu nên làm ngay (suy luận của người viết từ các tính năng trên, không có nguồn trực tiếp)

1. **ID ổn định toàn cục (UUID)** cho bài tập, giáo án, buổi tập, set — không dùng khoá tự tăng làm định danh ra ngoài.
2. **Tách "giáo án" (mẫu) khỏi "buổi tập đã thực hiện"**, buổi tập giữ tham chiếu tới mục giáo án gốc → tính được tuân thủ về sau.
3. **Tệp giáo án chia sẻ được**: JSON có `schemaVersion`, tự chứa (kèm định nghĩa bài tập tuỳ biến), nhập lại không trùng lặp.
4. **Danh mục bài tập có ID chuẩn cố định**; bài tập do người dùng tạo có không gian ID riêng.
5. Mỗi bản ghi có `createdAt`, `updatedAt`, xoá mềm (`deletedAt`) → sẵn sàng đồng bộ sau này.
6. Lưu khối lượng theo đơn vị chuẩn (kg) kèm đơn vị hiển thị; thời gian lưu UTC kèm múi giờ.
7. Trường tác giả/nguồn (`authorId`, `source`) trên giáo án, dù hiện chỉ có một người dùng cục bộ.
8. Không gắn dữ liệu với thiết bị; coi "người dùng cục bộ" là một hồ sơ có ID để sau này ánh xạ sang tài khoản.


---

## R3 — Chuẩn mực "UI craft" hàng đầu 2025–2026 cho app Android (Kotlin + Compose + Material 3)

Ngày tra cứu: 26/12/2026. Số phiên bản lấy từ trang release notes chính thức tại thời điểm tra; các mục không mở được nguồn gốc trong phiên này được ghi "(chưa kiểm chứng)". Nên kiểm tra lại số phiên bản ngay trước khi ghim vào `libs.versions.toml`.

### 1. Material 3 Expressive

**Nghiên cứu nói gì.** Google công bố M3 Expressive dựa trên 46 nghiên cứu, hơn 18.000 người tham gia; trong thử nghiệm eye-tracking, người dùng tìm thấy phần tử chính nhanh hơn tới 4 lần, và khoảng cách tuổi tác về khả năng sử dụng gần như biến mất. Đây là số liệu của chính Google, chưa có bên độc lập lặp lại. Google cũng lưu ý một nhóm thiểu số đáng kể thích bản "êm" hơn, nên cần test để không đi quá đà.
Nguồn: https://design.google/library/expressive-material-design-google-research · https://developer.android.com/design/ui/wear/guides/get-started/benefits · https://research.google/pubs/usability-hasnt-peaked-exploring-how-expressive-design-overcomes-the-usability-plateau/

**Trạng thái thư viện (`androidx.compose.material3`)** — nguồn: https://developer.android.com/jetpack/androidx/releases/compose-material3

| Mốc | Nội dung |
|---|---|
| 1.4.0 stable (24/09/2025) | Component dùng `MotionScheme` nội bộ; toàn bộ API gắn `ExperimentalMaterial3ExpressiveApi` bị gỡ khỏi nhánh 1.4 từ beta01 và chuyển sang 1.5.0-alpha |
| 1.5.0 stable (ghi 18/11/2026) | Phần lớn Expressive lên **stable** |
| 1.6.0-alpha03 (16/12/2026) | Nhánh alpha hiện tại |

Stable trong 1.5.0: `ButtonGroup`, `ToggleButton` (+ Elevated/FilledTonal/Outlined, có shape morphing), `SplitButton` (thay `SplitButtonLayout` đã deprecated), `FloatingToolbar`/`HorizontalFloatingToolbar`, wavy progress indicator, chip có morph khi chọn, `ListItem` dạng segmented, time picker dạng cuộn, text field kiểu expressive. Motion scheme tốt nghiệp ở 1.5.0-alpha15 (dùng `MaterialTheme.motionScheme`, `LocalMotionScheme` đã deprecated); theme expressive tốt nghiệp ở alpha18; FAB và FAB Menu tốt nghiệp ở alpha19.

**Vẫn experimental trong 1.5.0:** `LoadingIndicator`/`ContainedLoadingIndicator`, `MaterialShapes` (35 hình `RoundedPolygon`, `toShape`/`toPath`), `AppBarWithSearch`, carousel parallax, sheet tĩnh.

Lưu ý: tên chính xác của hàm theme (`MaterialExpressiveTheme` hay tên trong changelog) và `MotionScheme.expressive()/standard()` không được trang release xác nhận nguyên văn — kiểm tra bằng autocomplete khi nâng cấp (chưa kiểm chứng). Typography "emphasized": 1.6.0-alpha đổi hành vi để các style `*Emphasized` tự dùng thang emphasized; ở 1.5.0 `Typography` có thêm overload `defaultFontFamily`.

**Hướng dẫn áp dụng**
- Nâng lên 1.5.0 stable; dùng motion scheme kiểu spring cho mọi chuyển động component thay vì `tween` tự đặt.
- Dùng `ButtonGroup` cho bộ chọn (đơn vị kg/lb, loại set), `SplitButton` cho "Bắt đầu buổi tập ▾", `FloatingToolbar` cho thao tác trong buổi tập, FAB Menu cho "thêm nhanh".
- `LoadingIndicator` và `MaterialShapes` chỉ dùng sau lớp bọc nội bộ (wrapper) để đổi API không lan ra toàn app.

### 2. Màu động (Material You) hay màu thương hiệu

- Màu thương hiệu có thể giữ cố định bên cạnh scheme động; M3 cung cấp "custom colors" và cơ chế **harmonize** (dịch tông màu tuỳ biến về phía màu chủ đạo của người dùng) để hài hoà mà vẫn đủ tương phản. Nguồn: https://material.io/blog/dynamic-color-harmony · https://developer.android.com/develop/ui/views/theming/dynamic-colors · https://android-developers.googleblog.com/2022/05/implementing-dynamic-color-lessons-from.html
- Scheme M3 sinh từ tonal palette (tone 0–100) chứ không phải mã hex rời; cặp màu nên cách nhau đủ tone để đạt tương phản (bài của nhóm Chrome nêu quy tắc kinh nghiệm chênh ~60 — chỉ là rule of thumb).
- Android 14+ có thiết lập tương phản hệ thống: `UiModeManager.getContrast()` trả về −1…1 (0 mặc định), kèm `ContrastChangeListener`. Nguồn: https://developer.android.com/reference/android/app/UiModeManager

**Khuyến nghị:** app fitness cần nhận diện mạnh và màu mang ngữ nghĩa (vùng nhịp tim, nhóm cơ, PR) → **mặc định dùng scheme thương hiệu tĩnh**, sinh đủ 3 mức tương phản (standard/medium/high) bằng Material Theme Builder và chọn theo `getContrast()`; Material You để làm tuỳ chọn trong Cài đặt. Màu ngữ nghĩa của biểu đồ không bao giờ đổi theo hình nền. Cách Compose tự nhận mức tương phản cho `dynamicColorScheme` (chưa kiểm chứng).

### 3. Typography cho dấu tiếng Việt

- Dấu chồng (ế, ỗ, ự, và nhất là chữ hoa Ế, Ỗ) gây khó cho leading: "Accented capitals pose a challenge for leading"; dấu thanh phải rõ và đậm ngang chữ gốc; ở độ đậm Black dấu dễ sai tỉ lệ. Nguồn: https://www.vietnamesetypography.com/design-challenges/
- Compose từ 1.6 mặc định `includeFontPadding = false`; đây là thiết lập từng tồn tại để tránh cắt chữ của các hệ chữ cao, nên tắt nó làm tăng rủi ro cắt dấu khi `lineHeight` chặt hoặc dùng `LineHeightStyle.Trim`. Nguồn: https://medium.com/androiddevelopers/fixing-font-padding-in-compose-text-768cd232425b (không mở được trong phiên này — nội dung theo kết quả tìm kiếm) · https://simoncozens.github.io/android-clipping

**Quy tắc đề xuất (thực hành, cần xác nhận bằng screenshot test):**
- `lineHeight` ≥ 1,4× cho body, ≥ 1,25× cho headline; không dùng `Trim.Both` cho dòng có chữ hoa mang dấu.
- Tránh ALL CAPS cho nhãn tiếng Việt; tránh weight ≥ 800 cho chữ nhỏ.
- Chuỗi kiểm thử cố định: "ĐƯỜNG TRUYỀN", "Ễ Ỗ Ự Ặ", "Nghỉ giữa hiệp", chạy ở font scale 1,0/1,3/2,0, cả một dòng có `maxLines = 1` và trong chip/nút có chiều cao cố định.

**Font**
- **Be Vietnam Pro** — OFL, do nhóm người Việt thiết kế, 9 độ đậm + italic, **file tĩnh (không phải variable)**; có `tnum` hay không (chưa kiểm chứng). Nguồn: https://fontsource.org/fonts/be-vietnam-pro/about
- **Google Sans Flex** — mở nguồn OFL từ 11/2025, variable với các trục weight, width, optical size, slant, grade, roundedness; hỗ trợ tiếng Việt chưa thấy nguồn nêu đích danh (chưa kiểm chứng). Nguồn: https://design.google/library/google-sans-flex-font · https://9to5google.com/2025/11/18/google-sans-flex-font-available/
- Inter, Roboto Flex, Noto Sans: có bộ ký tự Vietnamese trên Google Fonts (chưa kiểm chứng trong phiên này).
- Variable font trong Compose: `Font(resId, variationSettings = FontVariation.Settings(FontVariation.weight(…), FontVariation.width(…)))`, cần API 26+ (chưa kiểm chứng trong phiên này).
- **Số tabular** cho đồng hồ, số kg, số rep: `TextStyle(fontFeatureSettings = "tnum")` để chữ số không "nhảy" khi đếm; phải kiểm tra font thực sự có feature `tnum` (chưa kiểm chứng theo từng font).

### 4. Motion, chuyển cảnh, predictive back, edge-to-edge

- **Shared element:** API shared transition (`SharedTransitionLayout`, `sharedElement`, `sharedBounds`) **stable từ Compose Animation 1.10** (12/2025, BOM 2025.12.00); thêm `SharedContentConfig.isEnabled`, `prepareTransitionWithInitialVelocity`, `Modifier.skipToLookaheadPosition()`. 1.11 (04/2026) thêm công cụ debug lookahead. Nguồn: https://developer.android.com/jetpack/androidx/releases/compose-animation · https://android-developers.googleblog.com/2025/12/whats-new-in-jetpack-compose-december.html
- **Predictive back:** từ Android 15 không còn nằm sau developer option; app target Android 16 được bật mặc định hoạt ảnh hệ thống (back-to-home, cross-task, cross-activity); có thể tạm tắt bằng `android:enableOnBackInvokedCallback="false"`. Compose có `PredictiveBackHandler` cho cử chỉ tuỳ biến. Hành vi của `NavHost` (chưa kiểm chứng). Nguồn: https://developer.android.com/guide/navigation/predictive-back-gesture · https://developer.android.com/about/versions/16/behavior-changes-16
- **Edge-to-edge:** bắt buộc khi target Android 15; target Android 16 thì `windowOptOutEdgeToEdgeEnforcement` bị vô hiệu — không còn đường lui. Nguồn: https://developer.android.com/about/versions/16/behavior-changes-16
- **Giảm chuyển động:** Compose có `MotionDurationScale` (0 = kết thúc ngay khung kế tiếp) theo dõi thang thời lượng animator của hệ thống; khi người dùng tắt hoạt ảnh, thang này bằng 0. Nguồn: https://developer.android.com/reference/kotlin/androidx/compose/ui/MotionDurationScale · https://dev.to/eevajonnapanula/android-animations-and-reduced-motion-2em2 (nguồn cộng đồng). Chưa tìm thấy hướng dẫn chính thức riêng cho Compose.

**Hướng dẫn:** mỗi chuyển động phải trả lời "từ đâu đến, đi đâu"; shared bounds cho thẻ bài tập → màn chi tiết; khi thang thời lượng = 0 thì thay confetti/morph bằng đổi trạng thái tĩnh (fade hoặc không gì), và không bao giờ để thông tin chỉ tồn tại trong hoạt ảnh.

### 5. Haptics

Nguồn: https://developer.android.com/develop/ui/views/haptics/haptics-principles · https://developer.android.com/reference/kotlin/androidx/compose/ui/hapticfeedback/HapticFeedbackType

- Nguyên tắc: "less is more"; ưu tiên **clear** và **rich**, tránh **buzzy** — "Given the choice of buzzy haptics or no haptics for touch feedback, choose no haptics". Tránh `createOneShot` và `Vibrator.vibrate(long)` kiểu cũ.
- Ưu tiên hằng số theo hành động (`HapticFeedbackConstants`) vì hệ thống tự fallback; rich haptics ít máy hỗ trợ nên cần phương án dự phòng.
- Cường độ tỉ lệ với tầm quan trọng và nghịch với tần suất; nhất quán trong app; thiết kế đồng bộ với hình và tiếng.
- Compose UI **1.8.0** thêm `Confirm`, `Reject`, `ToggleOn`, `ToggleOff`, `SegmentTick`, `SegmentFrequentTick`, `ContextClick`, `GestureEnd`, `GestureThresholdActivate`, `VirtualKey`; 1.9.0 thêm `KeyboardTap`.

| Sự kiện trong app | Haptic đề xuất |
|---|---|
| Đánh dấu xong một set | `Confirm` |
| Nhập sai / thao tác bị từ chối | `Reject` |
| Cuộn bộ chọn kg, rep | `SegmentTick` (bước nhỏ dày: `SegmentFrequentTick`) |
| Bật/tắt công tắc | `ToggleOn` / `ToggleOff` |
| Vượt ngưỡng kéo-để-xoá | `GestureThresholdActivate` |
| Hết giờ nghỉ | Sự kiện "gây chú ý" — rung qua kênh thông báo, kèm âm thanh; đây là trường hợp hiếm được phép mạnh |

Luôn có công tắc tắt haptic trong app.

### 6. Trực quan hoá dữ liệu

- Apple HIG: mỗi biểu đồ cần nhãn accessibility mô tả giá trị và thành phần; tiêu đề/tóm tắt chỉ bổ sung chứ không thay thế; dùng nhất quán một loại biểu đồ cho cùng loại dữ liệu. Nguồn: https://developer.apple.com/design/human-interface-guidelines/charting-data · https://developer.apple.com/design/human-interface-guidelines/charts
- **Vico:** bản mới nhất **3.4.0** (28/11, đánh dấu Latest), artifact `compose`, `compose-m2`, `compose-m3`; min SDK tăng lên 24; có cột xếp chồng theo nhóm, hoạt ảnh "line reveal", snap scrolling; **pie chart còn experimental**; module `views` chỉ nhận sửa lỗi nghiêm trọng; Vico 2 ngừng nhận báo lỗi sau 30/06/2026. Giấy phép (chưa kiểm chứng). Nguồn: https://github.com/patrykandpatrick/vico/releases
- Chưa lấy được nguồn NN/g và Material về data-viz trong phiên này; các quy tắc dưới đây là thực hành phổ biến (chưa kiểm chứng bằng nguồn):
  - Cột cho đại lượng rời theo kỳ (khối lượng tập/tuần); đường cho xu hướng liên tục (cân nặng, 1RM ước tính); trục cột luôn bắt đầu từ 0.
  - Sparkline không trục cho thẻ tổng quan, luôn kèm con số hiện tại và mức thay đổi.
  - Vòng tiến độ chỉ cho mục tiêu có giới hạn rõ; tối đa 2–3 vòng.
  - Lịch nhiệt (heatmap) cho tính đều đặn; 4–5 bậc màu tuần tự, không dùng đỏ/xanh làm cặp duy nhất.
  - Chú thích trực tiếp trên điểm PR thay vì legend; mỗi biểu đồ có một câu kết luận bằng chữ và `contentDescription` tóm tắt cho TalkBack.

### 7. Giao diện sáng/tối, màn hình lớn, gập

- Ba bậc chất lượng adaptive của Play: **Adaptive ready** (Tier 3: không letterbox, chạy đủ hai chiều và multi-window) → **Adaptive optimized** (Tier 2: layout theo window size class, hỗ trợ bàn phím/chuột/bút) → **Adaptive differentiated** (Tier 1: tư thế tabletop…). Nguồn: https://developer.android.com/docs/quality-guidelines/adaptive-app-quality
- **Android 16 (API 36):** trên màn hình ≥ sw600dp, hệ thống bỏ qua giới hạn orientation/resizability/aspect ratio; còn opt-out tạm thời `PROPERTY_COMPAT_ALLOW_RESTRICTED_RESIZABILITY`. **Android 17 (API 37): opt-out bị gỡ.** Ngoại lệ: màn < sw600dp và game. Thử bằng cờ `UNIVERSAL_RESIZABLE_BY_DEFAULT`. Nguồn: https://developer.android.com/about/versions/16/behavior-changes-16 · https://developer.android.com/blog/posts/prepare-your-app-for-the-resizability-and-orientation-changes-in-android-17
- `androidx.compose.material3.adaptive`: stable **1.3.0** (12/08/2026), alpha 1.4.0; `material3-adaptive-navigation-suite` (chứa `NavigationSuiteScaffold`) đi theo dòng phiên bản riêng — số chính xác (chưa kiểm chứng). Nguồn: https://developer.android.com/jetpack/androidx/releases/compose-material3-adaptive

**Hướng dẫn:** đạt Tier 3 ngay (không khoá portrait trên tablet, giữ state khi xoay/đổi kích thước), dùng `NavigationSuiteScaffold` để tự chuyển bottom bar ↔ rail, list-detail cho thư viện bài tập khi rộng. Theme tối là mặc định hợp lý cho phòng gym, nhưng cả hai theme phải qua kiểm tra tương phản.

### 8. Widget, Live Updates, thông báo buổi tập

**Glance** — stable **1.2.0** (trang ghi 26/08/2026), alpha 1.3.0-alpha02; 1.2 cải thiện hiệu năng, thêm `onCompositionError`, API button/icon button. Nguồn: https://developer.android.com/jetpack/androidx/releases/glance
- **Generated previews** (Android 15+, compileSdk ≥ 35): override `GlanceAppWidget.providePreview`, gọi `GlanceAppWidgetManager.setWidgetPreviews`; hệ thống không gọi lại nên app tự quyết lúc cập nhật; có giới hạn tần suất (`SET_WIDGET_PREVIEWS_RESULT_RATE_LIMITED`); vẫn cần `previewImage` cho Android ≤ 14. Nguồn: https://developer.android.com/develop/ui/compose/glance/generated-previews
- **Widget quality tiers:** Tier 2 yêu cầu lấp đầy lưới, resize được tới 2×2 hoặc 4×2, preview đúng thực tế, cập nhật sau thao tác; Tier 1 thêm dynamic color, generated preview, thích ứng kích thước; widget đạt chuẩn được lọc riêng trên Play. Nguồn: https://developer.android.com/design/ui/mobile/guides/widgets/widget_quality_guide · https://android-developers.googleblog.com/2025/03/introducing-widget-quality-tiers.html

**Live Updates (Android 16, API 36; trải nghiệm đầy đủ từ 16 QPR1)** — nguồn: https://developer.android.com/develop/ui/views/notifications/live-update · https://www.androidauthority.com/android-16-qpr1-live-updates-3573399
- Điều kiện: style chuẩn, `BigTextStyle`, `CallStyle`, `ProgressStyle` hoặc `MetricStyle`; khai báo quyền `POST_PROMOTED_NOTIFICATIONS`; gọi `setRequestPromotedOngoing(true)`; `setOngoing(true)`; có `contentTitle`.
- Bị loại nếu: có `RemoteViews` tuỳ biến, là group summary, `setColorized(true)`, hoặc kênh `IMPORTANCE_MIN`.
- Tiêu chí dùng: **đang diễn ra, do người dùng khởi tạo, nhạy thời gian** — tài liệu nêu đích danh "starting a workout" là ví dụ hợp lệ. Không dùng cho quảng cáo, nhắc lịch, lối tắt tính năng.
- Chip trạng thái rộng tối đa 96dp, chữ < 7 ký tự hiện đủ; dùng `setShortCriticalText` hoặc `setWhen` + `setUsesChronometer`/`setChronometerCountDown` để hiện đồng hồ đếm ngược giờ nghỉ.
- Kiểm tra `canPostPromotedNotifications()` (compat từ `androidx.core` 1.17.0); không đăng lại bản đã bị người dùng gạt (`setDeleteIntent`); OEM có thể thêm tiêu chí riêng.

**Foreground service cho buổi tập:** từ Android 14 phải khai báo loại; app theo dõi tập luyện dùng `foregroundServiceType="health"` + quyền `FOREGROUND_SERVICE_HEALTH` (kèm một điều kiện runtime như quyền nhận diện hoạt động/cảm biến). Nguồn: https://developer.android.com/develop/background-work/services/fgs/service-types · https://support.google.com/googleplay/android-developer/answer/13392821

**Wear OS Tiles:** để sau; lưu ý Live Updates được bắc cầu sang một số thiết bị Wear OS.

### 9. Âm thanh, khoảnh khắc ăn mừng, chia sẻ, ngôn ngữ, đánh giá

| Lựa chọn ăn mừng | Giấy phép | Ghi chú |
|---|---|---|
| Konfetti `nl.dionsegijn:konfetti-compose:2.2.0` | ISC | Thuần code, không cần file thiết kế; `KonfettiView`, `Party` — https://github.com/DanielMartinus/Konfetti |
| Lottie `com.airbnb.android:lottie-compose` | Apache-2.0 | Cần file animation có giấy phép rõ — https://github.com/airbnb/lottie-android |
| Rive `rive-android` | Runtime MIT | Cần tài khoản Rive; **bản xuất miễn phí có splash Rive**, gói trả phí mới bỏ — https://github.com/rive-app/rive-android |

Khuyến nghị: Konfetti cho PR/hoàn thành buổi tập (không phụ thuộc tài sản bên ngoài), chỉ bắn khi đạt cột mốc thật, và tắt khi hệ thống giảm chuyển động. Âm thanh: ngắn, có công tắc, đồng bộ với haptic và hình (nguyên tắc co-design ở mục 5); chi tiết kỹ thuật audio focus (chưa kiểm chứng).

- **Chia sẻ thẻ ảnh:** đặt `Intent.EXTRA_TITLE`, gắn thumbnail qua `ClipData` + `FLAG_GRANT_READ_URI_PERMISSION` (URI từ `FileProvider` trong cache) rồi mới `createChooser()`; Android 14+ thêm được custom action qua `EXTRA_CHOOSER_CUSTOM_ACTIONS` (ví dụ "Lưu ảnh"). Nguồn: https://developer.android.com/training/sharing/send
- **In-app review:** chỉ gọi sau khi người dùng đã trải nghiệm đủ (ví dụ sau buổi tập thứ N hoặc sau một PR); **không gắn vào nút** vì quota có thể chặn mà không báo lỗi; không hỏi trước ("bạn có thích app không?"). Nguồn: https://developer.android.com/guide/playcore/in-app-review
- **Ngôn ngữ theo app:** `android:localeConfig` / `generateLocaleConfig` của AGP và `AppCompatDelegate.setApplicationLocales` (chưa kiểm chứng trong phiên này; xem https://developer.android.com/guide/topics/resources/app-languages).
- **App shortcuts** ("Bắt đầu buổi tập", "Ghi cân nặng") và màn **"Có gì mới"** (hiện một lần sau cập nhật, tối đa 3 mục, bỏ qua được): thực hành phổ biến (chưa kiểm chứng bằng nguồn).

### Tóm tắt quyết định

| Áp dụng ngay (stable) | Bọc wrapper / thử nghiệm | Chờ |
|---|---|---|
| material3 1.5.0: ButtonGroup, SplitButton, ToggleButton, FloatingToolbar, FAB Menu, motion scheme | `LoadingIndicator`, `MaterialShapes` (experimental) | material3 1.6 alpha |
| Shared element (Compose 1.10+), predictive back, edge-to-edge | Vico pie chart (experimental) | Wear OS Tiles |
| HapticFeedbackType mới (Compose UI 1.8+) | Google Sans Flex cho tiếng Việt (cần test dấu) | Rive (splash ở gói miễn phí) |
| Glance 1.2.0 + generated previews | Material You dạng tuỳ chọn | |
| Live Update cho đồng hồ nghỉ/buổi tập (API 36+, fallback thông báo thường) | | |
| Vico 3.4.0 (cột/đường), Konfetti 2.2.0 | | |
| Adaptive Tier 3 + chuẩn bị cho API 37 | | |


---

## R4 — Thị trường Việt Nam cho ứng dụng fitness miễn phí trên Android

Ngày tra cứu: 26/12/2026. Mục nào ghi "(chưa kiểm chứng)" là chưa có nguồn sơ cấp xác nhận trong lượt tra cứu này; các con số từ báo cáo thương mại trả phí (Ken Research, OMR, Credence…) chỉ nên coi là ước tính.

### 1. Thị trường gym/fitness và khủng hoảng niềm tin

**Quy mô và mức thâm nhập**

- Dịch vụ fitness Việt Nam ước 492 triệu USD năm 2025, dự báo 910 triệu USD năm 2031; khoảng 720.000 "hội viên trả phí quy đổi" (2025, ước tính báo cáo thương mại) — https://www.kenresearch.com/industry-reports/vietnam-fitness-services-market
- Một ước tính khác lạc quan hơn nhiều: 3,78 tỷ USD vào 2030, tăng trên 19%/năm (OMR Research, dẫn lại 4/2026). Hai nguồn lệch nhau nhiều lần do khác định nghĩa — https://vnbusiness.vn/lan-song-dong-cua-gym-chuoi-lon-gap-bien-dong-gi.html
- 37,5% dân số tập thể dục thường xuyên (2024, Cục Thể dục thể thao, dẫn qua VnExpress 18/9/2026). Với ~102 triệu dân (10/2025), 720.000 hội viên trả phí tương đương dưới 1% dân số (phép chia của người viết, chưa kiểm chứng) — https://vnexpress.net/phong-gym-cao-cap-hut-hoi-5121139.html
- Euromonitor (2025): chạy bộ, đạp xe, đi bộ phổ biến hơn tập sức mạnh — cùng nguồn VnExpress trên.

**Số câu lạc bộ và các chuỗi**

- Không có số liệu toàn quốc đáng tin về tổng số phòng tập. Q&Me: các thương hiệu gym hiện đại có 173 cơ sở cả nước; phòng độc lập ước chiếm 80–90% tổng số (2026) — https://vnbusiness.vn/chuoi-phong-gym-buoc-vao-cuoc-dua-moi-khong-con-thang-bang-dien-tich.html
- Q&Me cũng ghi nhận số phòng gym (phạm vi đo không nêu rõ) giảm từ 105 xuống 88 (dẫn 4/2026) — https://vnbusiness.vn/lan-song-dong-cua-gym-chuoi-lon-gap-bien-dong-gi.html
- California Fitness & Yoga (CFY): từng có khoảng 50 cơ sở và 72,2% thị phần theo số hội viên (số liệu lịch sử, dẫn 10/2026) — https://vietcetera.com/en/major-gym-chains-closing-across-vietnam-why-and-what-you-should-do-next
- Citigym: 9 phòng tại TP.HCM (9/2026). Ways Station: vào thị trường 2022, nay 37 chi nhánh. The New Gym: từ 10 lên 15 CLB trong 4 năm, thẻ từ 299.000 đ/tháng, 24/7 — https://vnexpress.net/phong-gym-cao-cap-hut-hoi-5121139.html
- Jetts, Anytime Fitness, 25 FIT: không tìm được số cơ sở cập nhật (chưa kiểm chứng).

**Sự kiện làm xói mòn niềm tin (2024–2026)**

- CFY đóng hơn 10 chi nhánh trong hai năm, trả 4 mặt bằng từ 7/2026; Elite Fitness đóng chi nhánh cuối ở TP.HCM trong nửa đầu 2026 (các báo ghi tháng 5 hoặc 6); Fit24 ngừng từ 10/2024; Getfit rời thị trường 2/2026; Citigym thông báo đóng chi nhánh Vạn Hạnh Mall từ 1/10/2026 — https://vnexpress.net/phong-gym-cao-cap-hut-hoi-5121139.html
- CFY nợ bảo hiểm xã hội trên 9 tỷ đồng (416 lao động, TP.HCM) và trên 5 tỷ đồng (319 lao động, Hà Nội) tính đến cuối 9/2026; thẻ "trọn đời" từng bán 70–150+ triệu đồng trả trước; hội viên phàn nàn cách bán gói PT quá hung hăng — https://vietcetera.com/en/major-gym-chains-closing-across-vietnam-why-and-what-you-should-do-next
- Hội viên có thẻ còn hạn tới 6/2027 lo mất quyền lợi; PT phản ánh chưa nhận đủ lương, hoa hồng (10/2026) — https://vietnamnet.vn/en/major-vietnam-gym-chain-shuts-multiple-branches-leaving-members-fearing-losses-2569656.html
- Hệ quả hành vi: người tập chuyển sang gói 1–3 tháng ở chuỗi nhỏ thay vì hợp đồng năm; một hội viên Citigym có thẻ tới 9/2029 — nguồn VnExpress trên.

**Hàm ý:** "miễn phí, không khoá dữ liệu, không ép mua gói" là thông điệp trúng đúng nỗi đau hiện tại. Dữ liệu tập luyện phải thuộc về người dùng (xuất được, dùng offline), vì họ vừa trải qua cảnh "trả trước rồi mất trắng".

### 2. Thiết bị: Android, hãng máy, phiên bản

- Kết nối di động: 137 triệu (134% dân số, cuối 2025); người dùng internet 85,6 triệu (84,2%, 10/2025); tốc độ di động trung vị 152 Mbps — https://datareportal.com/reports/digital-2026-vietnam
- Thị phần hệ điều hành di động (Statcounter, đo theo lượt truy cập web): Android 60,38% – iOS 39,6% (7/2026) — https://gs.statcounter.com/os-market-share/mobile/viet-nam
- Hãng máy theo lượt truy cập web (Statcounter, 6/2026): Apple 39,3%, Samsung 21,3%, Oppo 16,7%, Xiaomi 10,2%, Vivo 4,95%, Realme 3,04% — https://gs.statcounter.com/vendor-market-share/mobile/viet-nam
- Theo lượng máy xuất xưởng (Omdia, dẫn qua báo): Q1/2026 Samsung 26%, Oppo 21%, Xiaomi 18%; Q3/2026 Xiaomi và Samsung cùng 27%, Apple 19%. Phân khúc dưới 200 USD giảm hơn 30% trong Q1/2026 — https://telecomlead.com/smart-phone/vietnam-smartphone-market-grows-1-in-q3-2026-xiaomi-shipments-surge-50-samsung-holds-27-share-apple-reaches-19-128736 và https://vneconomy.vn/thi-truong-dien-thoai-thong-minh-viet-nam-giam-manh-hon-muc-giam-cua-dong-nam-a
- Phiên bản Android (Statcounter, 6/2026): Android 13 ~18,6%; 14 ~15,4%; 15 ~14,9%; 12 ~12,4%; 11 ~12,3%; 16 ~11,4% — https://gs.statcounter.com/android-version-market-share/mobile-tablet/viet-nam
- RAM phổ biến của máy Android đang dùng (ước 4–8 GB, máy cũ 3–4 GB): không tìm được nguồn thống kê (chưa kiểm chứng).

**Hàm ý:** Android 11–13 vẫn chiếm khoảng 43% máy Android, nên minSdk không nên cao hơn API 30 nếu muốn phủ rộng; cần kiểm thử trên giao diện tuỳ biến của Samsung (One UI), Oppo/Realme (ColorOS), Xiaomi (HyperOS/MIUI) và Vivo — đặc biệt là cơ chế diệt tiến trình nền ảnh hưởng tới đồng hồ nghỉ giữa hiệp và thông báo. Mạng nhanh nhưng phòng gym tầng hầm hay mất sóng, nên offline-first vẫn là yêu cầu.

### 3. Kỳ vọng và hành vi người dùng

- Khảo sát Cốc Cốc (1.206 người ≥18 tuổi, dẫn 2024): 50,7% chọn phòng tập vì gần nhà/nơi làm; 46,5% vì cơ sở vật chất; lý do bỏ tập hàng đầu là thời gian 32,7%, không gian 27,4%, chi phí 26,2%; 42,4% đã duy trì tập từ 2 năm trở lên; chủ đề được quan tâm nhất là thực đơn/chế độ ăn, sau đó là bài tập theo nhóm cơ; người tập trên 6 tháng thường thấy không cần PT — https://vnexpress.net/phong-gym-cao-cap-hut-hoi-5121139.html , https://vnbusiness.vn/lan-song-dong-cua-gym-chuoi-lon-gap-bien-dong-gi.html , https://www.brandsvietnam.com/congdong/topic/339625-Coc-Coc-Kham-pha-thi-truong-Fitness-qua-xu-huong-tap-luyen-va-kha-nang-chi-tieu-cua-nguoi-Viet
- Chạy bộ bùng nổ: giải "Việt Nam tôi đó 2025" có 21.529 VĐV; VnExpress Marathon Hải Phòng 2025 khoảng 14.000; Garmin Run Vietnam 2026 gần 7.500 runner, Gen Z (14–29 tuổi) chiếm 32,1% — https://baovanhoa.vn/the-thao/21529-nguoi-cung-chay-vi-mot-viet-nam-manh-me-vi-mot-tuong-lai-xanh-163490.html , https://www.garmin.com/vi-VN/newsroom/press-release/news-2026-oct-garminrun/
- Calisthenics/street workout: vào Việt Nam từ 2012, nay hàng chục nhóm (Bar Brother Hà Nội, Saigon Calisthenics, Horus, Ashura); Gen Z biết đến qua TikTok/YouTube, ở lại vì cộng đồng và cảm giác "unlock" kỹ năng mới; chi phí gần như bằng 0 (7/2026) — https://tienphong.vn/gen-z-chon-calisthenics-de-ren-the-chat-chinh-phuc-6-mui-voi-chi-phi-hat-de-post1859710.tpo , https://news.tuoitre.vn/street-workout-all-the-rage-in-vietnam-1031292.htm
- Giới trẻ chọn hoạt động thể chất mang tính cộng đồng nhiều hơn 1,7 lần so với trước (McKinsey, dẫn 4/2026); phòng tập nhỏ/PT studio tăng trên 35% trong 3 năm (Deloitte, số liệu toàn cầu) — https://vnbusiness.vn/lan-song-dong-cua-gym-chuoi-lon-gap-bien-dong-gi.html
- Nữ tập sức mạnh: báo chí ghi nhận trào lưu pilates, "cơ bụng số 11" và nỗi sợ "tập tạ bị to tay" vẫn phổ biến; không có số liệu định lượng cho Việt Nam (chưa kiểm chứng) — https://znews.vn/cong-chua-pilates-gay-lo-ngai-post1563345.html
- Tăng cân là mục tiêu thật: 17,5% người trưởng thành thiếu cân năm 2016 (Statista); một mẫu 431 người đến khám tại Viện Dinh dưỡng 2021–2022 có 29,7% BMI < 18,5, cao nhất ở nhóm 20–29 tuổi (mẫu phòng khám, không đại diện) — https://statista.com/statistics/1095804/vietnam-prevalence-of-underweight , https://viendinhduong.vn/vi/lookup/de-tai-nghien-cuu-khoa-hoc/68035ccc359ef722321fccb1
- Ghi món Việt: các app tính calo nội địa (Caloer, Eatsy, Wao, Nudi…) đều quảng bá "dữ liệu món Việt" là điểm bán hàng chính, một số dựa trên Bảng thành phần thực phẩm Việt Nam; người dùng vẫn phản ánh thiếu món. Khó khăn về khẩu phần phở/cơm tấm/bún (tô nhỏ–lớn, nước dùng, mỡ hành) là nhận định thực tế, chưa có nghiên cứu đo sai số (chưa kiểm chứng) — https://apps.apple.com/vn/app/id6474173293 , https://fptshop.com.vn/tin-tuc/giai-tri/app-tinh-calo-162169
- Thực phẩm bổ sung: dinh dưỡng thể thao ước 385–435 triệu USD (2025; Ken Research, Credence — ước tính thương mại, lệch nhau); protein chiếm khoảng 38% — https://www.credenceresearch.com/report/vietnam-sports-nutrition-market

**Hàm ý:** onboarding phải có "tăng cân/tăng cơ cho người gầy" ngang hàng với "giảm cân"; hỗ trợ bài tập với trọng lượng cơ thể và xà đơn/xà kép như công dân hạng nhất; cơ chế "mở khoá kỹ năng" hợp với Gen Z.

### 4. Độ nhạy giá

- Thẻ Citigym: 550.000–2,5 triệu đ/tháng; buổi PT niêm yết 870.000–1,2 triệu đ; chuỗi bình dân từ 299.000 đ/tháng (9/2026) — https://vnexpress.net/phong-gym-cao-cap-hut-hoi-5121139.html
- Khoảng 32% người được hỏi chi dưới 300.000 đ/tháng cho tập luyện, chỉ 6% chi trên 700.000 đ (Q&Me 2021, qua Statista) — https://statista.com/statistics/1238627/vietnam-monthly-spending-on-exercises
- Không tìm được giá riêng cho Hà Nội, cũng như giá PT tự do/PT online (chưa kiểm chứng).
- Chi cho ứng dụng thấp: doanh thu trung bình mỗi lượt tải ở Việt Nam chưa bằng 1/5 mức toàn cầu 2,26 USD (Sensor Tower, 2026; số liệu trong bài về ứng dụng AI, phạm vi cần đối chiếu lại) — https://e.vnexpress.net/news/tech/vietnam-innovation/vietnamese-spending-on-ai-apps-doubles-to-36m-in-2026-5159790.html
- Ví điện tử: MoMo được dùng nhiều nhất, ZaloPay thứ hai (Decision Lab Q3/2024, qua Statista); thị phần MoMo khoảng 68% theo một trích dẫn — https://statista.com/statistics/1270491/vietnam-most-popular-e-wallet-brands , https://vneconomy.vn/to-attract-e-wallet-users.htm

**Hàm ý:** một buổi PT bằng 1–4 tháng thẻ bình dân, nên phần lớn người tập tự tập không có PT. App miễn phí có giáo án tử tế lấp đúng khoảng trống này.

### 5. Văn hoá PT và cách giao giáo án

- Mô hình chuỗi lớn dựa vào bán gói PT trả trước giá trị cao (hàng chục triệu tới hàng tỷ đồng); gói tập chưa dùng phụ thuộc việc PT có chuyển chi nhánh hay không (9/2026) — https://vnexpress.net/phong-gym-cao-cap-hut-hoi-5121139.html
- PT bị nợ lương/hoa hồng khi chuỗi gặp khó, thúc đẩy PT ra làm tự do, PT studio và coaching online — https://vietnamnet.vn/en/major-vietnam-gym-chain-shuts-multiple-branches-leaving-members-fearing-losses-2569656.html
- PT giao giáo án qua tin nhắn Zalo, file Excel/Google Sheets, PDF hoặc ảnh chụp: không tìm được khảo sát hay bài báo xác nhận; đây là quan sát phổ biến trong cộng đồng (chưa kiểm chứng).

**Hàm ý:** giáo án chia sẻ được bằng một đường link hoặc một tệp, mở thẳng vào app từ Zalo, là tính năng lan truyền tự nhiên: PT thành kênh phân phối. Nên xác minh giả định này bằng 5–10 cuộc phỏng vấn PT trước khi đầu tư lớn.

### 6. Mạng xã hội và hành vi chia sẻ

- Zalo: 78,3 triệu MAU (DataReportal, giữa 2025); 79,6 triệu MAU và 2,1 tỷ tin nhắn/ngày (số Zalo tự công bố, 12/2025); tỷ lệ dùng trong nhóm nhắn tin 83% (Decision Lab Q3/2025) — https://datareportal.com/reports/digital-2026-vietnam , https://znews.vn/gan-80-trieu-nguoi-dung-zalo-moi-thang-trong-nam-2025-post1623499.html
- Facebook 79,0 triệu; TikTok 76,1 triệu (18+); YouTube 62,1 triệu; Messenger 57,8 triệu; Instagram 11,7 triệu (phạm vi quảng cáo, cuối 2025) — https://datareportal.com/reports/digital-2026-vietnam
- Nội dung được chia sẻ (check-in buổi tập, ảnh trước/sau, ảnh chụp màn hình Strava) và quy mô các nhóm Facebook về gym/calisthenics: không có số liệu (chưa kiểm chứng).

**Hàm ý:** thứ tự ưu tiên đích chia sẻ là Zalo → Facebook/Messenger → TikTok; Instagram nhỏ hơn 6–7 lần. Thẻ ảnh nên có hai tỉ lệ theo quy ước chung của nền tảng: dọc 9:16 (1080×1920) cho Story/TikTok và 4:5 hoặc 1:1 (1080×1350, 1080×1080) cho bảng tin Facebook và khung chat Zalo; chữ lớn, đọc được khi Zalo nén ảnh (chưa kiểm chứng mức nén).

### 7. Ứng dụng tiếng Việt hiện có trên Google Play

Kết quả tìm "tập gym tiếng việt" và "nhật ký tập gym" trên Google Play Việt Nam (26/12/2026):

- Dẫn đầu là app nước ngoài được bản địa hoá: "Các bài tập tại nhà" (Leap Fitness, 4,9), "Fitness: Gym & Bài Tập Thể Dục" (Fitness Online, 4,8), Lyfta (4,9), RepCount (4,9), FitNotes (4,8), Hevy — https://play.google.com/store/search?q=t%E1%BA%ADp%20gym%20ti%E1%BA%BFng%20vi%E1%BB%87t&c=apps&hl=vi&gl=VN
- App có vẻ do người Việt làm: "Strive: Lịch tập gym & nhật ký" (Penguy., gói vn.strive.app), "Giáo Án Tập Gym Nhật Ký・FitAI" (Social Tech., 4,9), "Amset – Nhật ký tập gym" — https://play.google.com/store/search?q=nh%E1%BA%ADt%20k%C3%BD%20t%E1%BA%ADp%20gym&c=apps&hl=vi&gl=VN
- Mảng dinh dưỡng có nhiều app nội địa hơn mảng nhật ký tập (Caloer, Eatsy, Wao, Nudi).
- Không đọc được nội dung đánh giá của người dùng (trang Google Play bị cắt), nên các phàn nàn về quảng cáo xen giữa buổi tập, tường phí, bản dịch máy và tên bài tập chỉ có tiếng Anh là giả thuyết cần tự đọc review để xác nhận (chưa kiểm chứng).

**Khoảng trống:** điểm số trên kho đều cao (4,8–4,9), nên không thể thắng bằng "app kia tệ". Khoảng trống nằm ở tổ hợp chưa ai làm trọn: tiếng Việt viết tay chuẩn (tên bài tập theo cách dân tập gọi, kèm tên tiếng Anh), miễn phí thật sự không quảng cáo, hỗ trợ mục tiêu tăng cân, món Việt, calisthenics, và chia sẻ giáo án qua Zalo.

### Những điểm cần xác minh thêm

1. Đọc trực tiếp 50–100 đánh giá 1–3 sao bằng tiếng Việt của 5 app dẫn đầu.
2. Phỏng vấn PT về cách giao giáo án và học viên về cách nhận.
3. Số thành viên các nhóm Facebook gym/calisthenics lớn.
4. Phân bố RAM và dung lượng trống thực tế (lấy từ Play Console sau khi phát hành).
