package com.reusenet.waste;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/waste/requests")
public class WasteController {

    public record CreateRequest(@NotNull WasteType wasteType, @Positive double quantityKg,
                                @NotBlank String address, double latitude, double longitude) {}

    private final WasteRequestRepository repo;
    private final WasteService service;

    public WasteController(WasteRequestRepository repo, WasteService service) {
        this.repo = repo;
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public WasteRequest create(@RequestHeader(value = "X-User-Name", required = false) String user,
                               @RequestHeader(value = "X-User-Role", required = false) String role,
                               @Valid @RequestBody CreateRequest req) {
        if (user == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        if (!"CITIZEN".equals(role)) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only citizens can request pickups");
        WasteRequest r = new WasteRequest();
        r.setRequester(user);
        r.setWasteType(req.wasteType());
        r.setQuantityKg(req.quantityKg());
        r.setAddress(req.address());
        r.setLatitude(req.latitude());
        r.setLongitude(req.longitude());
        return service.create(r);
    }

    /** Citizens see their own requests; admins see everything. */
    @GetMapping
    public List<WasteRequest> list(@RequestHeader(value = "X-User-Name", required = false) String user,
                                   @RequestHeader(value = "X-User-Role", required = false) String role) {
        if (user == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        return "ADMIN".equals(role) ? repo.findAll() : repo.findByRequesterOrderByIdDesc(user);
    }

    @GetMapping("/{id}")
    public WasteRequest one(@PathVariable Long id,
                            @RequestHeader(value = "X-User-Name", required = false) String user,
                            @RequestHeader(value = "X-User-Role", required = false) String role) {
        WasteRequest r = repo.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!"ADMIN".equals(role) && !r.getRequester().equals(user)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return r;
    }
}
