-- T1-10: PT duyệt kế hoạch.
-- status_changed_at: lúc vào trạng thái hiện tại. Với PENDING_REVIEW là lúc hội viên gửi; với DRAFT là mốc của hạn 24 giờ,
--   tính lại khi kế hoạch chờ duyệt quay về nháp vì hết phân công PT.
-- injured_regions: vùng chấn thương lúc soạn hoặc lúc PT duyệt. Bài PT cố ý giữ (override_reason) chỉ bị báo lại khi hội
--   viên khai thêm vùng mới. Kế hoạch cũ chưa có bài nào như vậy nên để rỗng.
ALTER TABLE workout_plan
  ADD COLUMN status_changed_at timestamptz,
  ADD COLUMN injured_regions   varchar(20)[] NOT NULL DEFAULT '{}'
             CHECK (injured_regions <@ ARRAY['NECK','SHOULDER','ELBOW','WRIST','LOWER_BACK','HIP','KNEE','ANKLE']::varchar[]);

UPDATE workout_plan SET status_changed_at = coalesce(archived_at, reviewed_at, created_at);

ALTER TABLE workout_plan ALTER COLUMN status_changed_at SET NOT NULL;
