-- T1-03: đối soát VNPay và tìm hội viên không dấu.

-- Hai cột theo giờ thật, không theo giờ giả lập của chế độ demo (created_at thì theo giờ giả lập).
ALTER TABLE payment
  ADD COLUMN gateway_created_at timestamptz,   -- vnp_CreateDate đã gửi; querydr đòi đúng giá trị này
  ADD COLUMN gateway_checked_at timestamptz;   -- lần gần nhất hỏi VNPay, để không hỏi dồn dập

ALTER TABLE payment
  ADD CONSTRAINT ck_payment_gateway_time CHECK (status <> 'PENDING' OR gateway_created_at IS NOT NULL);

CREATE INDEX ix_payment_pending ON payment(gateway_created_at) WHERE status = 'PENDING';

CREATE EXTENSION IF NOT EXISTS unaccent;
