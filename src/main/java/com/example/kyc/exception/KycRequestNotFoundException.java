package com.example.kyc.exception;

public class KycRequestNotFoundException extends RuntimeException {

    public KycRequestNotFoundException(Long id) {
        super("KYC request not found: " + id);
    }
}
