package com.reusenet.collection;

import com.reusenet.collection.events.PickupStatusChanged;
import com.reusenet.collection.events.WasteRequestCreated;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;

@Service
public class CollectionService {
    private static final Logger log = LoggerFactory.getLogger(CollectionService.class);

    private final PickupRepository repo;
    private final FacilityClient facilities;
    private final RabbitTemplate rabbit;

    public CollectionService(PickupRepository repo, FacilityClient facilities, RabbitTemplate rabbit) {
        this.repo = repo;
        this.facilities = facilities;
        this.rabbit = rabbit;
    }

    /** Called by the event listener. Idempotent: a duplicate event creates nothing. */
    public void createPickup(WasteRequestCreated e) {
        if (repo.existsByRequestId(e.requestId())) {
            log.info("Duplicate event for request {}, ignored", e.requestId());
            return;
        }
        Pickup p = new Pickup();
        p.setRequestId(e.requestId());
        p.setRequester(e.requester());
        p.setWasteType(e.wasteType());
        p.setQuantityKg(e.quantityKg());
        p.setAddress(e.address());
        p.setLatitude(e.latitude());
        p.setLongitude(e.longitude());
        try {
            p = repo.save(p);
        } catch (DataIntegrityViolationException dup) {
            return; // lost a race with a duplicate delivery
        }
        tryAllocate(p);
    }

    /** Allocation: hard filters happen in Facility Service, scoring happens here. */
    public void tryAllocate(Pickup p) {
        if (p.getStatus() != PickupStatus.PENDING) return;
        try {
            List<FacilityDto> candidates = facilities.findAvailable(p.getWasteType(), p.getQuantityKg()); // SYNC call
            if (candidates.isEmpty()) {
                log.info("No facility can take request {} right now, will retry", p.getRequestId());
                return;
            }
            for (FacilityDto f : rank(candidates, p)) {
                if (facilities.reserve(f.id(), String.valueOf(p.getRequestId()), p.getWasteType(), p.getQuantityKg())) {
                    p.setFacilityId(f.id());
                    p.setFacilityName(f.name());
                    p.setStatus(PickupStatus.ALLOCATED);
                    repo.save(p);
                    publishStatus(p);
                    return;
                }
            }
        } catch (FacilityUnavailableException e) {
            log.warn("Facility Service unavailable, request {} stays PENDING and will be retried", p.getRequestId());
        } catch (ObjectOptimisticLockingFailureException e) {
            log.info("Pickup {} was updated concurrently, skipping", p.getId());
        } catch (RuntimeException e) {
            log.error("Allocation failed for request {}", p.getRequestId(), e);
        }
    }

    /** Score = 0.6 * normalised distance + 0.4 * utilisation after this load. Lower is better. */
    List<FacilityDto> rank(List<FacilityDto> candidates, Pickup p) {
        double maxDist = candidates.stream()
                .mapToDouble(f -> km(p.getLatitude(), p.getLongitude(), f.latitude(), f.longitude()))
                .max().orElse(1);
        return candidates.stream().sorted(Comparator.comparingDouble(f -> {
            double d = maxDist == 0 ? 0 : km(p.getLatitude(), p.getLongitude(), f.latitude(), f.longitude()) / maxDist;
            double u = (f.usedKg() + p.getQuantityKg()) / f.capacityKg();
            return 0.6 * d + 0.4 * u;
        })).toList();
    }

    private static double km(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1), dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 6371 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    /** Pending pickups are retried, so allocation resumes once Facility Service is back. */
    @Scheduled(fixedDelay = 15_000)
    public void retryPending() {
        repo.findByStatus(PickupStatus.PENDING).forEach(this::tryAllocate);
    }

    public Pickup accept(Long id, String driver) {
        Pickup p = repo.findById(id).orElseThrow(() -> new IllegalArgumentException("Pickup not found"));
        if (p.getStatus() != PickupStatus.ALLOCATED) throw new IllegalStateException("Pickup is not open for acceptance");
        p.setDriver(driver);
        p.setStatus(PickupStatus.ASSIGNED);
        repo.save(p); // @Version: a second driver accepting at the same time fails here
        publishStatus(p);
        return p;
    }

    public Pickup markCollected(Long id, String driver) {
        Pickup p = repo.findById(id).orElseThrow(() -> new IllegalArgumentException("Pickup not found"));
        if (p.getStatus() != PickupStatus.ASSIGNED || !driver.equals(p.getDriver())) {
            throw new IllegalStateException("Pickup is not assigned to you");
        }
        p.setStatus(PickupStatus.COLLECTED);
        repo.save(p);
        publishStatus(p);
        return p;
    }

    private void publishStatus(Pickup p) {
        try {
            rabbit.convertAndSend(RabbitConfig.EXCHANGE, "pickup.status.changed",
                    new PickupStatusChanged(p.getRequestId(), p.getStatus().name()));
        } catch (AmqpException e) {
            log.warn("Could not publish status for request {}: {}", p.getRequestId(), e.getMessage());
        }
    }
}
