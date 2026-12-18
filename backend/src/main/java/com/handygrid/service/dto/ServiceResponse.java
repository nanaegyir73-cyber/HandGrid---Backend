package com.handygrid.service.dto;

import com.handygrid.service.entity.ServiceListing;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ServiceResponse(
        Integer id,
        Integer providerId,
        Integer categoryId,
        String title,
        String slug,
        String description,
        String serviceMode,
        String pricingType,
        BigDecimal basePrice,
        String currency,
        Integer estimatedDurationMinutes,
        Boolean instantBookingEnabled,
        String status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static ServiceResponse from(ServiceListing service) {
        return new ServiceResponse(
                service.getId(),
                service.getProviderId(),
                service.getCategoryId(),
                service.getTitle(),
                service.getSlug(),
                service.getDescription(),
                service.getServiceMode(),
                service.getPricingType(),
                service.getBasePrice(),
                service.getCurrency(),
                service.getEstimatedDurationMinutes(),
                service.getInstantBookingEnabled(),
                service.getStatus(),
                service.getCreatedAt(),
                service.getUpdatedAt());
    }
}
