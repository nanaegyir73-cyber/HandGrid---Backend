package com.handygrid.category;

import com.handygrid.category.dto.CategoryRequest;
import com.handygrid.category.dto.CategoryResponse;
import com.handygrid.category.dto.CategoryStatusRequest;
import com.handygrid.common.ApiResponse;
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
 * Purpose: REST endpoints for browsing and managing service categories.
 */
@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    public ApiResponse<List<CategoryResponse>> findAll(
            @RequestParam(defaultValue = "false") boolean activeOnly,
            @RequestParam(required = false) String search,
            Authentication authentication) {
        List<CategoryResponse> categories = search == null
                ? categoryService.findAll(activeOnly, authentication)
                : categoryService.search(search, authentication);
        return ApiResponse.ok(categories);
    }

    @GetMapping("/active")
    public ApiResponse<List<CategoryResponse>> findActive() {
        return ApiResponse.ok(categoryService.findActive());
    }

    @GetMapping("/{id}")
    public ApiResponse<CategoryResponse> findById(
            @PathVariable Integer id,
            Authentication authentication) {
        return ApiResponse.ok(categoryService.findById(id, authentication));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<CategoryResponse>> create(@Valid @RequestBody CategoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(categoryService.create(request)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ApiResponse<CategoryResponse> update(
            @PathVariable Integer id,
            @Valid @RequestBody CategoryRequest request) {
        return ApiResponse.ok(categoryService.update(id, request));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ApiResponse<CategoryResponse> setActive(
            @PathVariable Integer id,
            @Valid @RequestBody CategoryStatusRequest request) {
        return ApiResponse.ok(categoryService.setActive(id, request.active()));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ApiResponse<Void> delete(@PathVariable Integer id) {
        categoryService.delete(id);
        return ApiResponse.okMessage("Category deleted successfully");
    }
}
