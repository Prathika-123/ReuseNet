package com.reusenet.facility;

import jakarta.persistence.*;
import java.util.HashSet;
import java.util.Set;

@Entity
public class Facility {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    private double latitude;
    private double longitude;

    private double capacityKg;
    private double usedKg;
    private boolean operational = true;

    @ElementCollection(fetch = FetchType.EAGER)
    @Enumerated(EnumType.STRING)
    private Set<WasteType> acceptedTypes = new HashSet<>();

    /** Optimistic locking: two concurrent reservations cannot both win the last capacity. */
    @Version
    private Long version;

    public double getFreeKg() { return capacityKg - usedKg; }

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }
    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }
    public double getCapacityKg() { return capacityKg; }
    public void setCapacityKg(double capacityKg) { this.capacityKg = capacityKg; }
    public double getUsedKg() { return usedKg; }
    public void setUsedKg(double usedKg) { this.usedKg = usedKg; }
    public boolean isOperational() { return operational; }
    public void setOperational(boolean operational) { this.operational = operational; }
    public Set<WasteType> getAcceptedTypes() { return acceptedTypes; }
    public void setAcceptedTypes(Set<WasteType> acceptedTypes) { this.acceptedTypes = acceptedTypes; }
    public Long getVersion() { return version; }
}
