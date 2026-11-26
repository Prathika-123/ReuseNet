package com.reusenet.collection;

public class FacilityUnavailableException extends RuntimeException {
    public FacilityUnavailableException(Throwable cause) {
        super("Facility Service is unavailable", cause);
    }
}
