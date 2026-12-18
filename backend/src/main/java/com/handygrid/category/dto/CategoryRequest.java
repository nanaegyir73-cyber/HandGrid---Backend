package com.handygrid.category.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record CategoryRequest(
        @Positive Integer parentId,
        @NotBlank @Size(max = 100) String name,
        @Size(max = 255) String description,
        @Size(max = 500) String iconUrl,
        Boolean active,
        @PositiveOrZero Integer displayOrder
) {
}
