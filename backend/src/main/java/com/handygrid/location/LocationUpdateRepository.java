package com.handygrid.location;

import com.handygrid.location.entity.LocationUpdate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LocationUpdateRepository extends JpaRepository<LocationUpdate, Integer> {

    Optional<LocationUpdate> findFirstBySessionIdOrderByRecordedAtDesc(Integer sessionId);

    List<LocationUpdate> findBySessionIdOrderByRecordedAtAsc(Integer sessionId);
}