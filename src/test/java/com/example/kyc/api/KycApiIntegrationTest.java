package com.example.kyc.api;

import com.example.kyc.domain.DocumentType;
import com.example.kyc.dto.CreateKycRequest;
import com.example.kyc.repository.JsonKycRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Map;
import java.util.stream.Stream;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class KycApiIntegrationTest {

    private static final Path TEST_DIRECTORY = createTemporaryDirectory();
    private static final Path TEST_STORAGE_FILE = TEST_DIRECTORY.resolve("kyc-requests.json");

    @DynamicPropertySource
    static void jsonStorageProperties(DynamicPropertyRegistry registry) {
        registry.add("kyc.storage.file", TEST_STORAGE_FILE::toString);
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JsonKycRepository repository;

    @BeforeEach
    void clearStorage() {
        repository.deleteAll();
    }

    @AfterAll
    static void removeTemporaryStorage() throws IOException {
        Files.deleteIfExists(TEST_STORAGE_FILE);
        Files.deleteIfExists(TEST_DIRECTORY);
    }

    @ParameterizedTest
    @EnumSource(DocumentType.class)
    void acceptsValidCnicAndPassportSubmissions(DocumentType documentType) throws Exception {
        mockMvc.perform(post("/api/kyc-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequestJson(documentType, "phone +() value", "document / value")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.documentType").value(documentType.name()))
                .andExpect(jsonPath("$.phone").value("phone +() value"))
                .andExpect(jsonPath("$.documentNumber").value("document / value"))
                .andExpect(jsonPath("$", not(hasKey("rejectionReason"))));
    }

    @Test
    void rejectsMissingRequiredFieldsWithFieldErrors() throws Exception {
        mockMvc.perform(post("/api/kyc-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message").isString())
                .andExpect(jsonPath("$.fieldErrors.fullName").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.phone").exists())
                .andExpect(jsonPath("$.fieldErrors.address").exists())
                .andExpect(jsonPath("$.fieldErrors.dateOfBirth").exists())
                .andExpect(jsonPath("$.fieldErrors.documentType").exists())
                .andExpect(jsonPath("$.fieldErrors.documentNumber").exists())
                .andExpect(jsonPath("$", not(hasKey("timestamp"))))
                .andExpect(jsonPath("$", not(hasKey("stackTrace"))));
    }

    @Test
    void rejectsBlankRequiredTextFields() throws Exception {
        Map<String, Object> request = validRequestMap(DocumentType.CNIC);
        request.put("fullName", " ");
        request.put("email", " ");
        request.put("phone", " ");
        request.put("address", " ");
        request.put("documentNumber", " ");

        mockMvc.perform(post("/api/kyc-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors.fullName").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.phone").exists())
                .andExpect(jsonPath("$.fieldErrors.address").exists())
                .andExpect(jsonPath("$.fieldErrors.documentNumber").exists());
    }

    @Test
    void rejectsInvalidEmail() throws Exception {
        Map<String, Object> request = validRequestMap(DocumentType.CNIC);
        request.put("email", "not-an-email");

        expectValidationError(request, "email");
    }

    @ParameterizedTest
    @MethodSource("nonPastDates")
    void rejectsNonPastDateOfBirth(LocalDate date) throws Exception {
        Map<String, Object> request = validRequestMap(DocumentType.CNIC);
        request.put("dateOfBirth", date.toString());

        expectValidationError(request, "dateOfBirth");
    }

    @Test
    void rejectsUnsupportedDocumentTypeAsMalformedInput() throws Exception {
        Map<String, Object> request = validRequestMap(DocumentType.CNIC);
        request.put("documentType", "DRIVING_LICENSE");

        mockMvc.perform(post("/api/kyc-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"))
                .andExpect(jsonPath("$.message").isString())
                .andExpect(jsonPath("$", not(hasKey("fieldErrors"))))
                .andExpect(jsonPath("$", not(hasKey("timestamp"))))
                .andExpect(jsonPath("$", not(hasKey("stackTrace"))));
    }

    @Test
    void rejectsMalformedJsonUsingCommonErrorContract() throws Exception {
        mockMvc.perform(post("/api/kyc-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"))
                .andExpect(jsonPath("$.message").isString())
                .andExpect(jsonPath("$", not(hasKey("fieldErrors"))));
    }

    @Test
    void retrievesRequestAndCompactStatus() throws Exception {
        long id = createRequest(DocumentType.PASSPORT);

        mockMvc.perform(get("/api/kyc-requests/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.documentType").value("PASSPORT"))
                .andExpect(jsonPath("$.status").value("PENDING"));

        mockMvc.perform(get("/api/kyc-requests/{id}/status", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.fullName").doesNotExist());
    }

    @Test
    void rejectsNonNumericIdUsingCommonErrorContract() throws Exception {
        mockMvc.perform(get("/api/kyc-requests/not-a-number"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"))
                .andExpect(jsonPath("$.message")
                        .value("Invalid ID format: 'not-a-number' is not a valid numeric ID."))
                .andExpect(jsonPath("$", not(hasKey("fieldErrors"))))
                .andExpect(jsonPath("$", not(hasKey("timestamp"))))
                .andExpect(jsonPath("$", not(hasKey("stackTrace"))));
    }

    @Test
    void returnsNotFoundContractForEveryEndpointThatReferencesAnId() throws Exception {
        for (var request : new org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder[]{
                get("/api/kyc-requests/999999"),
                get("/api/kyc-requests/999999/status"),
                post("/api/admin/kyc-requests/999999/approve"),
                post("/api/admin/kyc-requests/999999/reject")
        }) {
            mockMvc.perform(request)
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404))
                    .andExpect(jsonPath("$.code").value("KYC_REQUEST_NOT_FOUND"))
                    .andExpect(jsonPath("$.message").isString())
                    .andExpect(jsonPath("$", not(hasKey("fieldErrors"))))
                    .andExpect(jsonPath("$", not(hasKey("timestamp"))))
                    .andExpect(jsonPath("$", not(hasKey("stackTrace"))));
        }
    }

    @Test
    void returnsEmptyAdminList() throws Exception {
        mockMvc.perform(get("/api/admin/kyc-requests"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void returnsAdminListByDescendingNumericId() throws Exception {
        long first = createRequest(DocumentType.CNIC);
        long second = createRequest(DocumentType.PASSPORT);
        long third = createRequest(DocumentType.CNIC);

        mockMvc.perform(get("/api/admin/kyc-requests"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", contains((int) third, (int) second, (int) first)));
    }

    @Test
    void approvesPendingRequestWithoutRequestBody() throws Exception {
        long id = createRequest(DocumentType.CNIC);

        mockMvc.perform(post("/api/admin/kyc-requests/{id}/approve", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$", not(hasKey("rejectionReason"))));
    }

    @Test
    void rejectsPendingRequestWithReason() throws Exception {
        long id = createRequest(DocumentType.CNIC);

        mockMvc.perform(post("/api/admin/kyc-requests/{id}/reject", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"rejectionReason":"Synthetic mismatch"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.rejectionReason").value("Synthetic mismatch"));
    }

    @Test
    void rejectsPendingRequestWithOmittedBody() throws Exception {
        expectRejectionWithoutStoredReason(post("/api/admin/kyc-requests/{id}/reject",
                createRequest(DocumentType.CNIC)));
    }

    @Test
    void rejectsPendingRequestWithEmptyBody() throws Exception {
        expectRejectionWithoutStoredReason(post("/api/admin/kyc-requests/{id}/reject",
                createRequest(DocumentType.CNIC)).contentType(MediaType.APPLICATION_JSON).content(""));
    }

    @Test
    void rejectsPendingRequestWithEmptyJsonObject() throws Exception {
        expectRejectionWithoutStoredReason(post("/api/admin/kyc-requests/{id}/reject",
                createRequest(DocumentType.CNIC)).contentType(MediaType.APPLICATION_JSON).content("{}"));
    }

    @Test
    void rejectsPendingRequestWithNullReason() throws Exception {
        expectRejectionWithoutStoredReason(post("/api/admin/kyc-requests/{id}/reject",
                createRequest(DocumentType.CNIC)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"rejectionReason\":null}"));
    }

    @Test
    void rejectsPendingRequestWithBlankReason() throws Exception {
        expectRejectionWithoutStoredReason(post("/api/admin/kyc-requests/{id}/reject",
                createRequest(DocumentType.CNIC)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"rejectionReason\":\"   \"}"));
    }

    @ParameterizedTest
    @MethodSource("invalidTransitionActions")
    void rejectsAllRepeatedReverseAndCrossFinalTransitions(String firstAction, String secondAction) throws Exception {
        long id = createRequest(DocumentType.CNIC);
        mockMvc.perform(post("/api/admin/kyc-requests/{id}/{action}", id, firstAction))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/admin/kyc-requests/{id}/{action}", id, secondAction))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.code").value("INVALID_STATUS_TRANSITION"))
                .andExpect(jsonPath("$.message").isString())
                .andExpect(jsonPath("$", not(hasKey("fieldErrors"))))
                .andExpect(jsonPath("$", not(hasKey("timestamp"))))
                .andExpect(jsonPath("$", not(hasKey("stackTrace"))));
    }

    private void expectValidationError(Map<String, Object> request, String field) throws Exception {
        mockMvc.perform(post("/api/kyc-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors." + field).exists());
    }

    private void expectRejectionWithoutStoredReason(
            org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request
    ) throws Exception {
        mockMvc.perform(request)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$", not(hasKey("rejectionReason"))));
    }

    private long createRequest(DocumentType type) throws Exception {
        String response = mockMvc.perform(post("/api/kyc-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequestJson(type, "phone", "document")))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readTree(response).get("id").asLong();
    }

    private String validRequestJson(DocumentType type, String phone, String documentNumber) throws Exception {
        return objectMapper.writeValueAsString(new CreateKycRequest(
                "Synthetic Customer",
                "customer@example.test",
                phone,
                "Synthetic address",
                LocalDate.of(1990, 1, 1),
                type,
                documentNumber
        ));
    }

    private Map<String, Object> validRequestMap(DocumentType type) {
        return new java.util.LinkedHashMap<>(Map.of(
                "fullName", "Synthetic Customer",
                "email", "customer@example.test",
                "phone", "phone",
                "address", "Synthetic address",
                "dateOfBirth", "1990-01-01",
                "documentType", type.name(),
                "documentNumber", "document"
        ));
    }

    private static Stream<LocalDate> nonPastDates() {
        return Stream.of(LocalDate.now(), LocalDate.now().plusDays(1));
    }

    private static Stream<org.junit.jupiter.params.provider.Arguments> invalidTransitionActions() {
        return Stream.of(
                org.junit.jupiter.params.provider.Arguments.of("approve", "approve"),
                org.junit.jupiter.params.provider.Arguments.of("approve", "reject"),
                org.junit.jupiter.params.provider.Arguments.of("reject", "reject"),
                org.junit.jupiter.params.provider.Arguments.of("reject", "approve")
        );
    }

    private static Path createTemporaryDirectory() {
        try {
            return Files.createTempDirectory("kyc-api-test-");
        } catch (IOException exception) {
            throw new ExceptionInInitializerError(exception);
        }
    }
}
