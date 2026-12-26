# Mobile

Một ứng dụng Flutter cho Member và Trainer. Hiện chỉ có màn tạm và lớp gọi API; chỉ hỗ trợ Android. Mã ứng dụng: `com.gym.mobile`.

Cần Flutter 3.50.x, Android SDK và JDK 21.

| Việc | Lệnh |
|---|---|
| Tải gói | `flutter pub get` |
| Kiểm tra mã và kiểm thử | `flutter analyze && flutter test` |
| Chạy trên điện thoại đang cắm | Xem mục dưới |
| Đóng APK thử | `flutter build apk --debug --dart-define=API_BASE_URL=<địa chỉ>` |

Lần đóng đầu tiên phải tải Gradle và các thành phần Android nên lâu hơn. Tính năng đặt trong `lib/features/<tính_năng>/{data,domain,presentation}`.

## Địa chỉ backend

Truyền qua `--dart-define=API_BASE_URL=...`, gồm cả `/api`. Không ghi địa chỉ trong mã. Thiếu biến này thì lớp gọi API báo lỗi ngay khi khởi tạo.

Chạy trên điện thoại cắm cáp, backend chạy bằng Docker Compose trên laptop:

```
adb reverse tcp:8080 tcp:8080
flutter run --dart-define=API_BASE_URL=http://localhost:8080/api
```

`adb reverse` cho `localhost:8080` của điện thoại trỏ về laptop, phải chạy lại mỗi lần cắm cáp hoặc khởi động lại điện thoại. Đổi `BACKEND_PORT` trong `.env` thì đổi số sau: `adb reverse tcp:8080 tcp:<BACKEND_PORT>`.

## Gọi API

Mã nằm ở `lib/core/api`, dùng qua `api.dart`. Thư mục `generated/` do `./scripts/gen-api.sh` sinh ra từ `docs/04-api.yaml`, không sửa tay. Mốc thời gian sinh ra ở giờ UTC, gọi `toLocal()` trước khi hiển thị; ngày `YYYY-MM-DD` là chuỗi. Danh sách phân trang đọc bằng `pageOf(...)`; thêm endpoint phân trang vào `04-api.yaml` thì thêm một dòng trong `test/core/api/page_test.dart`. Không gắn bộ ghi log vào `Dio`: header và nội dung có token, mật khẩu.
