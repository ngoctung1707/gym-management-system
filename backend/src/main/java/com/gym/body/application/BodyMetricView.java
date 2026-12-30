package com.gym.body.application;

import com.gym.body.BodyMeasurement;
import com.gym.body.domain.BodyMetric;
import com.gym.body.domain.MetricSource;

/** Một lần đo đã lưu. */
public record BodyMetricView(long id, MetricSource source, BodyMeasurement measurement) {

    static BodyMetricView of(BodyMetric metric) {
        return new BodyMetricView(metric.id(), metric.source(), metric.measurement());
    }
}
