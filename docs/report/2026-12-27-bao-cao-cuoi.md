# FitViet: báo cáo cuối đợt cải thiện toàn diện (26–27/12/2026)

Master: `6caee11`, đã push lên `github.com/nguyent0810/FitViet`.

## 1. Kết quả tổng quan

| Chỉ số | Trước | Sau |
|---|---|---|
| Unit test | 388 | **1 252**, 0 lỗi |
| Kịch bản E2E Maestro | 0 | **8/8 đạt**, cài sạch trên MuMu |
| Test trên máy (đọc màn hình, vùng chạm ≥ 48dp, cỡ chữ 2.0) | 0 | 8/8 đạt |
| Bài tập | — | **272**, có ảnh minh hoạ (nguồn CC hoặc tự vẽ) |
| Món Việt | — | **463 món**, số liệu từ USDA SR Legacy |
| Giáo án | — | **15 giáo án**, có kế hoạch tháng |
| Lint error | — | **0** (baseline từ 149 còn 29) |
| APK release | — | **11,41 MB** (ngân sách 12 MB) |
| Thời gian mở app lạnh (MuMu) | khoảng 735 ms | khoảng 706 ms (ngân sách 1,5 s) |
| Quyền INTERNET | — | **không có**: dữ liệu chỉ nằm trên máy |

Tổng cộng 39 nhánh đã được review và merge, khoảng 2 270 file thay đổi. Mỗi lần merge đều qua `assembleDebug`, `testDebugUnitTest` và `lintDebug`. CI GitHub Actions có workflow kiểm tra mỗi lần push và một workflow E2E chạy hằng đêm hoặc chạy tay.

## 2. Những gì người dùng sẽ thấy

### Tập luyện, phần lõi
- **Màn tập mới**:
  - Bảng set có cột "Lần trước" so theo nhãn set.
  - Nút bước kg/rep, mỗi lần bấm có rung nhẹ.
  - Thanh nghỉ cố định −15 / +15 / Bỏ qua.
  - Thông báo phá kỷ lục ngay lúc tập, kèm rung ăn mừng và âm thanh nếu bật.
- **Bốn loại set**: khởi động, thường, drop set, đến thất bại. Ghi thêm được RPE và ghi chú cho từng set. Drop set không bao giờ tính là kỷ lục.
- **Gợi ý tăng tạ**: khi buổi trước mọi set đều đạt đỉnh khoảng rep, app gợi ý "Lên 62,5 kg?" và áp dụng bằng một chạm.
- **Máy tính đĩa tạ** chính xác, hỗ trợ đòn tạ tuỳ chỉnh (ví dụ Smith 7 kg) và bộ đĩa của phòng gym bạn.
- **Không mất buổi tập**:
  - App bị đóng rồi mở lại thì quay về đúng set đang tập.
  - Bấm thông báo sau khi app bị đóng hẳn thì mở lại buổi tập. Tôi đã tự kiểm tra trên máy ảo.
- **Thông báo trực tiếp** trên màn khoá: bài đang tập, set, mức tạ, tiến độ.
- **Superset** dùng thanh nghỉ thay vì màn đếm ngược chiếm cả màn hình.
- **Thẻ chia sẻ** cuối buổi: ảnh đẹp mang logo chữ F gấp.
- **Bài tập tự tạo**: thêm, sửa và xoá được. Các buổi đã ghi vẫn giữ tên bài.
- **Nhập dữ liệu từ CSV**: định dạng Hevy/Strong và CSV chung. Giữ lâu một dòng để bỏ qua bài đó.

### Giáo án và lịch tập
- 15 giáo án với tên tiếng Việt ("Thân trên A", "Lịch tập", "Kế hoạch tháng").
- Có hoạt ảnh liền mạch từ thẻ giáo án sang trang chi tiết.
- Thẻ kế hoạch tháng gọn gàng: "THÁNG 12 · TUẦN 1/4".
- Nhắc tập thông minh, kèm phím tắt ở biểu tượng app.

### Dinh dưỡng
- 463 món Việt, ghi nhanh theo khẩu phần (bát, đĩa, ½, 1½).
- Thực đơn tuần và mẫu thực đơn, đổi món ngay trong thực đơn.
- Mọi thao tác đều có phản hồi rõ, kèm nút thử lại khi lỗi. Xoá món thì có 15 giây để hoàn tác.
- Bố cục vẫn đúng khi người dùng phóng chữ lên 2.0.

