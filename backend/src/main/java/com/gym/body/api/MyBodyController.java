package com.gym.body.api;

import com.gym.body.BodyAssessmentDetails;
import com.gym.body.application.BodyMetricService;
import com.gym.config.EndpointPermission;
import com.gym.identity.CurrentUser;
import jakarta.validation.Valid;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Hội viên lấy từ phiên đăng nhập, không nhận id từ ngoài. */
@RestController
@RequestMapping("/api/me")
class MyBodyController {

    private final BodyMetricService body;
    private final Clock clock;

    MyBodyController(BodyMetricService body, Clock clock) {
        this.body = body;
        this.clock = clock;
    }

    @PostMapping("/body-metrics")
    @ResponseStatus(HttpStatus.CREATED)
    @EndpointPermission("body:write:own")
    BodyMetricSavedResponse createBodyMetric(
            @AuthenticationPrincipal CurrentUser current, @Valid @RequestBody BodyMetricRequest request) {
        return BodyMetricSavedResponse.of(body.create(current.userId(), request.toMeasurement(clock.instant())));
    }

    @GetMapping("/body-metrics")
    @EndpointPermission("body:read:own")
    List<BodyMetricResponse> listMyBodyMetrics(
            @AuthenticationPrincipal CurrentUser current,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to) {
        return body.list(current.userId(), from, to).stream().map(BodyMetricResponse::of).toList();
    }

    @GetMapping("/body-assessment")
    @EndpointPermission("body:read:own")
    BodyAssessmentDetails getMyBodyAssessment(@AuthenticationPrincipal CurrentUser current) {
        return body.latestAssessment(current.userId());
    }
}
