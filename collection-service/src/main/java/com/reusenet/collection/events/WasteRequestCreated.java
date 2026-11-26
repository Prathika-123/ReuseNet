package com.reusenet.collection.events;

/** Consumed from routing key "waste.request.created" (published by Waste Service). */
public record WasteRequestCreated(Long requestId, String requester, String wasteType,
                                  double quantityKg, String address,
                                  double latitude, double longitude) {}
