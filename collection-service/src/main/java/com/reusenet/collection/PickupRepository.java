package com.reusenet.collection;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PickupRepository extends JpaRepository<Pickup, Long> {
    boolean existsByRequestId(Long requestId);
    Optional<Pickup> findByRequestId(Long requestId);
    List<Pickup> findByStatus(PickupStatus status);
    List<Pickup> findByStatusOrDriver(PickupStatus status, String driver);
}
