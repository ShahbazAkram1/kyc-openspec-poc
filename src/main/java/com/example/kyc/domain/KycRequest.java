package com.example.kyc.domain;

import java.time.LocalDate;

public class KycRequest {

    private Long id;
    private String fullName;
    private String email;
    private String phone;
    private String address;
    private LocalDate dateOfBirth;
    private DocumentType documentType;
    private String documentNumber;
    private KycStatus status;
    private String rejectionReason;

    public KycRequest() {
    }

    public KycRequest(
            String fullName,
            String email,
            String phone,
            String address,
            LocalDate dateOfBirth,
            DocumentType documentType,
            String documentNumber
    ) {
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.address = address;
        this.dateOfBirth = dateOfBirth;
        this.documentType = documentType;
        this.documentNumber = documentNumber;
        this.status = KycStatus.PENDING;
    }

    public KycRequest(KycRequest source) {
        this.id = source.id;
        this.fullName = source.fullName;
        this.email = source.email;
        this.phone = source.phone;
        this.address = source.address;
        this.dateOfBirth = source.dateOfBirth;
        this.documentType = source.documentType;
        this.documentNumber = source.documentNumber;
        this.status = source.status;
        this.rejectionReason = source.rejectionReason;
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public String getAddress() {
        return address;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public DocumentType getDocumentType() {
        return documentType;
    }

    public String getDocumentNumber() {
        return documentNumber;
    }

    public KycStatus getStatus() {
        return status;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public void assignId(Long id) {
        if (this.id != null) {
            throw new IllegalStateException("KYC request ID is already assigned");
        }
        this.id = id;
    }

    public void approve() {
        status = KycStatus.APPROVED;
        rejectionReason = null;
    }

    public void reject(String reason) {
        status = KycStatus.REJECTED;
        rejectionReason = reason;
    }
}
