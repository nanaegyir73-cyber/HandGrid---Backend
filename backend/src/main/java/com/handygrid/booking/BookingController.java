package com.handygrid.booking;

import com.handygrid.booking.dto.*;
import com.handygrid.common.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {
    private final BookingService service;

    public BookingController(BookingService s) {
        service = s;
    }

    @PostMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<BookingLocationResponse>> create(Authentication a, @Valid @RequestBody CreateBookingLocationRequest q) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Booking created successfully", service.createWithAddress(a.getName(), q)));
    }

    @GetMapping("/{id}/location")
    public ApiResponse<BookingLocationResponse> location(Authentication a, @PathVariable Long id) {
        return ApiResponse.ok(service.getAuthorizedLocation(a.getName(), id));
    }
}
