package com.example.kyc.service;

import com.example.kyc.domain.DocumentType;
import com.example.kyc.domain.KycRequest;
import com.example.kyc.domain.KycStatus;
import com.example.kyc.dto.CreateKycRequest;
import com.example.kyc.dto.KycRequestResponse;
import com.example.kyc.exception.InvalidStatusTransitionException;
import com.example.kyc.exception.KycRequestNotFoundException;
import com.example.kyc.repository.JsonKycRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class KycRequestServiceTest {

    private final JsonKycRepository repository = mock(JsonKycRepository.class);
    private final KycRequestService service = new KycRequestService(repository);

    @Test
    void createsEveryRequestAsPending() {
        CreateKycRequest request = new CreateKycRequest(
                "Synthetic Customer",
                "customer@example.test",
                "any non-blank phone",
                "Synthetic address",
                LocalDate.of(1990, 1, 1),
                DocumentType.PASSPORT,
                "any non-blank document"
        );
        when(repository.create(org.mockito.ArgumentMatchers.any(KycRequest.class)))
                .thenAnswer(invocation -> {
                    KycRequest entity = invocation.getArgument(0);
                    entity.assignId(1L);
                    return entity;
                });

        KycRequestResponse response = service.create(request);

        ArgumentCaptor<KycRequest> captor = ArgumentCaptor.forClass(KycRequest.class);
        verify(repository).create(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(KycStatus.PENDING);
        assertThat(captor.getValue().getRejectionReason()).isNull();
        assertThat(response.status()).isEqualTo(KycStatus.PENDING);
    }

    @Test
    void retrievesRequestAndCompactStatus() {
        KycRequest entity = pendingRequest("Synthetic Customer");
        when(repository.findById(7L)).thenReturn(Optional.of(entity));

        assertThat(service.getById(7L).fullName()).isEqualTo("Synthetic Customer");
        assertThat(service.getStatus(7L).status()).isEqualTo(KycStatus.PENDING);
    }

    @Test
    void listsInRepositoryProvidedOrder() {
        KycRequest newest = pendingRequest("Newest");
        KycRequest oldest = pendingRequest("Oldest");
        when(repository.findAllByIdDescending()).thenReturn(List.of(newest, oldest));

        assertThat(service.getAll()).extracting(KycRequestResponse::fullName)
                .containsExactly("Newest", "Oldest");
    }

    @Test
    void throwsForMissingRequest() {
        when(repository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(404L))
                .isInstanceOf(KycRequestNotFoundException.class);
    }

    @Test
    void approvesPendingRequest() {
        KycRequest entity = pendingRequest("Customer");
        when(repository.findById(1L)).thenReturn(Optional.of(entity));
        when(repository.update(entity)).thenReturn(entity);

        assertThat(service.approve(1L).status()).isEqualTo(KycStatus.APPROVED);
        assertThat(entity.getStatus()).isEqualTo(KycStatus.APPROVED);
    }

    @Test
    void rejectsPendingRequestWithReason() {
        KycRequest entity = pendingRequest("Customer");
        when(repository.findById(1L)).thenReturn(Optional.of(entity));
        when(repository.update(entity)).thenReturn(entity);

        KycRequestResponse response = service.reject(1L, "Synthetic reason");

        assertThat(response.status()).isEqualTo(KycStatus.REJECTED);
        assertThat(response.rejectionReason()).isEqualTo("Synthetic reason");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", " ", "   "})
    void rejectsPendingRequestWithoutStoringBlankReason(String reason) {
        KycRequest entity = pendingRequest("Customer");
        when(repository.findById(1L)).thenReturn(Optional.of(entity));
        when(repository.update(entity)).thenReturn(entity);

        assertThat(service.reject(1L, reason).rejectionReason()).isNull();
    }

    @ParameterizedTest
    @MethodSource("invalidTransitions")
    void rejectsEveryTransitionFromAFinalStatus(KycStatus current, KycStatus target) {
        KycRequest entity = pendingRequest("Customer");
        if (current == KycStatus.APPROVED) {
            entity.approve();
        } else {
            entity.reject("Reason");
        }
        when(repository.findById(1L)).thenReturn(Optional.of(entity));

        assertThatThrownBy(() -> {
            if (target == KycStatus.APPROVED) {
                service.approve(1L);
            } else {
                service.reject(1L, null);
            }
        }).isInstanceOf(InvalidStatusTransitionException.class);
        assertThat(entity.getStatus()).isEqualTo(current);
        verify(repository, never()).update(org.mockito.ArgumentMatchers.any());
    }

    private static Stream<org.junit.jupiter.params.provider.Arguments> invalidTransitions() {
        return Stream.of(
                org.junit.jupiter.params.provider.Arguments.of(KycStatus.APPROVED, KycStatus.APPROVED),
                org.junit.jupiter.params.provider.Arguments.of(KycStatus.APPROVED, KycStatus.REJECTED),
                org.junit.jupiter.params.provider.Arguments.of(KycStatus.REJECTED, KycStatus.REJECTED),
                org.junit.jupiter.params.provider.Arguments.of(KycStatus.REJECTED, KycStatus.APPROVED)
        );
    }

    private KycRequest pendingRequest(String name) {
        KycRequest request = new KycRequest(
                name,
                "customer@example.test",
                "phone",
                "Synthetic address",
                LocalDate.of(1990, 1, 1),
                DocumentType.CNIC,
                "document"
        );
        request.assignId(1L);
        return request;
    }
}
