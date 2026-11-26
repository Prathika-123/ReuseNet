package com.reusenet.waste;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface WasteRequestRepository extends JpaRepository<WasteRequest, Long> {
    List<WasteRequest> findByRequesterOrderByIdDesc(String requester);
    List<WasteRequest> findByPublishedFalse();
}
