package com.reusenet.facility;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = "requestId"))
public class Reservation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Waste request id from the caller. Unique, so retries are idempotent. */
    @Column(nullable = false)
    private String requestId;

    private Long facilityId;
    private double quantityKg;
    private Instant createdAt = Instant.now();

    public Reservation() {}
    public Reservation(String requestId, Long facilityId, double quantityKg) {
        this.requestId = requestId;
        this.facilityId = facilityId;
        this.quantityKg = quantityKg;
    }

    public Long getId() { return id; }
    public String getRequestId() { return requestId; }
    public Long getFacilityId() { return facilityId; }
    public double getQuantityKg() { return quantityKg; }
    public Instant getCreatedAt() { return createdAt; }
}
