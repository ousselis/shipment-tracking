package com.portfolio.shipment;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@Profile("worker")
class NotificationWorker {
    private final ObjectMapper json;
    private final JdbcClient jdbc;

    NotificationWorker(ObjectMapper json, JdbcClient jdbc) {
        this.json = json;
        this.jdbc = jdbc;
    }

    @KafkaListener(topics = "shipment-status", groupId = "shipment-notifications",
            autoStartup = "${shipment.listener.enabled:true}")
    void handle(String message) throws JsonProcessingException {
        ShipmentEvent event = json.readValue(message, ShipmentEvent.class);
        try {
            jdbc.sql("""
                    INSERT INTO shipment_notification (event_id, shipment_id, status)
                    VALUES (:id, :shipment, :status)
                    """)
                    .param("id", event.id()).param("shipment", event.shipmentId())
                    .param("status", event.status().name()).update();
        } catch (DuplicateKeyException alreadyRecorded) {
            // The original insert committed before the broker delivered this event again.
        }
    }
}
