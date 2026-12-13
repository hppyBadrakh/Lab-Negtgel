package com.architecture.capstone.domain.shared;

/** The aggregate's lifecycle does not allow the requested command in its current state. */
public class InvalidStateTransitionException extends DomainException {
    public InvalidStateTransitionException(String message) {
        super(message);
    }
}
