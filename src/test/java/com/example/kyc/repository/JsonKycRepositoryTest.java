package com.example.kyc.repository;

import com.example.kyc.domain.DocumentType;
import com.example.kyc.domain.KycRequest;
import com.example.kyc.domain.KycStatus;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JsonKycRepositoryTest {

    private static final TypeReference<List<KycRequest>> RECORD_LIST_TYPE = new TypeReference<>() {
    };

    @TempDir
    Path temporaryDirectory;

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @Test
    void createsMissingParentDirectoryAndFile() {
        Path storageFile = temporaryDirectory.resolve("nested/data/kyc-requests.json");

        JsonKycRepository repository = repository(storageFile);

        assertThat(storageFile).isRegularFile();
        assertThat(repository.findAllByIdDescending()).isEmpty();
    }

    @Test
    void treatsZeroLengthFileAsEmpty() throws Exception {
        Path storageFile = temporaryDirectory.resolve("empty.json");
        Files.createFile(storageFile);

        assertThat(repository(storageFile).findAllByIdDescending()).isEmpty();
    }

    @Test
    void treatsWhitespaceOnlyFileAsEmpty() throws Exception {
        Path storageFile = temporaryDirectory.resolve("whitespace.json");
        Files.writeString(storageFile, "  \n\t ");

        assertThat(repository(storageFile).findAllByIdDescending()).isEmpty();
    }

    @Test
    void createsAndRetrievesCompleteRecordWithNumericIds() {
        JsonKycRepository repository = repository(temporaryDirectory.resolve("records.json"));

        KycRequest first = repository.create(request("First", DocumentType.CNIC, "CNIC-1"));
        KycRequest second = repository.create(request("Second", DocumentType.PASSPORT, "PASS-2"));

        assertThat(first.getId()).isEqualTo(1L);
        assertThat(second.getId()).isEqualTo(2L);
        assertThat(repository.findById(1L)).hasValueSatisfying(found -> {
            assertThat(found.getFullName()).isEqualTo("First");
            assertThat(found.getEmail()).isEqualTo("customer@example.test");
            assertThat(found.getPhone()).isEqualTo("phone value");
            assertThat(found.getAddress()).isEqualTo("Synthetic address");
            assertThat(found.getDateOfBirth()).isEqualTo(LocalDate.of(1990, 1, 1));
            assertThat(found.getDocumentType()).isEqualTo(DocumentType.CNIC);
            assertThat(found.getDocumentNumber()).isEqualTo("CNIC-1");
            assertThat(found.getStatus()).isEqualTo(KycStatus.PENDING);
            assertThat(found.getRejectionReason()).isNull();
        });
        assertThat(repository.findById(999L)).isEmpty();
    }

    @Test
    void returnsAllRequestsByDescendingNumericId() {
        JsonKycRepository repository = repository(temporaryDirectory.resolve("ordered.json"));
        KycRequest first = repository.create(request("First", DocumentType.CNIC, "A"));
        KycRequest second = repository.create(request("Second", DocumentType.PASSPORT, "B"));
        KycRequest third = repository.create(request("Third", DocumentType.CNIC, "C"));

        assertThat(repository.findAllByIdDescending())
                .extracting(KycRequest::getId)
                .containsExactly(third.getId(), second.getId(), first.getId());
    }

    @Test
    void persistsApprovalAndRejectionUpdates() {
        Path storageFile = temporaryDirectory.resolve("updates.json");
        JsonKycRepository repository = repository(storageFile);
        KycRequest approved = repository.create(request("Approved", DocumentType.CNIC, "A"));
        KycRequest rejected = repository.create(request("Rejected", DocumentType.PASSPORT, "B"));
        KycRequest rejectedWithoutReason = repository.create(request("No reason", DocumentType.CNIC, "C"));

        approved.approve();
        repository.update(approved);
        rejected.reject("Synthetic mismatch");
        repository.update(rejected);
        rejectedWithoutReason.reject(null);
        repository.update(rejectedWithoutReason);

        JsonKycRepository restarted = repository(storageFile);
        assertThat(restarted.findById(approved.getId()).orElseThrow().getStatus())
                .isEqualTo(KycStatus.APPROVED);
        assertThat(restarted.findById(rejected.getId()).orElseThrow())
                .satisfies(found -> {
                    assertThat(found.getStatus()).isEqualTo(KycStatus.REJECTED);
                    assertThat(found.getRejectionReason()).isEqualTo("Synthetic mismatch");
                });
        assertThat(restarted.findById(rejectedWithoutReason.getId()).orElseThrow())
                .satisfies(found -> {
                    assertThat(found.getStatus()).isEqualTo(KycStatus.REJECTED);
                    assertThat(found.getRejectionReason()).isNull();
                });
    }

    @Test
    void preservesRecordsAndContinuesIdsAcrossRestart() {
        Path storageFile = temporaryDirectory.resolve("restart.json");
        JsonKycRepository firstProcess = repository(storageFile);
        KycRequest stored = firstProcess.create(request("Before restart", DocumentType.CNIC, "A"));

        JsonKycRepository secondProcess = repository(storageFile);
        KycRequest afterRestart = secondProcess.create(request("After restart", DocumentType.PASSPORT, "B"));

        assertThat(secondProcess.findById(stored.getId())).isPresent();
        assertThat(afterRestart.getId()).isEqualTo(stored.getId() + 1);
        assertThat(secondProcess.findAllByIdDescending()).hasSize(2);
    }

    @Test
    void usesOneGreaterThanHighestStoredId() throws Exception {
        Path storageFile = temporaryDirectory.resolve("highest-id.json");
        KycRequest low = request("Low", DocumentType.CNIC, "A");
        low.assignId(2L);
        KycRequest high = request("High", DocumentType.PASSPORT, "B");
        high.assignId(7L);
        objectMapper.writeValue(storageFile.toFile(), List.of(low, high));

        KycRequest created = repository(storageFile).create(request("Next", DocumentType.CNIC, "C"));

        assertThat(created.getId()).isEqualTo(8L);
    }

    @Test
    void failsClearlyForMalformedNonEmptyJson() throws Exception {
        Path storageFile = temporaryDirectory.resolve("malformed.json");
        Files.writeString(storageFile, "{not-json");

        assertThatThrownBy(() -> repository(storageFile))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Failed to initialize KYC JSON storage")
                .hasMessageContaining(storageFile.toString());
    }

    @Test
    void serializesConcurrentCreatesWithoutLosingRecords() throws Exception {
        Path storageFile = temporaryDirectory.resolve("concurrent.json");
        JsonKycRepository repository = repository(storageFile);
        var executor = Executors.newFixedThreadPool(8);
        try {
            List<Callable<KycRequest>> creates = java.util.stream.IntStream.range(0, 40)
                    .mapToObj(index -> (Callable<KycRequest>) () ->
                            repository.create(request("Customer " + index, DocumentType.CNIC, "D-" + index)))
                    .toList();

            List<KycRequest> created = executor.invokeAll(creates).stream()
                    .map(future -> {
                        try {
                            return future.get();
                        } catch (Exception exception) {
                            throw new AssertionError(exception);
                        }
                    })
                    .toList();

            assertThat(new HashSet<>(created.stream().map(KycRequest::getId).toList())).hasSize(40);
            assertThat(repository.findAllByIdDescending()).hasSize(40);
            assertThat(objectMapper.readValue(storageFile.toFile(), RECORD_LIST_TYPE)).hasSize(40);
        } finally {
            executor.shutdownNow();
        }
    }

    private JsonKycRepository repository(Path storageFile) {
        return new JsonKycRepository(objectMapper, storageFile.toString());
    }

    private KycRequest request(String name, DocumentType type, String documentNumber) {
        return new KycRequest(
                name,
                "customer@example.test",
                "phone value",
                "Synthetic address",
                LocalDate.of(1990, 1, 1),
                type,
                documentNumber
        );
    }
}
