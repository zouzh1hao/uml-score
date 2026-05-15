package com.example.demo.controller;

import com.example.demo.entity.ModelCapability;
import com.example.demo.service.ModelCapabilityService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/models")
public class ModelCapabilityController {

    private final ModelCapabilityService modelCapabilityService;

    public ModelCapabilityController(ModelCapabilityService modelCapabilityService) {
        this.modelCapabilityService = modelCapabilityService;
    }

    @GetMapping("/capability")
    public ResponseEntity<List<ModelCapability>> getModelCapabilities() {
        return ResponseEntity.ok(modelCapabilityService.getAllCapabilities());
    }
}
