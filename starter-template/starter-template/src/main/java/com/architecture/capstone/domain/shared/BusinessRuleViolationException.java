package com.architecture.capstone.domain.shared;

/** A business rule (e.g. "a shipment holds at most 20 parcels") would be broken by the requested command. */
public class BusinessRuleViolationException extends DomainException {
    public BusinessRuleViolationException(String message) {
        super(message);
    }
}
