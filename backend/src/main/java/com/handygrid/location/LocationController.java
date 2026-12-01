package com.handygrid.location;

import com.handygrid.common.ApiResponse;
import com.handygrid.location.dto.LocationResponse;
import com.handygrid.location.dto.LocationSessionResponse;
import com.handygrid.location.dto.LocationUpdateRequest;
import com.handygrid.location.dto.StartLocationSessionResponse;
import jakarta.validation.Valid;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** REST endpoints for booking location sessions and location updates. */
@RestController
@RequestMapping("/api/location")
public class LocationController {

    private final LocationTrackingService locationTrackingService;

    public LocationController(LocationTrackingService locationTrackingService) {
        this.locationTrackingService = locationTrackingService;
    }

    @PostMapping("/bookings/{bookingId}/sessions")
    public ResponseEntity<ApiResponse<StartLocationSessionResponse>> startSession(
            Authentication authentication,
            @PathVariable Integer bookingId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Location tracking started",
                locationTrackingService.startSession(authentication, bookingId)));
    }

    @GetMapping("/bookings/{bookingId}/sessions/active")
    public ResponseEntity<ApiResponse<LocationSessionResponse>> getActiveSession(
            Authentication authentication,
            @PathVariable Integer bookingId) {
        Optional<LocationSessionResponse> session = locationTrackingService
                .getActiveSession(authentication, bookingId);
        return ResponseEntity.ok(ApiResponse.ok("Active location session retrieved", session.orElse(null)));
    }

    @GetMapping("/bookings/{bookingId}/sessions")
    public ResponseEntity<ApiResponse<Page<LocationSessionResponse>>> getSessionHistory(
            Authentication authentication,
            @PathVariable Integer bookingId,
            @PageableDefault(size = 50) Pageable pageable) {
        pageable = PageRequest.of(pageable.getPageNumber(), Math.min(pageable.getPageSize(), 200));
        return ResponseEntity.ok(ApiResponse.ok("Location session history retrieved",
                locationTrackingService.getSessionHistory(authentication, bookingId, pageable)));
    }

    @GetMapping("/sessions/{sessionId}")
    public ResponseEntity<ApiResponse<LocationSessionResponse>> getSession(
            Authentication authentication,
            @PathVariable Integer sessionId) {
        return ResponseEntity.ok(ApiResponse.ok("Location session retrieved",
                locationTrackingService.getSession(authentication, sessionId)));
    }

    @PostMapping("/sessions/{sessionId}/locations")
    public ResponseEntity<ApiResponse<LocationResponse>> recordLocation(
            Authentication authentication,
            @PathVariable Integer sessionId,
            @Valid @RequestBody LocationUpdateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Location update recorded",
                locationTrackingService.recordLocation(authentication, sessionId, request)));
    }

    @GetMapping("/sessions/{sessionId}/locations/latest")
    public ResponseEntity<ApiResponse<LocationResponse>> getLatestLocation(
            Authentication authentication,
            @PathVariable Integer sessionId) {
        Optional<LocationResponse> location = locationTrackingService
                .getLatestLocation(authentication, sessionId);
        return ResponseEntity.ok(ApiResponse.ok("Latest location retrieved", location.orElse(null)));
    }

    @GetMapping("/sessions/{sessionId}/locations")
    public ResponseEntity<ApiResponse<Page<LocationResponse>>> getLocationHistory(
            Authentication authentication,
            @PathVariable Integer sessionId,
            @PageableDefault(size = 50) Pageable pageable) {
        pageable = PageRequest.of(pageable.getPageNumber(), Math.min(pageable.getPageSize(), 200));
        return ResponseEntity.ok(ApiResponse.ok("Location history retrieved",
                locationTrackingService.getLocationHistory(authentication, sessionId, pageable)));
    }

    @PostMapping("/sessions/{sessionId}/stop")
    public ResponseEntity<ApiResponse<LocationSessionResponse>> stopSession(
            Authentication authentication,
            @PathVariable Integer sessionId) {
        return ResponseEntity.ok(ApiResponse.ok("Location tracking stopped",
                locationTrackingService.stopSession(authentication, sessionId)));
    }
}
