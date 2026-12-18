package com.handygrid.category;

import com.handygrid.auth.CurrentUserResolver;
import com.handygrid.category.dto.CategoryRequest;
import com.handygrid.category.dto.CategoryResponse;
import com.handygrid.category.entity.Category;
import com.handygrid.common.SlugUtils;
import com.handygrid.service.ServiceRepository;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

/**
 * Owner: Member 7
 * Purpose: Business logic for configurable service categories and subcategories.
 */
@Service
@Transactional
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final ServiceRepository serviceRepository;
    private final CurrentUserResolver currentUserResolver;

    public CategoryService(
            CategoryRepository categoryRepository,
            ServiceRepository serviceRepository,
            CurrentUserResolver currentUserResolver) {
        this.categoryRepository = categoryRepository;
        this.serviceRepository = serviceRepository;
        this.currentUserResolver = currentUserResolver;
    }

    public CategoryResponse create(CategoryRequest request) {
        if (categoryRepository.existsByNameIgnoreCase(request.name().trim())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A category with this name already exists");
        }
        validateParent(null, request.parentId());

        Category category = new Category();
        apply(category, request, true);
        category.setSlug(uniqueSlug(request.name(), null));
        return CategoryResponse.from(categoryRepository.save(category));
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> findAll(boolean activeOnly, Authentication authentication) {
        boolean administrator = isAdministrator(authentication);
        List<Category> categories = activeOnly || !administrator
                ? categoryRepository.findByActiveTrueOrderByDisplayOrderAscNameAsc()
                : categoryRepository.findAll();
        return categories.stream().map(CategoryResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> findActive() {
        return categoryRepository.findByActiveTrueOrderByDisplayOrderAscNameAsc()
                .stream().map(CategoryResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> search(String name, Authentication authentication) {
        if (!StringUtils.hasText(name)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Search name cannot be blank");
        }
        List<Category> categories = isAdministrator(authentication)
                ? categoryRepository.findByNameContainingIgnoreCaseOrderByDisplayOrderAscNameAsc(name.trim())
                : categoryRepository.findByNameContainingIgnoreCaseAndActiveTrueOrderByDisplayOrderAscNameAsc(name.trim());
        return categories.stream().map(CategoryResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public CategoryResponse findById(Integer id, Authentication authentication) {
        Category category = findCategory(id);
        if (!category.isActive() && !isAdministrator(authentication)) {
            throw notFound("Category not found");
        }
        return CategoryResponse.from(category);
    }

    public CategoryResponse update(Integer id, CategoryRequest request) {
        Category category = findCategory(id);
        if (categoryRepository.existsByNameIgnoreCaseAndIdNot(request.name().trim(), id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A category with this name already exists");
        }
        validateParent(id, request.parentId());

        String previousSlug = category.getSlug();
        apply(category, request, false);
        category.setSlug(uniqueSlug(request.name(), previousSlug));
        return CategoryResponse.from(categoryRepository.save(category));
    }

    public CategoryResponse setActive(Integer id, boolean active) {
        Category category = findCategory(id);
        category.setActive(active);
        return CategoryResponse.from(categoryRepository.save(category));
    }

    public void delete(Integer id) {
        Category category = findCategory(id);
        if (serviceRepository.countByCategoryId(id) > 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot delete a category that contains services; deactivate it instead");
        }
        if (categoryRepository.countByParentId(id) > 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot delete a category that has subcategories; move or delete them first");
        }
        categoryRepository.delete(category);
    }

    private void apply(Category category, CategoryRequest request, boolean creating) {
        category.setParentId(request.parentId());
        category.setName(request.name().trim());
        category.setDescription(clean(request.description()));
        category.setIconUrl(clean(request.iconUrl()));
        if (request.active() != null || creating) {
            category.setActive(request.active() == null || request.active());
        }
        if (request.displayOrder() != null || creating) {
            category.setDisplayOrder(request.displayOrder() == null ? 0 : request.displayOrder());
        }
    }

    private void validateParent(Integer categoryId, Integer parentId) {
        if (parentId == null) {
            return;
        }
        if (parentId.equals(categoryId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A category cannot be its own parent");
        }

        Set<Integer> visited = new HashSet<>();
        Integer currentId = parentId;
        while (currentId != null) {
            if (categoryId != null && categoryId.equals(currentId)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A category cannot be nested under its own child");
            }
            if (!visited.add(currentId)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The category hierarchy contains a cycle");
            }
            currentId = categoryRepository.findById(currentId)
                    .orElseThrow(() -> notFound("Parent category not found"))
                    .getParentId();
        }
    }

    private String uniqueSlug(String name, String currentSlug) {
        String base = SlugUtils.slugify(name);
        if (base.isEmpty()) {
            base = "category";
        }
        if (base.equals(currentSlug)) {
            return currentSlug;
        }
        String slug = base;
        int suffix = 2;
        while (categoryRepository.existsBySlug(slug)) {
            String tail = "-" + suffix++;
            slug = base.substring(0, Math.min(base.length(), 190 - tail.length())) + tail;
        }
        return slug;
    }

    private Category findCategory(Integer id) {
        if (id == null || id <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Category ID must be positive");
        }
        return categoryRepository.findById(id)
                .orElseThrow(() -> notFound("Category not found"));
    }

    private boolean isAdministrator(Authentication authentication) {
        return currentUserResolver.hasRole(authentication, "ADMIN", "SUPER_ADMIN");
    }

    private static String clean(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private static ResponseStatusException notFound(String message) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
    }
}
