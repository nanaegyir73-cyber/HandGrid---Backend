package com.handygrid.location;

import com.handygrid.common.ApiResponse;
import com.handygrid.location.dto.*;
import jakarta.validation.Valid;

import java.util.List;

import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
public class LocationController {
    private final LocationManagementService service;

    public LocationController(LocationManagementService service) {
        this.service = service;
    }

    @GetMapping("/api/customer/addresses")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ApiResponse<List<CustomerAddressResponse>> addresses(Authentication a) {
        return ApiResponse.ok(service.listAddresses(a.getName()));
    }

    @PostMapping("/api/customer/addresses")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<CustomerAddressResponse>> createAddress(Authentication a, @Valid @RequestBody CustomerAddressRequest q) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Address saved successfully", service.createAddress(a.getName(), q)));
    }

    @PutMapping("/api/customer/addresses/{id}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ApiResponse<CustomerAddressResponse> updateAddress(Authentication a, @PathVariable Long id, @Valid @RequestBody CustomerAddressRequest q) {
        return ApiResponse.ok(service.updateAddress(a.getName(), id, q));
    }

    @DeleteMapping("/api/customer/addresses/{id}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ApiResponse<Void> deleteAddress(Authentication a, @PathVariable Long id) {
        service.deleteAddress(a.getName(), id);
        return ApiResponse.okMessage("Address deleted successfully");
    }

    @PutMapping("/api/customer/addresses/{id}/default")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ApiResponse<CustomerAddressResponse> selectDefault(Authentication a, @PathVariable Long id) {
        return ApiResponse.ok(service.selectDefaultAddress(a.getName(), id));
    }

    @GetMapping("/api/geography/regions")
    public ApiResponse<List<GeographyResponse>> regions() {
        return ApiResponse.ok(service.regions());
    }

    @GetMapping("/api/geography/cities")
    public ApiResponse<List<GeographyResponse>> cities(@RequestParam(required = false) Long regionId) {
        return ApiResponse.ok(service.cities(regionId));
    }

    @PostMapping("/api/geography/regions")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<GeographyResponse>> createRegion(@Valid @RequestBody RegionRequest q) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(service.createRegion(q)));
    }

    @PutMapping("/api/geography/regions/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ApiResponse<GeographyResponse> updateRegion(@PathVariable Long id, @Valid @RequestBody RegionRequest q) {
        return ApiResponse.ok(service.updateRegion(id, q));
    }

    @PostMapping("/api/geography/cities")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<GeographyResponse>> createCity(@Valid @RequestBody CityRequest q) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(service.createCity(q)));
    }

    @PutMapping("/api/geography/cities/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ApiResponse<GeographyResponse> updateCity(@PathVariable Long id, @Valid @RequestBody CityRequest q) {
        return ApiResponse.ok(service.updateCity(id, q));
    }
}
