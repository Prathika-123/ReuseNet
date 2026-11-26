package com.reusenet.collection;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

/** SYNCHRONOUS REST calls to Facility Service. Timeouts + circuit breaker keep a dead facility service from hurting us. */
@Component
public class FacilityClient {

    private final RestClient rest;

    public FacilityClient(@Value("${facility.url}") String baseUrl) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(2000);
        factory.setReadTimeout(3000);
        this.rest = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    @CircuitBreaker(name = "facility", fallbackMethod = "findFallback")
    public List<FacilityDto> findAvailable(String wasteType, double quantityKg) {
        return rest.get()
                .uri(u -> u.path("/api/facilities/available")
                        .queryParam("wasteType", wasteType)
                        .queryParam("quantityKg", quantityKg).build())
                .retrieve()
                .body(new ParameterizedTypeReference<List<FacilityDto>>() {});
    }

    List<FacilityDto> findFallback(String wasteType, double quantityKg, Throwable t) {
        throw new FacilityUnavailableException(t);
    }

    /** true = reserved, false = facility said 409 (full / closed). A 409 is a business answer, not a failure. */
    @CircuitBreaker(name = "facility", fallbackMethod = "reserveFallback")
    public boolean reserve(Long facilityId, String requestId, String wasteType, double quantityKg) {
        try {
            rest.post().uri("/api/facilities/{id}/reserve", facilityId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("requestId", requestId, "wasteType", wasteType, "quantityKg", quantityKg))
                    .retrieve().toBodilessEntity();
            return true;
        } catch (HttpClientErrorException.Conflict e) {
            return false;
        }
    }

    boolean reserveFallback(Long facilityId, String requestId, String wasteType, double quantityKg, Throwable t) {
        throw new FacilityUnavailableException(t);
    }
}
