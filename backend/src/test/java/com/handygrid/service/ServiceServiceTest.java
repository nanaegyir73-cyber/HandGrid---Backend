package com.handygrid.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.handygrid.auth.CurrentUserResolver;
import com.handygrid.category.CategoryRepository;
import com.handygrid.category.entity.Category;
import com.handygrid.provider.ProviderRepository;
import com.handygrid.provider.entity.ProviderProfile;
import com.handygrid.service.dto.ServiceRequest;
import com.handygrid.service.dto.ServiceResponse;
import com.handygrid.service.entity.ServiceListing;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class ServiceServiceTest {

    @Mock
    private ServiceRepository serviceRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private ProviderRepository providerRepository;

    @Mock
    private CurrentUserResolver currentUserResolver;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private ServiceService serviceService;

    @Test
    void createUsesProviderOwnershipAndSchemaDefaults() {
        ProviderProfile provider = provider(7, 42);
        Category category = category(3, true);
        when(currentUserResolver.hasRole(authentication, "ADMIN", "SUPER_ADMIN")).thenReturn(false);
        when(currentUserResolver.hasRole(authentication, "PROVIDER")).thenReturn(true);
        when(currentUserResolver.requireUserId(authentication)).thenReturn(42);
        when(providerRepository.findByUserId(42)).thenReturn(Optional.of(provider));
        when(categoryRepository.findById(3)).thenReturn(Optional.of(category));
        when(serviceRepository.existsByCategoryIdAndTitleIgnoreCase(3, "Home repair")).thenReturn(false);
        when(serviceRepository.existsBySlug("home-repair")).thenReturn(false);
        when(serviceRepository.save(any(ServiceListing.class))).thenAnswer(invocation -> {
            ServiceListing service = invocation.getArgument(0);
            service.setId(11);
            return service;
        });

        ServiceResponse result = serviceService.create(authentication, request(7, 3));

        assertThat(result.providerId()).isEqualTo(7);
        assertThat(result.slug()).isEqualTo("home-repair");
        assertThat(result.serviceMode()).isEqualTo("CUSTOMER_LOCATION");
        assertThat(result.pricingType()).isEqualTo("FIXED");
        assertThat(result.status()).isEqualTo("DRAFT");
        assertThat(result.currency()).isEqualTo("GHS");
    }

    @Test
    void providerCannotCreateAServiceForAnotherProvider() {
        when(currentUserResolver.hasRole(authentication, "ADMIN", "SUPER_ADMIN")).thenReturn(false);
        when(currentUserResolver.hasRole(authentication, "PROVIDER")).thenReturn(true);
        when(currentUserResolver.requireUserId(authentication)).thenReturn(42);
        when(providerRepository.findByUserId(42)).thenReturn(Optional.of(provider(7, 42)));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> serviceService.create(authentication, request(8, 3)));

        assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        verify(serviceRepository, never()).save(any(ServiceListing.class));
    }

    @Test
    void providerCannotPublishAnUnpublishedService() {
        ServiceListing service = new ServiceListing();
        service.setId(11);
        service.setProviderId(7);
        service.setCategoryId(3);
        service.setStatus(ServiceStatus.PAUSED.name());
        when(serviceRepository.findById(11)).thenReturn(Optional.of(service));
        when(currentUserResolver.hasRole(authentication, "ADMIN", "SUPER_ADMIN")).thenReturn(false);
        when(currentUserResolver.hasRole(authentication, "PROVIDER")).thenReturn(true);
        when(currentUserResolver.requireUserId(authentication)).thenReturn(42);
        when(providerRepository.findByUserId(42)).thenReturn(Optional.of(provider(7, 42)));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> serviceService.setStatus(11, authentication, ServiceStatus.PUBLISHED));

        assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        verify(serviceRepository, never()).save(any(ServiceListing.class));
    }

    private static ProviderProfile provider(Integer id, Integer userId) {
        ProviderProfile provider = new ProviderProfile();
        provider.setId(id);
        provider.setUserId(userId);
        return provider;
    }

    private static Category category(Integer id, boolean active) {
        Category category = new Category();
        category.setId(id);
        category.setActive(active);
        return category;
    }

    private static ServiceRequest request(Integer providerId, Integer categoryId) {
        return new ServiceRequest(
                providerId,
                categoryId,
                "Home repair",
                "General home repairs",
                null,
                null,
                null,
                null,
                null,
                null,
                null);
    }
}
