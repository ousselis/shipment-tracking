package com.portfolio.shipment;

import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@Profile("api")
@RequestMapping("/api/shipments")
class ShipmentController {
    private final ShipmentService service;

    ShipmentController(ShipmentService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ShipmentService.Shipment create() {
        return service.create();
    }

    @PutMapping("/{id}/status")
    ShipmentService.Shipment advance(@PathVariable UUID id, @Valid @RequestBody StatusChange request) {
        return service.advance(id, request.status());
    }

    record StatusChange(@NotNull ShipmentEvent.Status status) {}
}
