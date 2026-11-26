package com.reusenet.waste.events;

/** Published to exchange "reusenet.events" with routing key "waste.request.created". */
public record WasteRequestCreated(Long requestId, String requester, String wasteType,
                                  double quantityKg, String address,
                                  double latitude, double longitude) {}
