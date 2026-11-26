package com.reusenet.collection;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record FacilityDto(Long id, String name, double latitude, double longitude,
                          double capacityKg, double usedKg) {}
