package com.portfolio.shipment;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class ShipmentApplication {
    public static void main(String[] args) {
        SpringApplication.run(ShipmentApplication.class, args);
    }

    @Bean
    @Profile("api")
    @org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(
            name = "shipment.publisher.enabled", havingValue = "true", matchIfMissing = true)
    NewTopic shipmentTopic() {
        return TopicBuilder.name("shipment-status").partitions(3).replicas(1).build();
    }
}
