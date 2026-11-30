package com.handygrid.availability.repository;

import com.handygrid.availability.entity.ProviderAvailability;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProviderAvailabilityRepository extends JpaRepository<ProviderAvailability, Integer> {
    List<ProviderAvailability> findByProviderId(Integer providerId);

    List<ProviderAvailability> findByProviderIdAndServiceId(Integer providerId, Integer serviceId);

    boolean existsByProviderIdAndStartsAtLessThanAndEndsAtGreaterThan(
            Integer providerId,
            java.time.LocalDateTime endsAt,
            java.time.LocalDateTime startsAt);

    boolean existsByProviderIdAndIdNotAndStartsAtLessThanAndEndsAtGreaterThan(
            Integer providerId,
            Integer id,
            java.time.LocalDateTime endsAt,
            java.time.LocalDateTime startsAt);
}
