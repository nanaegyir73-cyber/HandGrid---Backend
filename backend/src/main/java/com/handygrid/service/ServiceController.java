package com.handygrid.service;

import com.handygrid.common.ApiResponse;
import com.handygrid.service.dto.ServiceRequest;
import com.handygrid.service.dto.ServiceResponse;
import com.handygrid.service.dto.ServiceStatusRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Owner: Member 7
 * Purpose: REST endpoints for creating, updating, listing, and viewing service listings.
 */
@RestController
@RequestMapping("/api/services")
public class ServiceController {

    private final ServiceService serviceService;

    public ServiceController(ServiceService serviceService) {
        this.serviceService = serviceService;
    }

    @GetMapping
    public ApiResponse<List<ServiceResponse>> findAll(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Integer categoryId,
            @RequestParam(defaultValue = "false") boolean activeOnly,
            Authentication authentication) {
        List<ServiceResponse> services;
        if (search != null) {
            services = serviceService.search(search, authentication, activeOnly);
        } else if (categoryId != null) {
            services = serviceService.findByCategory(categoryId, authentication, activeOnly);
        } else {
            services = serviceService.findAll(authentication, activeOnly);
        }
        return ApiResponse.ok(services);
    }

    @GetMapping("/active")
    public ApiResponse<List<ServiceResponse>> findActive(Authentication authentication) {
        return ApiResponse.ok(serviceService.findActive(authentication));
    }

    @GetMapping("/category/{categoryId}")
    public ApiResponse<List<ServiceResponse>> findByCategory(
            @PathVariable Integer categoryId,
            @RequestParam(defaultValue = "false") boolean activeOnly,
            Authentication authentication) {
        return ApiResponse.ok(serviceService.findByCategory(categoryId, authentication, activeOnly));
    }

    @GetMapping("/{id}")
    public ApiResponse<ServiceResponse> findById(
            @PathVariable Integer id,
            Authentication authentication) {
        return ApiResponse.ok(serviceService.findById(id, authentication));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('PROVIDER', 'ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<ServiceResponse>> create(
            Authentication authentication,
            @Valid @RequestBody ServiceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(serviceService.create(authentication, request)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('PROVIDER', 'ADMIN', 'SUPER_ADMIN')")
    public ApiResponse<ServiceResponse> update(
            @PathVariable Integer id,
            Authentication authentication,
            @Valid @RequestBody ServiceRequest request) {
        return ApiResponse.ok(serviceService.update(id, authentication, request));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('PROVIDER', 'ADMIN', 'SUPER_ADMIN')")
    public ApiResponse<ServiceResponse> setStatus(
            @PathVariable Integer id,
            Authentication authentication,
            @Valid @RequestBody ServiceStatusRequest request) {
        return ApiResponse.ok(serviceService.setStatus(id, authentication, request.status()));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('PROVIDER', 'ADMIN', 'SUPER_ADMIN')")
    public ApiResponse<Void> archive(@PathVariable Integer id, Authentication authentication) {
        serviceService.archive(id, authentication);
        return ApiResponse.okMessage("Service archived successfully");
    }
}
