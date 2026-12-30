# Hệ thống quản lý phòng gym

Đồ án tốt nghiệp: quản lý hội viên, thanh toán, check-in khuôn mặt, kế hoạch tập và PT.

## Chạy

Cần Docker Desktop.

1. Chép `.env.example` thành `.env`, đổi `POSTGRES_PASSWORD`, `JWT_SECRET`, `ADMIN_EMAIL`, `ADMIN_INITIAL_PASSWORD`. `JWT_SECRET` tạo bằng `openssl rand -base64 48`; ngắn hơn 32 byte thì backend không khởi động. `ADMIN_INITIAL_PASSWORD` phải từ 8 ký tự, giá trị mẫu cố ý không hợp lệ.
2. Chạy `docker compose up --build`.

| Dịch vụ | Địa chỉ |
|---|---|
| Web | http://localhost:3000 |
| Backend | http://localhost:8080/actuator/health |
| PostgreSQL | `localhost:5432` |
| Face Service | Chỉ trong mạng nội bộ của Docker |

Cổng bị chiếm thì đổi `WEB_PORT`, `BACKEND_PORT`, `POSTGRES_PORT` trong `.env`.

Bật chế độ demo: đặt `SPRING_PROFILES_ACTIVE=demo` và `DEMO_PASSWORD` (từ 8 ký tự) trong `.env` rồi chạy lại lệnh trên.

- Lần chạy đầu tạo dữ liệu demo, mọi ngày tính theo ngày đó. Các tài khoản dùng chung mật khẩu `DEMO_PASSWORD`: PT `minh@example.com`, `lan@example.com`; hội viên `ha@`, `an@`, `khang@`, `nam@`, `mai@`, `binh@example.com` và `hoivien01@` tới `hoivien40@example.com`. Bùi Khoa 17 tuổi nên không đăng nhập được.
- Chỉ số cơ thể demo: `ha@` có 3 lần đo; `an@` 29 % mỡ đo bằng InBody; `nam@` BMI 31; `mai@` 35 % mỡ là số ước lượng; `khang@` bình thường; `binh@` chưa có lần đo nào. CSDL demo tạo từ trước được bổ sung ở lần khởi động kế tiếp.
- Chạy lại không tạo thêm và không dời ngày. Muốn làm mới thì xóa CSDL bằng `docker compose down -v`: lệnh này xóa **mọi** dữ liệu và tệp đã tải lên.
- Tác vụ theo ngày (chuyển trạng thái gói, lịch tuần, chuyên cần) không tự chạy ở chế độ demo, Admin chạy tay ở `/admin/demo`.

Admin đầu tiên được tạo khi CSDL chưa có Admin nào và phải đổi mật khẩu ở lần đăng nhập đầu. Đổi `ADMIN_*` sau đó không có tác dụng.

PostgreSQL chỉ nhận mật khẩu ở lần khởi tạo đầu tiên. Đổi `POSTGRES_PASSWORD` sau đó thì phải đổi cả trong CSDL.

## Gọi API từ web và mobile

Đổi `docs/04-api.yaml` xong thì chạy `./scripts/gen-api.sh` (Git Bash) để sinh lại kiểu dữ liệu và bảng câu báo lỗi, rồi commit cả mã sinh ra. `./scripts/gen-api.sh --check` báo khi mã sinh ra đã cũ. Cần `npm ci` trong `web/` và `flutter pub get` trong `mobile/` trước.

Web gọi `/api` cùng tên miền, Next.js chuyển tiếp sang backend. Chạy `npm run dev` thì mặc định là `http://localhost:8080`, đổi bằng biến môi trường `BACKEND_URL`; Docker Compose tự đặt lúc build. Cách trỏ điện thoại tới backend: [mobile/README.md](mobile/README.md).

## Đo ngưỡng nhận diện khuôn mặt

Chỉ chụp người đã đồng ý. Mỗi người một thư mục con trong `face-service/anh-thu/` (Git bỏ qua thư mục này), mỗi người từ 3 ảnh JPEG hoặc PNG, mỗi ảnh chỉ một người. Trong PowerShell, ở thư mục gốc:

```
docker compose build face-service
docker compose run --rm --no-deps -v "${PWD}/face-service/anh-thu:/anh:ro" face-service python -m tools.measure /anh
```

Script chỉ in số tổng hợp, không in tên, không ghi tệp. Đo xong thì xóa ảnh. Kết quả lần đo đầu và cách chọn ngưỡng: [docs/ket-qua-do-khuon-mat.md](docs/ket-qua-do-khuon-mat.md).

