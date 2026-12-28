package com.gym.membership.api;

import com.gym.config.EndpointPermission;
import com.gym.membership.application.PackageService;
import com.gym.membership.domain.PackageStatus;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/packages")
class AdminPackageController {

    private static final String MANAGE = "package:manage";

    private final PackageService packages;

    AdminPackageController(PackageService packages) {
        this.packages = packages;
    }

    @GetMapping
    @EndpointPermission(MANAGE)
    List<AdminPackageResponse> listAdminPackages(@RequestParam(required = false) PackageStatus status) {
        return packages.list(status).stream().map(AdminPackageResponse::of).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @EndpointPermission(MANAGE)
    AdminPackageResponse createPackage(@Valid @RequestBody PackageRequest request) {
        return AdminPackageResponse.of(packages.create(request.toTerms()));
    }

    @PutMapping("/{id}")
    @EndpointPermission(MANAGE)
    AdminPackageResponse updatePackage(@PathVariable long id, @Valid @RequestBody PackageRequest request) {
        return AdminPackageResponse.of(packages.update(id, request.toTerms()));
    }

    @PatchMapping("/{id}/status")
    @EndpointPermission(MANAGE)
    AdminPackageResponse setPackageStatus(@PathVariable long id, @Valid @RequestBody PackageStatusRequest request) {
        return AdminPackageResponse.of(packages.setStatus(id, request.status()));
    }
}
