#!/usr/bin/env bash
# Sinh lại kiểu dữ liệu và bảng câu báo lỗi cho web, mobile từ docs/04-api.yaml.
#   ./scripts/gen-api.sh           ghi đè hai thư mục generated/
#   ./scripts/gen-api.sh --check   không ghi gì, thoát mã 1 khi mã đã sinh khác với tài liệu
# Cần đã chạy `npm ci` trong web/ và `flutter pub get` trong mobile/.
set -euo pipefail

mode="${1:-write}"
case "$mode" in
  write | --check) ;;
  *) echo "Cách dùng: $0 [--check]" >&2; exit 2 ;;
esac

cd "$(dirname "${BASH_SOURCE[0]}")/.."
web_out=web/src/lib/api/generated
mobile_out=mobile/lib/core/api/generated
notice='// Mã do scripts/gen-api.sh sinh ra từ docs/04-api.yaml, không sửa tay.'

# Luôn sinh vào thư mục tạm trống: không sót tệp của schema đã xóa, lỗi giữa chừng không làm hỏng mã đang có.
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
mkdir "$tmp/web" "$tmp/mobile"

(cd web && npx --no-install openapi-typescript ../docs/04-api.yaml -o "$tmp/web/schema.ts") &
web_job=$!
(cd mobile && dart run swagger_parser -f swagger_parser.yaml -o "$tmp/dart")
wait "$web_job"
cp -r "$tmp/dart/exports.dart" "$tmp/dart/models" "$tmp/mobile/"
(cd web && node scripts/gen-error-messages.mjs ../docs/04-api.yaml \
  "$tmp/web/error-messages.ts" "$tmp/mobile/error_messages.dart")

# Kết quả luôn dùng LF, có dòng nhắc ở đầu mọi tệp.
find "$tmp/web" "$tmp/mobile" -type f -exec sed -i -e 's/\r$//' -e "1i $notice" {} +

if [ "$mode" = --check ]; then
  ok=true
  # --strip-trailing-cr: tệp lấy ra dạng CRLF trên Windows không phải là khác biệt.
  diff -rq --strip-trailing-cr "$tmp/web" "$web_out" || ok=false
  diff -rq --strip-trailing-cr "$tmp/mobile" "$mobile_out" || ok=false
  if [ "$ok" = false ]; then
    echo "Mã sinh ra đã cũ so với docs/04-api.yaml, hãy chạy ./scripts/gen-api.sh" >&2
    exit 1
  fi
  echo "Mã sinh ra khớp docs/04-api.yaml"
  exit 0
fi

rm -rf "$web_out" "$mobile_out"
mkdir -p "$(dirname "$web_out")" "$(dirname "$mobile_out")"
cp -r "$tmp/web" "$web_out"
cp -r "$tmp/mobile" "$mobile_out"
echo "Đã sinh $web_out và $mobile_out"