Kiểm thử với mô hình thật cần tải mô hình (289 MB) một lần: `cd face-service`, `python -m tools.download_models`, rồi `python -m pytest -m model`.

## Máy Kiosk ở quầy

1. Admin mở **Check-in trực tiếp → Thiết bị Kiosk**, tạo thiết bị và sao chép khóa. Khóa chỉ hiện một lần; mất khóa thì tạo thiết bị mới và vô hiệu hóa thiết bị cũ.
2. Trên máy ở quầy, tạo **hồ sơ trình duyệt riêng**, không đăng nhập Admin ở hồ sơ đó: hội viên đứng ngay trước máy. Mở `/kiosk/setup`, dán khóa, chọn webcam.
3. Mở `/kiosk` ở chế độ toàn màn hình.

Trình duyệt chỉ cho dùng webcam ở `http://localhost` hoặc địa chỉ `https://`. Khuôn mặt được phát hiện ngay trên máy Kiosk; chỉ phần ảnh quanh khuôn mặt được gửi về backend và không lưu lại.

`/kiosk/setup` còn hiện thời gian phản hồi của 20 lượt gần nhất.

Phát hiện khuôn mặt dùng MediaPipe của Google. Thư viện và mô hình tải từ chính web: `npm run dev` và `npm run build` tự chép phần wasm vào `web/public/kiosk/wasm`, còn mô hình `web/public/kiosk/blaze_face_short_range.tflite` (BlazeFace short range, giấy phép Apache 2.0) nằm trong kho mã. MediaPipe có gửi số liệu sử dụng về Google; `Content-Security-Policy` của `/kiosk` (`web/next.config.ts`) chặn mọi địa chỉ ngoài. Quy tắc này gắn với trang được tải, nên liên kết từ khu vực khác vào `/kiosk` phải là `<a href>`, không dùng `Link`.

## Xóa dữ liệu khuôn mặt theo yêu cầu

Tới khi ứng dụng có chức năng tự xóa (T2-12), người quản trị xóa bằng tay. Hỏi đúng mã hội viên, rồi mở CSDL:

```
docker compose exec postgres sh -c 'psql -U $POSTGRES_USER -d $POSTGRES_DB'
```

Thay `HV0001` ở **cả hai** câu rồi chạy cả khối. Dữ liệu đặc trưng bị xóa hẳn, bản đồng ý được đóng lại; hai việc nằm trong một transaction nên không bao giờ chỉ xong một nửa. Kết quả đúng là `DELETE 3` và `UPDATE 1`; `DELETE 0` là sai mã hoặc người này chưa đăng ký.

```sql
BEGIN;
DELETE FROM face_data
WHERE member_id = (SELECT id FROM member WHERE member_code = 'HV0001');
UPDATE consent_record SET revoked_at = now()
WHERE member_id = (SELECT id FROM member WHERE member_code = 'HV0001')
  AND type = 'BIOMETRIC' AND revoked_at IS NULL;
COMMIT;
```

## Thử kết nối VNPay, Gemini, email

Gọi dịch vụ thật nên không nằm trong `./mvnw verify`. Điền `VNPAY_*`, `GEMINI_*`, `MAIL_*` vào `.env` rồi chạy trong PowerShell:

```
powershell -ExecutionPolicy Bypass -File .\scripts\thu-ket-noi.ps1 -Phan email
```

`-Phan` nhận `email`, `gemini`, `vnpay` hoặc `tatca`. Phần nào thiếu biến thì được bỏ qua. Script không in giá trị nào trong `.env`.

Riêng VNPay cần backend chạy bản mới nhất (`docker compose up --build -d`) và tunnel mở ở cửa sổ khác: `ngrok http 3000`. Tunnel trỏ vào web, web chuyển tiếp `/api` sang backend, nhờ vậy trang quay về sau khi trả tiền và IPN dùng chung một tên miền. Địa chỉ IPN khai với VNPay phải là `https://<tên miền ngrok>/api/payments/vnpay/ipn`. Tunnel đưa **cả** web và backend ra Internet, gồm tài khoản demo nếu đang bật `demo`: thử xong thì tắt.

Kết quả đã ghi: [docs/ket-qua-thu-ket-noi.md](docs/ket-qua-thu-ket-noi.md).

## Phát triển

Cần JDK 21, Node 22 (từ 22.22.2), Python 3.12, Flutter 3.50.x. Kiểm thử backend chạy trên PostgreSQL thật nên cần Docker đang chạy. Lệnh kiểm thử và quy tắc mã nằm ở [CLAUDE.md](CLAUDE.md), tài liệu thiết kế ở [docs/](docs/).
