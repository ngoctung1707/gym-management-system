package com.gym.checkin.api;

import com.gym.checkin.application.CheckInQueryService;
import com.gym.checkin.application.CheckInQueryService.Summary;
import com.gym.checkin.domain.CheckInResult;
import com.gym.config.EndpointPermission;
import com.gym.config.PageResponse;
import java.time.LocalDate;
import org.hibernate.validator.constraints.Range;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/check-ins")
class AdminCheckInController {

    static final String READ_ANY = "checkin:read:any";

    private final CheckInQueryService checkIns;

    AdminCheckInController(CheckInQueryService checkIns) {
        this.checkIns = checkIns;
    }

    @GetMapping
    @EndpointPermission(READ_ANY)
    PageResponse<CheckInFeedItem> listCheckIns(
            @RequestParam(required = false) LocalDate date,
            @RequestParam(required = false) CheckInResult result,
            @RequestParam(defaultValue = "0") @Range(min = 0, max = 1_000_000, message = "Từ 0") int page,
            @RequestParam(defaultValue = "20") @Range(min = 1, max = 100, message = "Từ 1 đến 100") int size) {
        return checkIns.list(date, result, page, size).map(CheckInFeedItem::of);
    }

    @GetMapping("/summary")
    @EndpointPermission(READ_ANY)
    Summary getCheckInSummary() {
        return checkIns.summary();
    }
}
