package com.portfolio.shipment;

import java.util.UUID;

record ShipmentEvent(UUID id, UUID shipmentId, Status status) {
    enum Status { CREATED, IN_TRANSIT, DELIVERED }
}
