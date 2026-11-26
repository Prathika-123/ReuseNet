package com.reusenet.facility;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/facilities")
public class FacilityController {

    public record CreateFacilityRequest(@NotBlank String name, double latitude, double longitude,
                                        @Positive double capacityKg, @NotNull Set<WasteType> acceptedTypes) {}

    public record ReserveRequest(@NotBlank String requestId, @NotNull WasteType wasteType,
                                 @Positive double quantityKg) {}

    public record ReserveResponse(Long reservationId, Long facilityId, double reservedKg, double remainingKg) {}

    private final FacilityRepository repo;
    private final FacilityService service;

    public FacilityController(FacilityRepository repo, FacilityService service) {
        this.repo = repo;
        this.service = service;
    }

    @GetMapping
    public List<Facility> all() {
        return repo.findAll();
    }

    /** Synchronous call target for Collection Service. */
    @GetMapping("/available")
    public List<Facility> available(@RequestParam WasteType wasteType, @RequestParam double quantityKg) {
        return repo.findAvailable(wasteType, quantityKg);
    }

    @GetMapping("/{id}")
    public Facility one(@PathVariable Long id) {
        return repo.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Facility create(@RequestHeader(value = "X-User-Role", required = false) String role,
                           @Valid @RequestBody CreateFacilityRequest req) {
        requireRole(role, "ADMIN", "FACILITY");
        Facility f = new Facility();
        f.setName(req.name());
        f.setLatitude(req.latitude());
        f.setLongitude(req.longitude());
        f.setCapacityKg(req.capacityKg());
        f.setAcceptedTypes(req.acceptedTypes());
        return repo.save(f);
    }

    @PutMapping("/{id}/operational")
    public Facility setOperational(@RequestHeader(value = "X-User-Role", required = false) String role,
                                   @PathVariable Long id, @RequestParam boolean value) {
        requireRole(role, "ADMIN", "FACILITY");
        Facility f = one(id);
        f.setOperational(value);
        return repo.save(f);
    }

    @PostMapping("/{id}/reserve")
    public ReserveResponse reserve(@PathVariable Long id, @Valid @RequestBody ReserveRequest req) {
        Reservation r = service.reserve(id, req.requestId(), req.wasteType(), req.quantityKg());
        Facility f = one(id);
        return new ReserveResponse(r.getId(), id, r.getQuantityKg(), f.getFreeKg());
    }

    @DeleteMapping("/reservations/{requestId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void release(@PathVariable String requestId) {
        service.release(requestId);
    }

    private void requireRole(String role, String... allowed) {
        if (role == null || !Set.of(allowed).contains(role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Role not permitted");
        }
    }
}
