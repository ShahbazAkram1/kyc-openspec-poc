package com.example.kyc.controller;

import com.example.kyc.dto.CreateKycRequest;
import com.example.kyc.dto.KycRequestResponse;
import com.example.kyc.dto.KycStatusResponse;
import com.example.kyc.service.KycRequestService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/kyc-requests")
public class CustomerKycController {

    private final KycRequestService service;

    public CustomerKycController(KycRequestService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public KycRequestResponse create(@Valid @RequestBody CreateKycRequest request) {
        return service.create(request);
    }

    @GetMapping("/{id}")
    public KycRequestResponse getById(@PathVariable Long id) {
        return service.getById(id);
    }

    @GetMapping("/{id}/status")
    public KycStatusResponse getStatus(@PathVariable Long id) {
        return service.getStatus(id);
    }
}
