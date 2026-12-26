package com.gymtest;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Entity chỉ có trong mã kiểm thử. Nằm ngoài {@code com.gym} để ứng dụng không quét thấy: các context khác chạy
 * {@code ddl-auto=validate} và không có bảng này.
 */
@Entity
@Table(name = "time_sample")
public class TimeSample {

    @Id
    public Long id;

    public LocalTime startTime;
    public LocalDate day;
    public Instant occurredAt;
}
