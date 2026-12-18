package com.handygrid.service;

import com.handygrid.auth.CurrentUserResolver;
import com.handygrid.category.CategoryRepository;
import com.handygrid.category.entity.Category;
import com.handygrid.common.SlugUtils;
import com.handygrid.provider.ProviderRepository;
import com.handygrid.provider.entity.ProviderProfile;
import com.handygrid.service.dto.ServiceRequest;
import com.handygrid.service.dto.ServiceResponse;
import com.handygrid.service.entity.ServiceListing;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

/**
 * Owner: Member 7
 * Purpose: Business logic for provider service listings, pricing, and service areas.
 */
@Service
@Transactional
public class ServiceService {

    private static final String PUBLISHED = ServiceStatus.PUBLISHED.name();

    private final ServiceRepository serviceRepository;
    private final CategoryRepository categoryRepository;
    private final ProviderRepository providerRepository;
    private final CurrentUserResolver currentUserResolver;

    public ServiceService(
            ServiceRepository serviceRepository,
            CategoryRepository categoryRepository,
            ProviderRepository providerRepository,
            CurrentUserResolver currentUserResolver) {
        this.serviceRepository = serviceRepository;
        this.categoryRepository = categoryRepository;
        this.providerRepository = providerRepository;
        this.currentUserResolver = currentUserResolver;
    }

    public ServiceResponse create(Authentication authentication, ServiceRequest request) {
        boolean administrator = isAdministrator(authentication);
        ProviderProfile provider = resolveWritableProvider(authentication, request.providerId(), administrator);
        Category category = findCategoryForWrite(request.categoryId(), administrator);
        String title = request.title().trim();

        if (serviceRepository.existsByCategoryIdAndTitleIgnoreCase(category.getId(), title)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A service with this title already exists in the category");
        }

        ServiceStatus status = request.status() == null ? ServiceStatus.DRAFT : request.status();
        validateStatusChange(status, administrator, null);
        validateCategoryStatus(category, status);

        ServiceListing service = new ServiceListing();
        service.setProviderId(provider.getId());
        apply(service, request, title);
        service.setSlug(uniqueSlug(title));
        service.setStatus(status.name());
        return ServiceResponse.from(serviceRepository.save(service));
    }

