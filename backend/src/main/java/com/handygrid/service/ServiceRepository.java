package com.handygrid.service;

import com.handygrid.service.entity.ServiceListing;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Owner: Member 7
 * Purpose: Spring Data JPA repository for ServiceListing entities.
 */
@Repository
public interface ServiceRepository extends JpaRepository<ServiceListing, Integer> {

    Optional<ServiceListing> findByIdAndStatus(Integer id, String status);

    List<ServiceListing> findByProviderId(Integer providerId);

    List<ServiceListing> findByProviderIdAndStatus(Integer providerId, String status);

    boolean existsByIdAndProviderId(Integer id, Integer providerId);

    long countByCategoryId(Integer categoryId);

    boolean existsByCategoryIdAndTitleIgnoreCase(Integer categoryId, String title);

    boolean existsByCategoryIdAndTitleIgnoreCaseAndIdNot(Integer categoryId, String title, Integer id);

    boolean existsBySlug(String slug);

    boolean existsBySlugAndIdNot(String slug, Integer id);

    List<ServiceListing> findByCategoryId(Integer categoryId);

    List<ServiceListing> findByCategoryIdAndStatus(Integer categoryId, String status);

    List<ServiceListing> findByProviderIdAndCategoryId(Integer providerId, Integer categoryId);

    List<ServiceListing> findByProviderIdAndCategoryIdAndStatus(
            Integer providerId, Integer categoryId, String status);

    List<ServiceListing> findByStatusAndCategoryIdIn(String status, List<Integer> categoryIds);

    List<ServiceListing> findByProviderIdAndStatusAndCategoryIdIn(
            Integer providerId, String status, List<Integer> categoryIds);

    List<ServiceListing> findByTitleContainingIgnoreCase(String title);

    List<ServiceListing> findByTitleContainingIgnoreCaseAndStatusAndCategoryIdIn(
            String title, String status, List<Integer> categoryIds);

    List<ServiceListing> findByProviderIdAndTitleContainingIgnoreCase(Integer providerId, String title);

    List<ServiceListing> findByProviderIdAndTitleContainingIgnoreCaseAndStatusAndCategoryIdIn(
            Integer providerId, String title, String status, List<Integer> categoryIds);
}
