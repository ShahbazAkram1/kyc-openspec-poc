package com.example.kyc.service;

import com.example.kyc.domain.KycStatus;
import com.example.kyc.domain.KycRequest;
import com.example.kyc.dto.CreateKycRequest;
import com.example.kyc.dto.KycRequestResponse;
import com.example.kyc.dto.KycStatusResponse;
import com.example.kyc.exception.InvalidStatusTransitionException;
import com.example.kyc.exception.KycRequestNotFoundException;
import com.example.kyc.repository.JsonKycRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class KycRequestService {

    private final JsonKycRepository repository;

    public KycRequestService(JsonKycRepository repository) {
        this.repository = repository;
    }

    public KycRequestResponse create(CreateKycRequest request) {
        KycRequest entity = new KycRequest(
                request.fullName(),
                request.email(),
                request.phone(),
                request.address(),
                request.dateOfBirth(),
                request.documentType(),
                request.documentNumber()
        );
        return toResponse(repository.create(entity));
    }

    public KycRequestResponse getById(Long id) {
        return toResponse(findById(id));
    }

    public KycStatusResponse getStatus(Long id) {
        KycRequest entity = findById(id);
        return new KycStatusResponse(entity.getId(), entity.getStatus());
    }

    public List<KycRequestResponse> getAll() {
        return repository.findAllByIdDescending().stream()
                .map(this::toResponse)
                .toList();
    }

    public KycRequestResponse approve(Long id) {
        KycRequest entity = findById(id);
        requirePending(entity, KycStatus.APPROVED);
        entity.approve();
        return toResponse(repository.update(entity));
    }

    public KycRequestResponse reject(Long id, String rejectionReason) {
        KycRequest entity = findById(id);
        requirePending(entity, KycStatus.REJECTED);
        entity.reject(normalizeReason(rejectionReason));
        return toResponse(repository.update(entity));
    }

    private KycRequest findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new KycRequestNotFoundException(id));
    }

    private void requirePending(KycRequest entity, KycStatus targetStatus) {
        if (entity.getStatus() != KycStatus.PENDING) {
            throw new InvalidStatusTransitionException(entity.getStatus(), targetStatus);
        }
    }

    private String normalizeReason(String reason) {
        if (reason == null || reason.isBlank()) {
            return null;
        }
        return reason;
    }

    private KycRequestResponse toResponse(KycRequest entity) {
        return new KycRequestResponse(
                entity.getId(),
                entity.getFullName(),
                entity.getEmail(),
                entity.getPhone(),
                entity.getAddress(),
                entity.getDateOfBirth(),
                entity.getDocumentType(),
                entity.getDocumentNumber(),
                entity.getStatus(),
                entity.getRejectionReason()
        );
    }
}
