package com.example.kyc.repository;

import com.example.kyc.domain.KycRequest;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Repository
public class JsonKycRepository {

    private static final TypeReference<List<KycRequest>> RECORD_LIST_TYPE = new TypeReference<>() {
    };

    private final Object lock = new Object();
    private final ObjectMapper objectMapper;
    private final Path storageFile;
    private List<KycRequest> records;
    private long nextId;

    public JsonKycRepository(
            ObjectMapper objectMapper,
            @Value("${kyc.storage.file:data/kyc-requests.json}") String storageFile
    ) {
        this.objectMapper = objectMapper;
        this.storageFile = Path.of(storageFile).toAbsolutePath().normalize();
        initialize();
    }

    public KycRequest create(KycRequest request) {
        synchronized (lock) {
            KycRequest stored = new KycRequest(request);
            stored.assignId(nextId);

            List<KycRequest> candidate = copyRecords(records);
            candidate.add(stored);
            persist(candidate);

            records = candidate;
            nextId++;
            return new KycRequest(stored);
        }
    }

    public Optional<KycRequest> findById(Long id) {
        synchronized (lock) {
            return records.stream()
                    .filter(record -> record.getId().equals(id))
                    .findFirst()
                    .map(KycRequest::new);
        }
    }

    public List<KycRequest> findAllByIdDescending() {
        synchronized (lock) {
            return records.stream()
                    .sorted(Comparator.comparing(KycRequest::getId).reversed())
                    .map(KycRequest::new)
                    .toList();
        }
    }

    public KycRequest update(KycRequest request) {
        synchronized (lock) {
            List<KycRequest> candidate = copyRecords(records);
            boolean replaced = false;
            for (int index = 0; index < candidate.size(); index++) {
                if (candidate.get(index).getId().equals(request.getId())) {
                    candidate.set(index, new KycRequest(request));
                    replaced = true;
                    break;
                }
            }
            if (!replaced) {
                throw new IllegalArgumentException("Cannot update missing KYC request: " + request.getId());
            }

            persist(candidate);
            records = candidate;
            return new KycRequest(request);
        }
    }

    public void deleteAll() {
        synchronized (lock) {
            List<KycRequest> empty = new ArrayList<>();
            persist(empty);
            records = empty;
            nextId = 1;
        }
    }

    private void initialize() {
        synchronized (lock) {
            try {
                Path parent = storageFile.getParent();
                if (parent != null) {
                    Files.createDirectories(parent);
                }
                if (Files.notExists(storageFile)) {
                    Files.createFile(storageFile);
                }

                String content = Files.readString(storageFile, StandardCharsets.UTF_8);
                if (content.isBlank()) {
                    records = new ArrayList<>();
                } else {
                    records = new ArrayList<>(objectMapper.readValue(content, RECORD_LIST_TYPE));
                }
                nextId = records.stream()
                        .map(KycRequest::getId)
                        .filter(java.util.Objects::nonNull)
                        .mapToLong(Long::longValue)
                        .max()
                        .orElse(0L) + 1;
            } catch (IOException | RuntimeException exception) {
                throw new IllegalStateException(
                        "Failed to initialize KYC JSON storage at " + storageFile,
                        exception
                );
            }
        }
    }

    private void persist(List<KycRequest> candidate) {
        Path temporaryFile = null;
        try {
            Path parent = storageFile.getParent();
            temporaryFile = Files.createTempFile(parent, storageFile.getFileName() + ".", ".tmp");
            objectMapper.writerWithDefaultPrettyPrinter().writeValue(temporaryFile.toFile(), candidate);
            replaceTarget(temporaryFile);
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to persist KYC JSON storage at " + storageFile, exception);
        } finally {
            if (temporaryFile != null) {
                try {
                    Files.deleteIfExists(temporaryFile);
                } catch (IOException ignored) {
                    // The target write has already succeeded or the original failure is more useful.
                }
            }
        }
    }

    private void replaceTarget(Path temporaryFile) throws IOException {
        try {
            Files.move(
                    temporaryFile,
                    storageFile,
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING
            );
        } catch (AtomicMoveNotSupportedException exception) {
            Files.move(temporaryFile, storageFile, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private List<KycRequest> copyRecords(List<KycRequest> source) {
        return source.stream().map(KycRequest::new).collect(java.util.stream.Collectors.toCollection(ArrayList::new));
    }
}
