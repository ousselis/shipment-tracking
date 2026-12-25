package com.portfolio.shipment;

import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@Profile("api")
@ConditionalOnProperty(name = "shipment.publisher.enabled", havingValue = "true", matchIfMissing = true)
class OutboxPublisher {
    private static final Logger logger = LoggerFactory.getLogger(OutboxPublisher.class);

    private final JdbcClient jdbc;
    private final KafkaTemplate<String, String> kafka;
    private final ObjectMapper json;

    OutboxPublisher(JdbcClient jdbc, KafkaTemplate<String, String> kafka, ObjectMapper json) {
        this.jdbc = jdbc;
        this.kafka = kafka;
        this.json = json;
    }

    @Scheduled(fixedDelay = 2000)
    void publish() {
        var events = jdbc.sql("""
                SELECT id, shipment_id, status FROM shipment_outbox
                WHERE sent = FALSE ORDER BY sequence_number LIMIT 30
                """)
                .query((row, index) -> new ShipmentEvent(row.getObject("id", UUID.class),
                        row.getObject("shipment_id", UUID.class),
                        ShipmentEvent.Status.valueOf(row.getString("status")))).list();
        for (ShipmentEvent event : events) {
            try {
                kafka.send("shipment-status", event.shipmentId().toString(), json.writeValueAsString(event))
                        .get(5, TimeUnit.SECONDS);
                jdbc.sql("UPDATE shipment_outbox SET sent = TRUE WHERE id = :id").param("id", event.id()).update();
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                return;
            } catch (ExecutionException | TimeoutException | JsonProcessingException | org.apache.kafka.common.KafkaException exception) {
                logger.warn("Shipment event {} remains pending", event.id(), exception);
                return;
            }
        }
    }
}
