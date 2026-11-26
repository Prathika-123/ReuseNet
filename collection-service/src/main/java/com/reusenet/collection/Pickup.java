package com.reusenet.collection;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = "requestId"))
public class Pickup {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Id of the waste request (owned by Waste Service). Unique, which makes the consumer idempotent. */
    @Column(nullable = false)
    private Long requestId;

    private String requester;
    private String wasteType;
    private double quantityKg;
    private String address;
    private double latitude;
    private double longitude;

    @Enumerated(EnumType.STRING)
    private PickupStatus status = PickupStatus.PENDING;

    private Long facilityId;
    private String facilityName;
    private String driver;
    private Instant createdAt = Instant.now();

    /** Stops two drivers from accepting the same pickup at the same moment. */
    @Version
    private Long version;

    public Long getId() { return id; }
    public Long getRequestId() { return requestId; }
    public void setRequestId(Long requestId) { this.requestId = requestId; }
    public String getRequester() { return requester; }
    public void setRequester(String requester) { this.requester = requester; }
    public String getWasteType() { return wasteType; }
    public void setWasteType(String wasteType) { this.wasteType = wasteType; }
    public double getQuantityKg() { return quantityKg; }
    public void setQuantityKg(double quantityKg) { this.quantityKg = quantityKg; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }
    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }
    public PickupStatus getStatus() { return status; }
    public void setStatus(PickupStatus status) { this.status = status; }
    public Long getFacilityId() { return facilityId; }
    public void setFacilityId(Long facilityId) { this.facilityId = facilityId; }
    public String getFacilityName() { return facilityName; }
    public void setFacilityName(String facilityName) { this.facilityName = facilityName; }
    public String getDriver() { return driver; }
    public void setDriver(String driver) { this.driver = driver; }
    public Instant getCreatedAt() { return createdAt; }
    public Long getVersion() { return version; }
}
