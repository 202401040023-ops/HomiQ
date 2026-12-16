package com.backend.servicecategory.controller;

import com.backend.provider.dto.AvailableProviderResponse;
import com.backend.servicecategory.dto.AvailableServiceResponse;
import com.backend.servicecategory.service.ServiceAvailabilityService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/service-availability")
public class ServiceAvailabilityController {

    private final ServiceAvailabilityService service;

    public ServiceAvailabilityController(
            ServiceAvailabilityService service) {
        this.service = service;
    }

    @GetMapping("/categories")
    public ResponseEntity<List<AvailableServiceResponse>> categories() {
        return ResponseEntity.ok(service.getAvailableServices());
    }

    @GetMapping("/categories/{id}/providers")
    public ResponseEntity<List<AvailableProviderResponse>> providers(
            @PathVariable Long id) {
        return ResponseEntity.ok(service.getAvailableProviders(id));
    }
}
