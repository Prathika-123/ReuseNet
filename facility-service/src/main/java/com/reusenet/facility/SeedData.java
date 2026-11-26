package com.reusenet.facility;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import java.util.Set;

/** Demo data so the service is usable immediately. Illustrative locations around Bengaluru. */
@Component
public class SeedData implements CommandLineRunner {
    private final FacilityRepository repo;

    public SeedData(FacilityRepository repo) { this.repo = repo; }

    @Override
    public void run(String... args) {
        if (repo.count() > 0) return;
        repo.save(make("GreenCycle Centre", 12.9716, 77.5946, 200, WasteType.PLASTIC, WasteType.PAPER, WasteType.GLASS));
        repo.save(make("EcoWaste Centre", 12.9352, 77.6245, 20, WasteType.PLASTIC, WasteType.METAL));
        repo.save(make("ReNew Centre", 13.0358, 77.5970, 300, WasteType.PLASTIC, WasteType.ORGANIC, WasteType.E_WASTE));
    }

    private Facility make(String name, double lat, double lon, double cap, WasteType... types) {
        Facility f = new Facility();
        f.setName(name);
        f.setLatitude(lat);
        f.setLongitude(lon);
        f.setCapacityKg(cap);
        f.setAcceptedTypes(Set.of(types));
        return f;
    }
}
