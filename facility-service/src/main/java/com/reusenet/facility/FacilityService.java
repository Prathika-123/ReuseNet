package com.reusenet.facility;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

@Service
public class FacilityService {

    private static final int MAX_ATTEMPTS = 5;

    private final FacilityRepository facilities;
    private final ReservationRepository reservations;
    private final TransactionTemplate tx;

    public FacilityService(FacilityRepository facilities, ReservationRepository reservations,
                           PlatformTransactionManager txManager) {
        this.facilities = facilities;
        this.reservations = reservations;
        this.tx = new TransactionTemplate(txManager);
    }

    /** Atomic + idempotent capacity reservation, retried on optimistic-lock conflicts. */
    public Reservation reserve(Long facilityId, String requestId, WasteType type, double qty) {
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                return tx.execute(status -> doReserve(facilityId, requestId, type, qty));
            } catch (ObjectOptimisticLockingFailureException | DataIntegrityViolationException e) {
                // another transaction won the race: loop and re-read fresh state
            }
        }
        throw new ResponseStatusException(HttpStatus.CONFLICT, "Facility is busy, please retry");
    }

    private Reservation doReserve(Long facilityId, String requestId, WasteType type, double qty) {
        var existing = reservations.findByRequestId(requestId);
        if (existing.isPresent()) {
            return existing.get(); // idempotent: same request, same result
        }
        Facility f = facilities.findById(facilityId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Facility not found"));
        if (!f.isOperational()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Facility is not operational");
        }
        if (!f.getAcceptedTypes().contains(type)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Facility does not accept " + type);
        }
        if (f.getFreeKg() < qty) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Insufficient capacity");
        }
        f.setUsedKg(f.getUsedKg() + qty);
        facilities.save(f);
        return reservations.save(new Reservation(requestId, facilityId, qty));
    }

    /** Compensating action for the saga: give the capacity back. */
    public void release(String requestId) {
        tx.executeWithoutResult(status -> {
            reservations.findByRequestId(requestId).ifPresent(r -> {
                Facility f = facilities.findById(r.getFacilityId()).orElseThrow();
                f.setUsedKg(Math.max(0, f.getUsedKg() - r.getQuantityKg()));
                facilities.save(f);
                reservations.delete(r);
            });
        });
    }
}
