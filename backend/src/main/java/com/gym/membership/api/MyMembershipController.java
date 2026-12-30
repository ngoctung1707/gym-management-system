package com.gym.membership.api;

import com.gym.config.EndpointPermission;
import com.gym.identity.CurrentUser;
import com.gym.membership.application.MembershipService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/me/memberships")
class MyMembershipController {

    private final MembershipService memberships;

    MyMembershipController(MembershipService memberships) {
        this.memberships = memberships;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @EndpointPermission("membership:write:own")
    MembershipResponse registerMembership(
            @AuthenticationPrincipal CurrentUser current, @Valid @RequestBody RegisterMembershipRequest request) {
        return MembershipResponse.of(
                memberships.register(current.userId(), request.packageId(), request.preferredTrainerId()));
    }

    @GetMapping("/current")
    @EndpointPermission("membership:read:own")
    CurrentMembershipResponse getCurrentMembership(@AuthenticationPrincipal CurrentUser current) {
        return CurrentMembershipResponse.of(memberships.current(current.userId()));
    }

    @PostMapping("/{id}/cancel")
    @EndpointPermission("membership:write:own")
    MembershipResponse cancelPendingMembership(
            @AuthenticationPrincipal CurrentUser current, @PathVariable long id) {
        return MembershipResponse.of(memberships.cancel(current.userId(), id));
    }
}
