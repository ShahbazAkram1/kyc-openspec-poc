package com.example.kyc.dto;

import com.example.kyc.domain.DocumentType;
import com.example.kyc.domain.KycStatus;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDate;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record KycRequestResponse(
        Long id,
        String fullName,
        String email,
        String phone,
        String address,
        LocalDate dateOfBirth,
        DocumentType documentType,
        String documentNumber,
        KycStatus status,
        String rejectionReason
) {
}
