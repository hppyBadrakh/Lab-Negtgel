-- Shipment Management bounded context - private schema (database-per-context, ADR-0002).
-- Portable SQL: runs on PostgreSQL 16 (production) and H2 (local dev / tests).

CREATE TABLE shipment (
    id                       UUID          NOT NULL PRIMARY KEY,
    version                  BIGINT        NOT NULL,
    tracking_number          VARCHAR(13)   NOT NULL,
    status                   VARCHAR(32)   NOT NULL,
    service_level            VARCHAR(16)   NOT NULL,
    sender_street            VARCHAR(120)  NOT NULL,
    sender_city              VARCHAR(80)   NOT NULL,
    sender_postal_code       VARCHAR(10)   NOT NULL,
    sender_country           VARCHAR(2)    NOT NULL,
    recipient_street         VARCHAR(120)  NOT NULL,
    recipient_city           VARCHAR(80)   NOT NULL,
    recipient_postal_code    VARCHAR(10)   NOT NULL,
    recipient_country        VARCHAR(2)    NOT NULL,
    booked_price_amount      NUMERIC(14,2),
    booked_price_currency    VARCHAR(3),
    carrier_code             VARCHAR(32),
    carrier_reference        VARCHAR(64),
    carrier_status           VARCHAR(32),
    carrier_message          VARCHAR(255),
    failed_delivery_attempts INTEGER       NOT NULL,
    cancellation_reason      VARCHAR(255),
    created_at               TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_shipment_tracking_number UNIQUE (tracking_number)
);

CREATE TABLE shipment_parcel (
    shipment_id  UUID           NOT NULL,
    line_no      INTEGER        NOT NULL,
    parcel_id    UUID           NOT NULL,
    weight_kg    NUMERIC(10,3)  NOT NULL,
    length_cm    INTEGER        NOT NULL,
    width_cm     INTEGER        NOT NULL,
    height_cm    INTEGER        NOT NULL,
    description  VARCHAR(200),
    CONSTRAINT pk_shipment_parcel PRIMARY KEY (shipment_id, line_no),
    CONSTRAINT fk_parcel_shipment FOREIGN KEY (shipment_id) REFERENCES shipment (id) ON DELETE CASCADE
);

CREATE TABLE shipment_tracking_event (
    shipment_id  UUID          NOT NULL,
    line_no      INTEGER       NOT NULL,
    scan_type    VARCHAR(32)   NOT NULL,
    location     VARCHAR(120)  NOT NULL,
    occurred_at  TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    CONSTRAINT pk_shipment_tracking_event PRIMARY KEY (shipment_id, line_no),
    CONSTRAINT fk_tracking_shipment FOREIGN KEY (shipment_id) REFERENCES shipment (id) ON DELETE CASCADE
);

CREATE INDEX ix_shipment_status ON shipment (status);
