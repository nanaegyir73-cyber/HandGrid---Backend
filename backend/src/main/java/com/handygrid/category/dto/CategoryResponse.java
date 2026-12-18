package com.handygrid.category.dto;

import com.handygrid.category.entity.Category;

public record CategoryResponse(
        Integer id,
        Integer parentId,
        String name,
        String slug,
        String description,
        String iconUrl,
        boolean active,
        Integer displayOrder
) {
    public static CategoryResponse from(Category category) {
        return new CategoryResponse(
                category.getId(),
                category.getParentId(),
                category.getName(),
                category.getSlug(),
                category.getDescription(),
                category.getIconUrl(),
                category.isActive(),
                category.getDisplayOrder());
    }
}
