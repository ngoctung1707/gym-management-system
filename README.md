# Hệ thống quản lý phòng gym

Đồ án tốt nghiệp: quản lý hội viên, thanh toán, check-in khuôn mặt, kế hoạch tập và PT.

## Chạy

Cần Docker Desktop.

1. Chép `.env.example` thành `.env` và đổi `POSTGRES_PASSWORD`.
2. Chạy `docker compose up --build`.

| Dịch vụ | Địa chỉ |
|---|---|
| Web | http://localhost:3000 |
| Backend | http://localhost:8080/actuator/health |
| PostgreSQL | `localhost:5432` |
| Face Service | Chỉ trong mạng nội bộ của Docker |

Cổng bị chiếm thì đổi `WEB_PORT`, `BACKEND_PORT`, `POSTGRES_PORT` trong `.env`.

Bật chế độ demo: đặt `SPRING_PROFILES_ACTIVE=demo` trong `.env` rồi chạy lại lệnh trên.

PostgreSQL chỉ nhận mật khẩu ở lần khởi tạo đầu tiên. Đổi `POSTGRES_PASSWORD` sau đó thì phải đổi cả trong CSDL.

## Phát triển

Cần JDK 21, Node 22 (từ 22.22.2), Python 3.12, Flutter 3.50.x. Kiểm thử backend chạy trên PostgreSQL thật nên cần Docker đang chạy. Lệnh kiểm thử và quy tắc mã nằm ở [CLAUDE.md](CLAUDE.md), tài liệu thiết kế ở [docs/](docs/).
