package com.reusenet.collection.events;

/** Published with routing key "pickup.status.changed". */
public record PickupStatusChanged(Long requestId, String status) {}
