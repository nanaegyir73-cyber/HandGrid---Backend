package com.handygrid.service.dto;

import com.handygrid.service.PricingType;
import com.handygrid.service.ServiceMode;
import com.handygrid.service.ServiceStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record ServiceRequest(
        @NotNull @Positive Integer providerId,
        @NotNull @Positive Integer categoryId,
        @NotBlank @Size(max = 150) String title,
        @NotBlank @Size(max = 5000) String description,
        ServiceMode serviceMode,
        PricingType pricingType,
        @DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal basePrice,
        @Pattern(regexp = "[A-Za-z]{3}") String currency,
        @Positive Integer estimatedDurationMinutes,
        Boolean instantBookingEnabled,
        ServiceStatus status
) {
}
