-- T1-09: đổi ngày rảnh thì cả dãy ngày tập dời theo, ví dụ (2, 4, 6) thành (4, 6, 7). Ràng buộc cũ kiểm tra từng dòng nên
-- vỡ ở giữa chừng dù kết quả cuối không trùng. Chuyển sang kiểm tra khi kết thúc transaction (BR-25).
ALTER TABLE workout_plan_session
  DROP CONSTRAINT workout_plan_session_plan_id_day_of_week_key,
  ADD CONSTRAINT workout_plan_session_plan_id_day_of_week_key
    UNIQUE (plan_id, day_of_week) DEFERRABLE INITIALLY DEFERRED;
