package com.reusenet.waste;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
public class WasteRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String requester;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private WasteType wasteType;

    private double quantityKg;
    private String address;
    private double latitude;
    private double longitude;

    @Enumerated(EnumType.STRING)
    private RequestStatus status = RequestStatus.CREATED;

    /** False until the event has reached the broker. A scheduler retries unpublished rows. */
    private boolean published = false;

    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public String getRequester() { return requester; }
    public void setRequester(String requester) { this.requester = requester; }
    public WasteType getWasteType() { return wasteType; }
    public void setWasteType(WasteType wasteType) { this.wasteType = wasteType; }
    public double getQuantityKg() { return quantityKg; }
    public void setQuantityKg(double quantityKg) { this.quantityKg = quantityKg; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }
    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }
    public RequestStatus getStatus() { return status; }
    public void setStatus(RequestStatus status) { this.status = status; }
    public boolean isPublished() { return published; }
    public void setPublished(boolean published) { this.published = published; }
    public Instant getCreatedAt() { return createdAt; }
}
