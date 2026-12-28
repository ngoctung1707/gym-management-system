package com.gym.membership.api;

import com.gym.config.EndpointPermission;
import com.gym.identity.CurrentUser;
import com.gym.membership.application.PackageService;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
class PackageController {

    private final PackageService packages;

    PackageController(PackageService packages) {
        this.packages = packages;
    }

    @GetMapping("/api/packages")
    @EndpointPermission(EndpointPermission.PUBLIC)
    List<MembershipPackageResponse> listPackages() {
        return packages.onSale().stream().map(MembershipPackageResponse::of).toList();
    }

    /** {@code current} là {@code null} khi chưa đăng nhập. */
    @GetMapping("/api/packages/{id}")
    @EndpointPermission(EndpointPermission.PUBLIC)
    PackageDetailResponse getPackage(@PathVariable long id, @AuthenticationPrincipal CurrentUser current) {
        return PackageDetailResponse.of(packages.offer(id, current == null ? null : current.userId()));
    }
}
