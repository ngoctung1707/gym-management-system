package com.gym.identity.api;

import com.gym.config.EndpointPermission;
import com.gym.identity.CurrentUser;
import com.gym.identity.application.AuthService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class MeController {

    private final AuthService auth;

    MeController(AuthService auth) {
        this.auth = auth;
    }

    @GetMapping("/api/me")
    @EndpointPermission(EndpointPermission.AUTH)
    MeResponse getMe(@AuthenticationPrincipal CurrentUser current) {
        return MeResponse.of(auth.account(current));
    }
}
