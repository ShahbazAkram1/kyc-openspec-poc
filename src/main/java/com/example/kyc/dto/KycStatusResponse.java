package com.example.kyc.dto;

import com.example.kyc.domain.KycStatus;

public record KycStatusResponse(Long id, KycStatus status) {
}
