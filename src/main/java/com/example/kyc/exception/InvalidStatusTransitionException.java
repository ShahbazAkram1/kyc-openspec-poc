package com.example.kyc.exception;

import com.example.kyc.domain.KycStatus;

public class InvalidStatusTransitionException extends RuntimeException {

    public InvalidStatusTransitionException(KycStatus currentStatus, KycStatus targetStatus) {
        super("Cannot change KYC request status from " + currentStatus + " to " + targetStatus);
    }
}
