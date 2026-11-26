package com.reusenet.collection;

import org.springframework.http.HttpStatus;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/collections/pickups")
public class CollectionController {

    private final PickupRepository repo;
    private final CollectionService service;

    public CollectionController(PickupRepository repo, CollectionService service) {
        this.repo = repo;
        this.service = service;
    }

    /** Drivers see open (ALLOCATED) pickups and their own. Admins see all. */
    @GetMapping
    public List<Pickup> list(@RequestHeader(value = "X-User-Name", required = false) String user,
                             @RequestHeader(value = "X-User-Role", required = false) String role) {
        if ("ADMIN".equals(role)) return repo.findAll();
        if ("DRIVER".equals(role)) return repo.findByStatusOrDriver(PickupStatus.ALLOCATED, user);
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Drivers and admins only");
    }

    @PutMapping("/{id}/accept")
    public Pickup accept(@PathVariable Long id,
                         @RequestHeader(value = "X-User-Name", required = false) String user,
                         @RequestHeader(value = "X-User-Role", required = false) String role) {
        requireDriver(role);
        try {
            return service.accept(id, user);
        } catch (ObjectOptimisticLockingFailureException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Another driver accepted this pickup");
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, e.getMessage());
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage());
        }
    }

    @PutMapping("/{id}/collected")
    public Pickup collected(@PathVariable Long id,
                            @RequestHeader(value = "X-User-Name", required = false) String user,
                            @RequestHeader(value = "X-User-Role", required = false) String role) {
        requireDriver(role);
        try {
            return service.markCollected(id, user);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, e.getMessage());
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage());
        }
    }

    private void requireDriver(String role) {
        if (!"DRIVER".equals(role)) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Drivers only");
    }
}
