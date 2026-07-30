package com.example.kyc.controller;

import com.example.kyc.dto.KycRequestResponse;
import com.example.kyc.dto.RejectKycRequest;
import com.example.kyc.service.KycRequestService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/kyc-requests")
public class AdminKycController {

    private final KycRequestService service;

    public AdminKycController(KycRequestService service) {
        this.service = service;
    }

    @GetMapping
    public List<KycRequestResponse> getAll() {
        return service.getAll();
    }

    @PostMapping("/{id}/approve")
    public KycRequestResponse approve(@PathVariable Long id) {
        return service.approve(id);
    }

    @PostMapping("/{id}/reject")
    public KycRequestResponse reject(
            @PathVariable Long id,
            @RequestBody(required = false) RejectKycRequest request
    ) {
        return service.reject(id, request == null ? null : request.rejectionReason());
    }
}
