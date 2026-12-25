package com.portfolio.shipment;

import java.util.UUID;

import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import static com.portfolio.shipment.ShipmentEvent.Status;

@Service
@Profile("api")
class ShipmentService {
    private final JdbcClient jdbc;

    ShipmentService(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional
    public Shipment create() {
        UUID id = UUID.randomUUID();
        jdbc.sql("INSERT INTO shipment (id, status) VALUES (:id, 'CREATED')").param("id", id).update();
        addEvent(id, Status.CREATED);
        return new Shipment(id, Status.CREATED);
    }

    @Transactional
    public Shipment advance(UUID id, Status next) {
        var current = jdbc.sql("SELECT status FROM shipment WHERE id = :id FOR UPDATE")
                .param("id", id).query(String.class).optional()
                .map(Status::valueOf)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown shipment"));
        if (current == next) {
            return new Shipment(id, current);
        }
        if (next.ordinal() != current.ordinal() + 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Invalid shipment transition");
        }
        jdbc.sql("UPDATE shipment SET status = :status WHERE id = :id")
                .param("id", id).param("status", next.name()).update();
        addEvent(id, next);
        return new Shipment(id, next);
    }

    private void addEvent(UUID shipment, Status status) {
        jdbc.sql("INSERT INTO shipment_outbox (id, shipment_id, status) VALUES (:id, :shipment, :status)")
                .param("id", UUID.randomUUID()).param("shipment", shipment).param("status", status.name()).update();
    }

    record Shipment(UUID id, Status status) {}
}
