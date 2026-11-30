package com.handygrid.location;

import com.handygrid.location.entity.LocationSession;
import com.handygrid.location.entity.LocationSessionStatus;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LocationSessionRepository extends JpaRepository<LocationSession, Integer> {

    Optional<LocationSession> findFirstByBookingIdAndStatus(Integer bookingId, LocationSessionStatus status);
}