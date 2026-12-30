package com.gym.report.api;

import com.gym.config.EndpointPermission;
import com.gym.config.PageResponse;
import com.gym.membership.MembershipStatus;
import com.gym.report.application.MemberDirectoryService;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.Range;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class MemberDirectoryController {

    private final MemberDirectoryService members;

    MemberDirectoryController(MemberDirectoryService members) {
        this.members = members;
    }

    @GetMapping("/api/admin/members")
    @EndpointPermission("member:manage")
    PageResponse<MemberRowResponse> listMembers(
            @RequestParam(required = false)
            @Size(max = 120, message = "Tối đa 120 ký tự")
            @Pattern(regexp = "\\P{Cntrl}*", message = "Có ký tự không hợp lệ")
            String q,
            @RequestParam(required = false) MembershipStatus membershipStatus,
            @RequestParam(required = false) @Range(min = 0, max = 3_650, message = "Từ 0 đến 3.650 ngày")
            Integer expiringInDays,
            @RequestParam(required = false) Long trainerId,
            @RequestParam(defaultValue = "0") @Range(min = 0, max = 1_000_000, message = "Từ 0") int page,
            @RequestParam(defaultValue = "20") @Range(min = 1, max = 100, message = "Từ 1 đến 100") int size) {
        return members.search(q, membershipStatus, expiringInDays, trainerId, page, size).map(MemberRowResponse::of);
    }
}
