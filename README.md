# Shipment Tracking

Two local Spring Boot processes share a codebase and run with different profiles. The API accepts status updates. The worker consumes Kafka events and records one notification per event ID in its own database. The demo persists notifications for inspection.

```sh
docker compose up -d
mvn spring-boot:run -Dspring-boot.run.profiles=api
```

In another terminal, start the worker with `mvn spring-boot:run -Dspring-boot.run.profiles=worker`.

```sh
curl -s -X POST http://localhost:8080/api/shipments
curl -s -X PUT http://localhost:8080/api/shipments/SHIPMENT_ID/status \
  -H 'Content-Type: application/json' -d '{"status":"IN_TRANSIT"}'
docker compose exec -T notifications psql -U shipments -d notifications -c 'TABLE shipment_notification'
```

The status progresses from CREATED to IN_TRANSIT to DELIVERED. The API writes a state change and outbox record in one transaction. Run one API instance for this local demo. The scheduled publisher sends in outbox order, keys events by shipment ID and marks a record sent after broker acknowledgement. The worker's database primary key de-duplicates delivery. Run `mvn test` for database-level tests of both components. These tests run without a broker.

The producer-consumer flow was studied in [Programming Techie’s Spring Boot 3 Microservices Course](https://github.com/SaiUpadhyayula/spring-boot-3-microservices-course). The shipment lifecycle and outbox are implemented for this project.

## Copyright

© 2026 Oussama EL ISMAILI. This notice applies to the original source code and documentation in this repository.
