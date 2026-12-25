package com.portfolio.shipment;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:shipments;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password=", "shipment.publisher.enabled=false"})
@ActiveProfiles("api")
class ShipmentApiTest {
    @Autowired ShipmentService shipments;
    @Autowired JdbcClient jdbc;

    @Test
    void validTransitionWritesExactlyOneEvent() {
        var id = shipments.create().id();
        assertThatThrownBy(() -> shipments.advance(id, ShipmentEvent.Status.DELIVERED))
                .isInstanceOf(ResponseStatusException.class);
        shipments.advance(id, ShipmentEvent.Status.IN_TRANSIT);
        shipments.advance(id, ShipmentEvent.Status.IN_TRANSIT);

        assertThat(jdbc.sql("SELECT status FROM shipment_outbox WHERE shipment_id = :id ORDER BY sequence_number")
                .param("id", id).query(String.class).list()).containsExactly("CREATED", "IN_TRANSIT");
    }
}
