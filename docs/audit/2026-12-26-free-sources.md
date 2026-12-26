# Nguồn miễn phí: crash report, backend, media bài tập, dữ liệu món Việt

Kiểm tra ngày 2026-12-26. [V] là đã xác minh trên trang chính thức, [U] là chưa xác minh.

## ⚠️ Rủi ro giấy phép trong app hiện tại
App đang đóng gói 310 ảnh lấy từ `yuhonas/free-exercise-db`, và `licenses/exercise-photos/UNLICENSE-free-exercise-db.txt` ghi là Unlicense. Nhưng README của chính repo đó viết: "Do not assume [images] are public domain" [V]. Unlicense chỉ áp dụng cho dữ liệu JSON, không áp dụng cho ảnh. **Phải thay toàn bộ ảnh này trước khi phát hành công khai** (thêm vào Phase 0).

## A. Crash report
| Lựa chọn | Gói miễn phí | Ghi chú |
|---|---|---|
| ACRA (dialog + mail) | Không giới hạn, Apache-2.0 [V] | Hỏi người dùng trước khi gửi, gửi qua app email. **Không cần quyền INTERNET** [U] |
| Sentry Developer | 5.000 lỗi, 1 user, lưu 30 ngày [V] | Có plugin tải mapping R8 [U] |
| Firebase Crashlytics | Miễn phí, không công bố giới hạn [V] | Cần Google Play services, gửi ID thiết bị cho Google |
| Bugsnag Free | 7.500 sự kiện/tháng, lưu 7 ngày [V] | Thời gian lưu quá ngắn |

**Chốt:** dùng ngay ACRA với dialog và mail, chi phí 0đ và app vẫn không cần mạng. Lưu file mapping theo từng bản release, dùng `retrace` để giải stack trace. Khi có backend thì chuyển sang Sentry free và bật theo đồng ý của người dùng. Trên Play Data safety khai báo mục "App info and performance".

## B. Backend miễn phí
| Lựa chọn | Gói miễn phí | Lưu ý |
|---|---|---|
| **Supabase** (chọn) | DB 500 MB, 50.000 MAU, 1 GB storage, 5 GB egress, 2 project [V] | Project bị tạm dừng sau 7 ngày ít hoạt động. Cần cron ping (GitHub Actions) và tự `pg_dump` hằng tuần. Có Postgres + Auth + RLS, hợp với mô hình PT ↔ học viên |
| PocketBase tự host (dự phòng) | MIT, không giới hạn [V] | Chưa ra 1.0. Repo GitHub đã archive, dự án chuyển sang ganigeorgiev.com/pocketbase. Cần VM miễn phí (Oracle Always Free [U]) |
| Firebase Spark | Firestore 50.000 lượt đọc/ngày, Auth 50.000 MAU; không có Storage/Functions [V] | NoSQL, giới hạn đọc dễ bị đốt hết khi đồng bộ |
| Turso | 5 GB, 500 triệu lượt đọc/tháng [V] | Phải tự làm auth |
| Cloudflare D1 + Workers | 5 triệu lượt đọc/ngày, 100.000 request/ngày [V] | Phải tự làm auth và phân quyền |

## C. Video và ảnh bài tập
| Nguồn | Số lượng | Giấy phép | Cách lấy |
|---|---|---|---|
| **wger.de** | 178 video, 402 ảnh [V] | Video CC BY-SA 4.0, ảnh CC BY-SA 3.0 (nhiều ảnh của Everkinetic). Mỗi mục có trường `license` và `license_author` riêng [V] | API `/api/v2/video/`, `/exerciseimage/`, `/exerciseinfo/`, không cần key |
| Wikimedia Commons | Khoảng 40 video bài tập [V] | Từng file khác nhau (CC BY/BY-SA/CC0) | MediaWiki API, `extmetadata` |
| Pexels / Pixabay | Phải chọn tay | Giấy phép riêng, không bắt ghi công. Cấm phân phối lại nguyên bản, cấm logo thương hiệu [V] | Cắt, chèn lớp phủ, chỉ dùng trong UI |
| free-exercise-db | 800+ bài | **Chỉ phần dữ liệu là Unlicense, ảnh thì không** [V] | Chỉ dùng phần text |

Thực tế có khoảng 200 clip dùng hợp pháp được, nhưng phong cách không đồng nhất. Phần còn thiếu, hoặc nếu muốn cả bộ một phong cách, thì dựng bằng repo explainer-video. Video dựng ra thuộc quyền của mình.
Giấy phép CC BY-SA yêu cầu: có màn "Ghi công" (tác giả, giấy phép, link), và clip đã chỉnh sửa vẫn phải giữ BY-SA. App closed-source vẫn dùng được [U].

## D. Dữ liệu món Việt
- Bảng thành phần thực phẩm VN (Viện Dinh dưỡng): không có giấy phép mở. Chỉ dùng để đối chiếu riêng, không sao chép. Muốn dùng trực tiếp phải xin phép bằng văn bản.
- ASEAN FCD: bảo lưu mọi quyền, không dùng được.
- **USDA FoodData Central: CC0** [V]. Ít món Việt, nhưng đủ dữ liệu nguyên liệu (bún, thịt, nước mắm, rau...).
- **Open Food Facts:** ODbL [V]. Tra barcode theo thời gian thực, mỗi lần quét một lần gọi. Phải ghi công. Không đóng gói DB phái sinh.
- Ảnh món ăn: Wikimedia Commons "Cuisine of Vietnam" có khoảng 590 file [V]. Lọc lấy CC0/BY/BY-SA và lưu thông tin ghi công.

**Quy trình đạt 300–500 món hợp pháp:**
1. Tự lập danh sách món (tên món không có bản quyền).
2. Viết công thức chuẩn cho mỗi món: gram nguyên liệu trên một khẩu phần. Công thức này là tác phẩm của mình.
3. Ánh xạ nguyên liệu sang USDA FDC, tính kcal/P/C/F, có áp hệ số chín.
4. Đối chiếu riêng với bảng của Viện Dinh dưỡng, đánh dấu những món lệch hơn 15%.
5. Ảnh: lấy từ Commons, chỗ nào thiếu thì dựng bằng explainer-video hoặc tự chụp.
6. Có thể mở DB món ăn theo CC BY-SA để cộng đồng cùng đóng góp.

## E. Repo explainer-video
Chưa chốt repo nào. Các ứng viên: haiderfarooq3/khan-explainer (Remotion, khoảng 18.000 sao), DV0x/explainer-studio, talking-explainer, kaomei/explainer-video. Lưu ý: các công cụ này dựng hoạt hình, sơ đồ, khung xương, mũi tên, tô sáng nhóm cơ. Chúng không dựng được người thật thực hiện động tác.