    @Transactional(readOnly = true)
    public List<ServiceResponse> findAll(Authentication authentication, boolean activeOnly) {
        boolean administrator = isAdministrator(authentication);
        Integer providerId = providerIdForRead(authentication);
        List<ServiceListing> services;

        if (activeOnly || !administrator && providerId == null) {
            services = publishedServices(providerId);
        } else if (administrator) {
            services = serviceRepository.findAll();
        } else if (providerId != null) {
            services = serviceRepository.findByProviderId(providerId);
        } else {
            services = publishedServices(null);
        }
        return services.stream().map(ServiceResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<ServiceResponse> findActive(Authentication authentication) {
        return findAll(authentication, true);
    }

    @Transactional(readOnly = true)
    public List<ServiceResponse> search(String title, Authentication authentication, boolean activeOnly) {
        if (!StringUtils.hasText(title)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Search title cannot be blank");
        }
        String query = title.trim();
        boolean administrator = isAdministrator(authentication);
        Integer providerId = providerIdForRead(authentication);
        List<ServiceListing> services;

        if (administrator && !activeOnly) {
            services = serviceRepository.findByTitleContainingIgnoreCase(query);
        } else if (administrator) {
            List<Integer> activeCategoryIds = activeCategoryIds();
            services = activeCategoryIds.isEmpty()
                    ? List.of()
                    : serviceRepository.findByTitleContainingIgnoreCaseAndStatusAndCategoryIdIn(
                            query, PUBLISHED, activeCategoryIds);
        } else if (providerId != null && !activeOnly) {
            services = serviceRepository.findByProviderIdAndTitleContainingIgnoreCase(providerId, query);
        } else if (providerId != null) {
            List<Integer> activeCategoryIds = activeCategoryIds();
            services = activeCategoryIds.isEmpty()
                    ? List.of()
                    : serviceRepository.findByProviderIdAndTitleContainingIgnoreCaseAndStatusAndCategoryIdIn(
                            providerId, query, PUBLISHED, activeCategoryIds);
        } else {
            List<Integer> activeCategoryIds = activeCategoryIds();
            services = activeCategoryIds.isEmpty()
                    ? List.of()
                    : serviceRepository.findByTitleContainingIgnoreCaseAndStatusAndCategoryIdIn(
                            query, PUBLISHED, activeCategoryIds);
        }
        return services.stream().map(ServiceResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<ServiceResponse> findByCategory(
            Integer categoryId,
            Authentication authentication,
            boolean activeOnly) {
        Category category = findCategory(categoryId);
        boolean administrator = isAdministrator(authentication);
        Integer providerId = providerIdForRead(authentication);
        if (!category.isActive() && !administrator && providerId == null) {
            throw notFound("Category not found");
        }

        List<ServiceListing> services;
        if (administrator && !activeOnly) {
            services = serviceRepository.findByCategoryId(categoryId);
        } else if (providerId != null && !activeOnly) {
            services = serviceRepository.findByProviderIdAndCategoryId(providerId, categoryId);
        } else if (activeOnly && !category.isActive()) {
            services = List.of();
        } else if (providerId != null) {
            services = serviceRepository.findByProviderIdAndCategoryIdAndStatus(providerId, categoryId, PUBLISHED);
        } else {
            services = serviceRepository.findByCategoryIdAndStatus(categoryId, PUBLISHED);
        }
        return services.stream().map(ServiceResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ServiceResponse findById(Integer id, Authentication authentication) {
        ServiceListing service = findService(id);
        if (isAdministrator(authentication)) {
            return ServiceResponse.from(service);
        }

        Integer providerId = providerIdForRead(authentication);
        if (providerId != null && providerId.equals(service.getProviderId())) {
            return ServiceResponse.from(service);
        }
        if (service.isPublished() && isCategoryActive(service.getCategoryId())) {
            return ServiceResponse.from(service);
        }
        throw notFound("Service not found");
    }

    public ServiceResponse update(Integer id, Authentication authentication, ServiceRequest request) {
        ServiceListing service = findService(id);
        requireManager(authentication, service);
        if (!Objects.equals(request.providerId(), service.getProviderId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A service's provider cannot be changed");
        }

        Category category = findCategoryForWrite(request.categoryId(), isAdministrator(authentication));
        String title = request.title().trim();
        if (serviceRepository.existsByCategoryIdAndTitleIgnoreCaseAndIdNot(category.getId(), title, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A service with this title already exists in the category");
        }
        ServiceStatus status = request.status() == null
                ? ServiceStatus.valueOf(service.getStatus())
                : request.status();
        validateStatusChange(status, isAdministrator(authentication), service.getStatus());
        validateCategoryStatus(category, status);

        String previousTitle = service.getTitle();
        String previousSlug = service.getSlug();
        service.setCategoryId(category.getId());
        apply(service, request, title);
        if (!title.equals(previousTitle)) {
            service.setSlug(uniqueSlug(title, previousSlug, id));
        }
        service.setStatus(status.name());
        return ServiceResponse.from(serviceRepository.save(service));
    }

    public ServiceResponse setStatus(Integer id, Authentication authentication, ServiceStatus status) {
        ServiceListing service = findService(id);
        requireManager(authentication, service);
        boolean administrator = isAdministrator(authentication);
        validateStatusChange(status, administrator, service.getStatus());
        validateCategoryStatus(findCategory(service.getCategoryId()), status);
        service.setStatus(status.name());
        return ServiceResponse.from(serviceRepository.save(service));
    }

    public void archive(Integer id, Authentication authentication) {
        ServiceListing service = findService(id);
        requireManager(authentication, service);
        service.setStatus(ServiceStatus.ARCHIVED.name());
        serviceRepository.save(service);
    }

    private List<ServiceListing> publishedServices(Integer providerId) {
        List<Integer> activeCategoryIds = activeCategoryIds();
        if (activeCategoryIds.isEmpty()) {
            return List.of();
        }
        return providerId == null
                ? serviceRepository.findByStatusAndCategoryIdIn(PUBLISHED, activeCategoryIds)
                : serviceRepository.findByProviderIdAndStatusAndCategoryIdIn(
                        providerId, PUBLISHED, activeCategoryIds);
    }

    private List<Integer> activeCategoryIds() {
        return categoryRepository.findByActiveTrueOrderByDisplayOrderAscNameAsc()
                .stream().map(Category::getId).toList();
    }

    private boolean isCategoryActive(Integer categoryId) {
        return categoryRepository.findById(categoryId).map(Category::isActive).orElse(false);
    }

    private ProviderProfile resolveWritableProvider(
            Authentication authentication,
            Integer requestedProviderId,
            boolean administrator) {
        if (administrator) {
            return providerRepository.findById(requestedProviderId)
                    .orElseThrow(() -> notFound("Provider not found"));
        }
        if (!currentUserResolver.hasRole(authentication, "PROVIDER")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only providers can manage services");
        }
        Integer userId = currentUserResolver.requireUserId(authentication);
        ProviderProfile provider = providerRepository.findByUserId(userId)
                .orElseThrow(() -> notFound("Provider profile not found"));
        if (!provider.getId().equals(requestedProviderId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot manage another provider's services");
        }
        return provider;
    }

    private Integer providerIdForRead(Authentication authentication) {
        if (!currentUserResolver.hasRole(authentication, "PROVIDER")) {
            return null;
        }
        Integer userId = currentUserResolver.requireUserId(authentication);
        return providerRepository.findByUserId(userId)
                .map(ProviderProfile::getId)
                .orElseThrow(() -> notFound("Provider profile not found"));
    }

    private void requireManager(Authentication authentication, ServiceListing service) {
        if (isAdministrator(authentication)) {
            return;
        }
        if (!currentUserResolver.hasRole(authentication, "PROVIDER")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the provider or an administrator can manage this service");
        }
        Integer providerId = providerIdForRead(authentication);
        if (!providerId.equals(service.getProviderId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot manage another provider's services");
        }
    }

    private Category findCategoryForWrite(Integer categoryId, boolean administrator) {
        Category category = findCategory(categoryId);
        if (!category.isActive() && !administrator) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Services can only be assigned to active categories");
        }
        return category;
    }

    private Category findCategory(Integer categoryId) {
        if (categoryId == null || categoryId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Category ID must be positive");
        }
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> notFound("Category not found"));
    }

    private ServiceListing findService(Integer id) {
        if (id == null || id <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Service ID must be positive");
        }
        return serviceRepository.findById(id)
                .orElseThrow(() -> notFound("Service not found"));
    }

    private void validateCategoryStatus(Category category, ServiceStatus status) {
        if (status == ServiceStatus.PUBLISHED && !category.isActive()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Services cannot be published in an inactive category");
        }
    }

    private void validateStatusChange(
            ServiceStatus status,
            boolean administrator,
            String currentStatus) {
        if (!administrator && (status == ServiceStatus.REJECTED
                || status == ServiceStatus.ARCHIVED
                || status == ServiceStatus.PUBLISHED
                        && !ServiceStatus.PUBLISHED.name().equals(currentStatus))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only an administrator can publish or reject a service");
        }
    }

    private void apply(ServiceListing service, ServiceRequest request, String title) {
        service.setCategoryId(request.categoryId());
        service.setTitle(title);
        service.setDescription(request.description().trim());
        service.setServiceMode((request.serviceMode() == null
                ? ServiceMode.CUSTOMER_LOCATION
                : request.serviceMode()).name());
        service.setPricingType((request.pricingType() == null ? PricingType.FIXED : request.pricingType()).name());
        service.setBasePrice(request.basePrice());
        service.setCurrency(StringUtils.hasText(request.currency())
                ? request.currency().toUpperCase(Locale.ROOT)
                : "GHS");
        service.setEstimatedDurationMinutes(request.estimatedDurationMinutes());
        service.setInstantBookingEnabled(Boolean.TRUE.equals(request.instantBookingEnabled()));
    }

    private String uniqueSlug(String title) {
        return uniqueSlug(title, null, null);
    }

    private String uniqueSlug(String title, String currentSlug, Integer currentId) {
        String base = SlugUtils.slugify(title);
        if (base.isEmpty()) {
            base = "service";
        }
        if (base.equals(currentSlug)) {
            return currentSlug;
        }
        String slug = base;
        int suffix = 2;
        while (currentId == null
                ? serviceRepository.existsBySlug(slug)
                : serviceRepository.existsBySlugAndIdNot(slug, currentId)) {
            String tail = "-" + suffix++;
            slug = base.substring(0, Math.min(base.length(), 190 - tail.length())) + tail;
        }
        return slug;
    }

    private boolean isAdministrator(Authentication authentication) {
        return currentUserResolver.hasRole(authentication, "ADMIN", "SUPER_ADMIN");
    }

    private static ResponseStatusException notFound(String message) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
    }
}
