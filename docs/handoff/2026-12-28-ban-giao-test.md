# FitViet: bàn giao để test và đánh giá (28/12/2026)

Code: nhánh `master`, bản app `744c3f9` (các commit sau đó chỉ sửa tài liệu).
Kết quả chi tiết: [báo cáo cuối](../report/2026-12-27-bao-cao-cuoi.md).

## 1. Cài đặt

File APK nằm ở `C:\Tools\FitViet-handoff\` (không commit vào repo).

| File | Dùng khi | Package |
|---|---|---|
| `FitViet-toi-uu.apk` (7,6 MB) | Đánh giá trải nghiệm và độ mượt. Cùng cấu hình tối ưu với bản release, ký bằng khoá debug. | `com.fitviet.app.benchmark` |
| `FitViet-debug.apk` (31,8 MB) | Soi lỗi. Chạy chậm hơn, đừng dùng để đánh giá độ mượt. | `com.fitviet.app` |

- Máy cần Android 8.0 trở lên.
- Hai bản cài song song được, dữ liệu tách riêng.
- Đây là bản để test, không phải bản phát hành. Dữ liệu nhập ở đây không tự chuyển sang bản phát hành; muốn giữ thì dùng chức năng sao lưu trong app.

## 2. Nên test gì

Khoảng 30–40 phút. Phần A quan trọng nhất vì máy ảo không kiểm tra được.

### A. Chỉ kiểm tra được trên điện thoại thật
- [ ] Rung và âm thanh khi xong set, khi hết giờ nghỉ
- [ ] Thông báo buổi tập khi khoá màn hình; chạm vào có quay lại đúng set không
- [ ] Cấp quyền và đồng bộ Health Connect
- [ ] Cuộn thư viện 975 bài có mượt không, máy có nóng hoặc tụt pin nhanh không

### B. Buổi tập
- [ ] Làm quen lần đầu: các bước có rõ, có thừa bước nào không
- [ ] Tập trọn một buổi: ghi set, đổi mức tạ, nghỉ, thêm bài, kết thúc
- [ ] Tắt hẳn app giữa buổi rồi mở lại: buổi tập phải còn nguyên

### C. Thư viện bài tập và hoạt ảnh
- [ ] Mở vài nhóm cơ, thử lọc theo dụng cụ và trình độ
- [ ] Mở 10 bài bạn biết rõ: **động tác có đúng kỹ thuật không**, tên tiếng Việt có tự nhiên không
- [ ] Thử phát/dừng, 0.5×, ba góc nhìn
- [ ] Tạo một bài riêng, chọn kiểu chuyển động và xem trước

### D. Dinh dưỡng, tiến độ, giao diện
- [ ] Duyệt thực phẩm theo nhóm, thêm vào bữa, hoàn tác
- [ ] Ghi cân nặng, xem biểu đồ
- [ ] Giao diện sáng và tối; tiếng Anh nếu cần (chưa được soi kỹ bằng mắt)

## 3. Điểm yếu đã biết

- Dụng cụ vẽ tạm: lật lốp xe, búa tạ, máy leo cầu thang, một số máy tập.
- Bài cổ tay chỉ rung nhẹ cẳng tay; bài di chuyển (farmer carry, kéo sled) bước tại chỗ.
- Chưa vẽ dây kháng lực quấn quanh chân.
- Đẩy ngực tạ đòn, góc nghiêng: đĩa tạ gần đè lên ngực.
- Test tự động chỉ bảo đảm khớp không gập sai, chân chạm sàn và chuyển động mượt. Nó **không** xác nhận động tác đúng kỹ thuật; phần này cần người biết tập xem.

Danh sách đầy đủ: [design doc hoạt ảnh, mục 9.4](../research/2026-12-27-exercise-motion-system.md).

## 4. Cách ghi phản hồi

Mỗi lỗi một dòng: **màn hình hoặc tên bài · chuyện gì xảy ra · mức độ** (chặn / khó chịu / góp ý), kèm ảnh chụp nếu có.

Ví dụ: `Romanian deadlift · lưng cong khi xuống · khó chịu`

## 5. Trước khi phát hành (chưa cần khi test)

1. Thay `crash_report_email`; hiện là địa chỉ giữ chỗ nên báo lỗi gửi đi sẽ không tới ai.
2. Tạo khoá ký bản phát hành và thêm secrets `FITVIET_KEYSTORE_*` vào GitHub ([hướng dẫn](../release.md)).
3. Thử nhập CSV bằng file xuất thật từ Hevy hoặc Strong.
4. Đo hiệu năng trên 2–3 máy tầm trung và sinh lại baseline profile.
