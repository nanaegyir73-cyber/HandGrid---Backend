package com.handygrid.category;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.handygrid.category.dto.CategoryRequest;
import com.handygrid.category.dto.CategoryResponse;
import com.handygrid.category.entity.Category;
import com.handygrid.auth.CurrentUserResolver;
import com.handygrid.service.ServiceRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private ServiceRepository serviceRepository;

    @Mock
    private CurrentUserResolver currentUserResolver;

    @InjectMocks
    private CategoryService categoryService;

    @Test
    void createBuildsUniqueSlugAndDefaultsCategoryToActive() {
        when(categoryRepository.existsByNameIgnoreCase("Gardening")).thenReturn(false);
        when(categoryRepository.existsBySlug("gardening")).thenReturn(true);
        when(categoryRepository.existsBySlug("gardening-2")).thenReturn(false);
        when(categoryRepository.save(any(Category.class))).thenAnswer(invocation -> {
            Category category = invocation.getArgument(0);
            category.setId(5);
            return category;
        });

        CategoryResponse result = categoryService.create(
                new CategoryRequest(null, " Gardening ", null, null, null, null));

        assertThat(result.slug()).isEqualTo("gardening-2");
        assertThat(result.active()).isTrue();
        assertThat(result.displayOrder()).isZero();
    }

    @Test
    void deleteRejectsCategoriesThatStillContainServices() {
        Category category = new Category();
        category.setId(5);
        when(categoryRepository.findById(5)).thenReturn(java.util.Optional.of(category));
        when(serviceRepository.countByCategoryId(5)).thenReturn(1L);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> categoryService.delete(5));

        assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        verify(categoryRepository, never()).delete(any(Category.class));
    }
}
