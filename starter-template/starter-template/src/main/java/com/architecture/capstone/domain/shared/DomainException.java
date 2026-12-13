package com.architecture.capstone.domain.shared;

/** Base class for violations of domain invariants. Mapped to HTTP 409 Conflict by the REST adapter. */
public abstract class DomainException extends RuntimeException {
    protected DomainException(String message) {
        super(message);
    }
}
