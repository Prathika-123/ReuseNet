package com.reusenet.facility;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface FacilityRepository extends JpaRepository<Facility, Long> {

    @Query("select f from Facility f where f.operational = true "
         + "and :type member of f.acceptedTypes "
         + "and (f.capacityKg - f.usedKg) >= :qty")
    List<Facility> findAvailable(@Param("type") WasteType type, @Param("qty") double qty);
}