### Tiến độ và động lực
- **Sơ đồ cơ và lịch nhiệt**: xem nhóm cơ nào đã tập.
- **Chuỗi theo tuần**: mục tiêu số buổi mỗi tuần, có chế độ "Tạm nghỉ", không ép tập mỗi ngày.
- **Huy hiệu và bản tóm tắt** kiểu story, chia sẻ được.
- **Theo dõi cơ thể**: cân nặng, số đo, ảnh trước/sau có thanh trượt so sánh.
- **Health Connect**: ghi buổi tập và cân nặng sang Health Connect.
- **Widget màn hình chính** dùng Glance.

### Trải nghiệm và độ hoàn thiện
- **Hệ thiết kế riêng**:
  - Bộ cỡ chữ HrType: dấu tiếng Việt không bị cắt ở chữ cỡ lớn.
  - Bảng màu sáng/tối và bộ icon riêng.
  - Logo "Folded F" mới, trông cao cấp hơn.
- **Chuyển động theo Material 3 Expressive**:
  - Chuyển cảnh theo kiểu điều hướng, hỗ trợ cử chỉ predictive back.
  - Ảnh chuyển liền mạch giữa các màn.
  - Tôn trọng cài đặt giảm chuyển động.
- **Rung theo ngữ nghĩa** trên toàn app. Âm thanh mặc định tắt và tôn trọng chế độ im lặng.
- **Màn hình lớn**:
  - Từ 600dp: nav rail.
  - Từ 840dp: thư viện bài tập hai cột.
- **Trợ năng**:
  - Mọi nút đều có nhãn cho trình đọc màn hình và vùng chạm từ 48dp.
  - Có test tự động quét chữ tiếng Việt viết cứng và cỡ chữ viết cứng.
- **Dữ liệu của bạn**:
  - Sao lưu và khôi phục.
  - Xuất CSV mở được bằng Excel.
  - Đặt lại ứng dụng xoá sạch mọi cài đặt.
  - Màn Giới thiệu: "Miễn phí · Không quảng cáo · Dữ liệu ở trên máy bạn".
- **Báo lỗi bằng ACRA**: khi app gặp lỗi, người dùng thấy hộp thoại và có thể gửi báo cáo qua mail. Không dùng dịch vụ ngoài.

## 3. Kỹ thuật

- **Toolchain**: AGP 9.5.3, Kotlin 2.5, Gradle 9.9.4, compileSdk 37.2, targetSdk 36, Compose BOM 2026.12.
- **Room schema v30** (v29 ở cuối vòng 2): sẵn sàng cho đồng bộ sau này (uuid, updatedAt, xoá mềm). Chuỗi migration từ v23 đều có test.
- **Đã dọn**: 145 tài nguyên thừa, màn cộng đồng giả, thẻ quyên góp giả, nút "Kỹ thuật set" giả.
- **Hình minh hoạ bài tập**: vẽ bằng engine hoạt ảnh trong app, không còn file ảnh (xem mục 7).
- **Ghi chú hiệu năng**: StrictMode bật ở bản debug, tệp cài đặt được nạp trước khi cần. Báo cáo chi tiết ở `docs/perf/2026-12-27-w3d.md`.

## 4. Việc chủ dự án cần làm

1. **Email nhận báo lỗi**: đặt `crash_report_email`. Hiện đang là địa chỉ giữ chỗ `crash-reports@fitviet.invalid`.
2. **Ký bản release trên CI**: thêm secrets `FITVIET_KEYSTORE_*` vào GitHub để CI ký bản release.
3. **Thử trên điện thoại thật** (máy ảo không làm được):
   - Luồng cấp quyền Health Connect: máy ảo không cài Health Connect.
   - Đo hiệu năng: số liệu hiện tại đều lấy từ MuMu.
   - Rung và âm thanh thực tế.
4. **Kiểm tra nhập CSV** bằng file xuất thật từ Hevy hoặc Strong. Định dạng hiện viết theo tài liệu.
5. **Xem file xuất mẫu** bằng Excel: `docs/ui/r2-w1d/sample-export/buoi_tap.csv`.

## 5. Còn tồn đọng (đã ghi trong PROGRESS.md)

- 15 chỗ dùng `BasicTextField(value, onValueChange)` đã lỗi thời. Chuyển sang TextFieldState cần đổi kiến trúc ViewModel, nên để đợt sau.
- (Đã thay bằng hệ hoạt ảnh vòng 3, xem mục 7.)
- Một vài tên bài tập còn tiếng Anh, ví dụ "Cable fly". Đây là thuật ngữ gym phổ biến, chưa đổi.
- Baseline profile chưa sinh lại cho các màn mới của vòng 2.
- Chưa có ảnh chụp giao diện tiếng Anh, mới chỉ kiểm tra bằng cách đọc file chuỗi.
- WorkoutViewModel còn lớn, nên tách nhỏ sau.

