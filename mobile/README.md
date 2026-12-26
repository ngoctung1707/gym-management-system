# Mobile

Một ứng dụng Flutter cho Member và Trainer. Hiện chỉ có khung và màn tạm; chỉ hỗ trợ Android. Mã ứng dụng: `com.gym.mobile`.

Cần Flutter 3.50.x, Android SDK và JDK 21.

| Việc | Lệnh |
|---|---|
| Tải gói | `flutter pub get` |
| Kiểm tra mã và kiểm thử | `flutter analyze && flutter test` |
| Chạy trên điện thoại đang cắm | `flutter run` |
| Đóng APK thử | `flutter build apk --debug` |

Lần đóng đầu tiên phải tải Gradle và các thành phần Android nên lâu hơn. Tính năng đặt trong `lib/features/<tính_năng>/{data,domain,presentation}`.
