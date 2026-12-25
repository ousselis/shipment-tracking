CREATE TABLE shipment_notification (
    event_id UUID PRIMARY KEY,
    shipment_id UUID NOT NULL,
    status VARCHAR(16) NOT NULL
);
