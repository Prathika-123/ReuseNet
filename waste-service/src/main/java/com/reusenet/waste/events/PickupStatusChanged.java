package com.reusenet.waste.events;

/** Consumed from routing key "pickup.status.changed" (published by Collection Service). */
public record PickupStatusChanged(Long requestId, String status) {}