## 6. Đề xuất bước tiếp theo

1. **Beta kín**: phát hành qua Google Play internal testing cho 20–50 người tập thật, thu phản hồi bằng GitHub issues.
2. **Backend Supabase (free tier)** khi cần đồng bộ nhiều máy. Schema đã sẵn sàng cho việc này.
3. **Hoạt ảnh**: thêm khớp cổ tay và camera đi theo cho các bài di chuyển (xem mục 7).
4. **Sau beta**: sinh lại baseline profile và đo trên 2–3 máy Android tầm trung phổ biến ở Việt Nam.

## 7. Vòng 3: thư viện 975 bài và hệ hoạt ảnh thống nhất

**Thư viện theo nhóm**
- Bài tập duyệt theo 12 nhóm cơ, lọc theo dụng cụ và trình độ.
- Thực phẩm duyệt theo 22 nhóm (11 nhóm món, 11 nhóm nguyên liệu), thêm nhanh vào bữa.

**Thư viện bài tập: từ 295 lên 975 bài**
- 373 bài gốc và 600 biến thể, chia thành 159 họ.
- Phân loại theo 24 kiểu chuyển động và 43 loại dụng cụ.
- Dữ liệu chữ lấy từ free-exercise-db (giấy phép Unlicense, có ghi công). Không dùng ảnh của nguồn này.
- Dịch lại tên các bài cử tạ Olympic: "Cử giật", "Cử đẩy", "Lật tạ", "Đẩy tạ".

**Hoạt ảnh hướng dẫn: một hệ thống cho mọi bài**
- Engine tự viết, vẽ ngay trên máy, gồm:
  - khung xương 3D, IK hai đoạn, giới hạn khớp;
  - nhân vật vẽ liền một khối, có cơ trên đường viền, tóc, bàn tay nắm đòn, giày;
  - cơ chính tô màu lime.
- Phủ cả 975/975 bài: 13 bài viết tay, 962 bài tự suy ra từ dữ liệu phân loại, khoảng 330 biến thể chuyển động, khoảng 30 loại dụng cụ.
- Có test bắt buộc mọi bài đều có hoạt ảnh và qua kiểm tra khớp, tiếp đất, độ mượt.
- Dùng ở:
  - danh sách: hình tĩnh có cache;
  - màn chi tiết: phát/dừng, tốc độ 0.5×/1×, góc nghiêng, 3/4 hoặc chính diện, chú thích cơ;
  - màn tập: tự dừng khi nghỉ, khi app ẩn hoặc khi hình bị khuất.
- Bài tập tự tạo: chọn kiểu chuyển động, app gợi ý theo nhóm cơ và dụng cụ, xem trước hoạt ảnh ngay trong form.
- Gỡ 578 hình cũ không đồng đều. APK bản release giảm từ 11,96 MB xuống 7,55 MB.
- Cuộn danh sách 975 bài trên MuMu: tỉ lệ khung hình giật từ 21,5% xuống 0,1%. Giả lập dao động: chính bản cũ từng đo được cả 27% lẫn 21,5%.

**Kiểm tra cuối vòng 3** (master `744c3f9`)
- Build, lint và 1371 unit test đều đạt, 0 lỗi.
- Maestro 10/10 flow đạt khi cài sạch trên MuMu (8 phút 19 giây).
- Nâng cấp từ bản v29 đã có lịch sử tập lên v30: lịch sử còn nguyên, thư viện có 975 bài, không crash.

**Hoạt ảnh còn yếu** (chi tiết trong design doc §9.4)
- Dụng cụ vẽ tạm: lật lốp xe, búa tạ, máy leo cầu thang.
- Chưa có khớp cổ tay, nên các bài cổ tay chỉ rung nhẹ cẳng tay.
- Bài di chuyển (farmer carry, sled) chỉ bước tại chỗ.
- Chưa vẽ dây kháng lực quấn quanh chân.
- Ở góc nghiêng của bài đẩy ngực tạ đòn, đĩa tạ gần đè lên ngực.

## Tài liệu liên quan

- Audit và plan vòng 1: `docs/audit/2026-12-26-*.md`
- Nghiên cứu enterprise UX và plan vòng 2: `docs/research/2026-12-27-*.md`
- Ảnh chụp trước/sau từng hạng mục: `docs/ui/*/`
- Hiệu năng: `docs/perf/2026-12-27-w3d.md`
- Hệ hoạt ảnh: `docs/research/2026-12-27-exercise-motion-system.md`, bảng hình `docs/ui/r2-motion-*/`
- Mở rộng thư viện: `docs/research/2026-12-27-exercise-library-expansion.md`
- Nhật ký chi tiết: `PROGRESS.md`
