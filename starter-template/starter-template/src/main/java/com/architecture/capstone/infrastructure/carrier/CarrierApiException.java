package com.architecture.capstone.infrastructure.carrier;

/** Technical failure talking to the external carrier (timeout, 5xx, connection refused). Counted by the breaker. */
public class CarrierApiException extends RuntimeException {
    public CarrierApiException(String message) {
        super(message);
    }
}
