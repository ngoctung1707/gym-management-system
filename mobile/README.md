# Mobile

Một ứng dụng Flutter cho Member và Trainer. Hiện có đăng nhập, đổi mật khẩu, đăng xuất và khung 5 tab của Member (nội dung các tab làm ở việc sau); Trainer và Admin được hướng dẫn dùng trang web. Chỉ hỗ trợ Android. Mã ứng dụng: `com.gym.mobile`.

Cần Flutter 3.50.x, Android SDK và JDK 21.

| Việc | Lệnh |
|---|---|
| Tải gói | `flutter pub get` |
| Kiểm tra mã và kiểm thử | `flutter analyze && flutter test` |
| Chạy trên điện thoại đang cắm | Xem mục "Chạy trên điện thoại" |
| Đóng APK thử | `flutter build apk --debug --dart-define=API_BASE_URL=<địa chỉ>` |

Lần đóng đầu tiên phải tải Gradle và các thành phần Android nên lâu hơn. Tính năng đặt trong `lib/features/<tính_năng>/{data,domain,presentation}`.

## Địa chỉ backend

Truyền qua `--dart-define=API_BASE_URL=...`, gồm cả `/api`. Không ghi địa chỉ trong mã. Thiếu biến này thì lớp gọi API báo lỗi ngay khi khởi tạo.

## Chạy trên điện thoại

1. Trên điện thoại: bật **Tùy chọn nhà phát triển** (chạm 7 lần vào "Số bản dựng" trong phần giới thiệu điện thoại), rồi bật **Gỡ lỗi USB**.
2. Trên laptop, ở thư mục gốc của kho mã: `docker compose up --build -d`, đợi `docker compose ps` báo `backend` là `healthy`.
3. Cắm cáp, mở khóa điện thoại, đồng ý hộp thoại cho phép gỡ lỗi. `adb devices` phải thấy điện thoại ở trạng thái `device`; `unauthorized` nghĩa là chưa đồng ý.
4. Trong thư mục `mobile/`:

```
adb reverse tcp:8080 tcp:8080
flutter pub get
flutter run --dart-define=API_BASE_URL=http://localhost:8080/api
```

5. Đăng nhập bằng `ADMIN_EMAIL` và mật khẩu trong `.env`. Ứng dụng báo Admin dùng trang web, kể cả khi còn mật khẩu tạm: đổi mật khẩu tạm trên web. Màn đổi mật khẩu của ứng dụng chỉ dành cho Member nên thử được từ T1-01, khi có tài khoản Member; Trainer có từ T1-04.

Muốn cài APK đã đóng: `adb install -r build/app/outputs/flutter-apk/app-debug.apk`, vẫn cần `adb reverse`.

| Gặp | Cách xử lý |
|---|---|
| Báo không kết nối được | Chạy lại `adb reverse`, xem `adb reverse --list`; kiểm tra backend còn `healthy` |
| Ứng dụng dừng ngay khi mở, log nhắc `API_BASE_URL` | Thiếu `--dart-define=API_BASE_URL=...` |
| Cắm nhiều thiết bị | Thêm `-s <mã thiết bị>` cho `adb`, `-d <mã thiết bị>` cho `flutter run` |

`adb reverse` cho `localhost:8080` của điện thoại trỏ về laptop, phải chạy lại mỗi lần cắm cáp hoặc khởi động lại điện thoại. Đổi `BACKEND_PORT` trong `.env` thì đổi số sau: `adb reverse tcp:8080 tcp:<BACKEND_PORT>`.

## Giao diện

Màu, kiểu chữ, đổ bóng nằm ở `lib/core/theme/app_tokens.dart`, đặt theo tên biến Figma; màn hình chỉ dùng tên, không ghi mã màu hay cỡ chữ. Kiểm thử so từng giá trị với `docs/figma/gym-design-system.js` (trừ các màu ghi ở `docs/06-anh-xa-giao-dien.md` mục 3), tính tương phản của các cặp màu đang dùng và báo đỏ khi có mã màu viết thẳng trong `lib/`. Phông nằm trong `assets/fonts` kèm giấy phép OFL, không tải từ mạng.

Đăng xuất hoặc đổi tài khoản thì toàn bộ provider được tạo lại (`ProviderScope` trong `main.dart`). Dữ liệu của người dùng phải nằm trong provider, không để trong biến tĩnh.

## Gọi API

Mã nằm ở `lib/core/api`, dùng qua `api.dart`. Thư mục `generated/` do `./scripts/gen-api.sh` sinh ra từ `docs/04-api.yaml`, không sửa tay. Mốc thời gian sinh ra ở giờ UTC, gọi `toLocal()` trước khi hiển thị; ngày `YYYY-MM-DD` là chuỗi. Danh sách phân trang đọc bằng `pageOf(...)`; thêm endpoint phân trang vào `04-api.yaml` thì thêm một dòng trong `test/core/api/page_test.dart`. Không gắn bộ ghi log vào `Dio`: header và nội dung có token, mật khẩu.
