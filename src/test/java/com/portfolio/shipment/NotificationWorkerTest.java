package com.portfolio.shipment;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:notifications;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password=", "shipment.listener.enabled=false"})
@ActiveProfiles("worker")
class NotificationWorkerTest {
    @Autowired NotificationWorker worker;
    @Autowired JdbcClient jdbc;
    @Autowired ObjectMapper json;

    @Test
    void recordsAReplayedEventOnce() throws Exception {
        var id = UUID.randomUUID();
        String message = json.writeValueAsString(new ShipmentEvent(id, UUID.randomUUID(), ShipmentEvent.Status.DELIVERED));
        worker.handle(message);
        worker.handle(message);
        assertThat(jdbc.sql("SELECT COUNT(*) FROM shipment_notification WHERE event_id = :id")
                .param("id", id).query(Long.class).single()).isEqualTo(1L);
    }
}
