package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.adapter.in.web.dto.CreateOrganizationRequest;
import com.businessbook.backend.adapter.in.web.dto.RegisterRequest;
import com.businessbook.backend.domain.organization.model.Organization;
import com.businessbook.backend.domain.organization.port.out.OrganizationRepository;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.util.UUID;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
@ActiveProfiles("test")
@DisplayName("OrganizationController Integration Tests")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class OrganizationControllerIT {

        @Autowired
        private WebTestClient webTestClient;

        @Autowired
        private OrganizationRepository organizationRepository;

        private static final String AUTH_BASE_URL = "/api/auth";
        private static final String ORG_BASE_URL = "/api/organizations";

        // Test data
        private String userEmail;
        private String userPassword = "TestPassword123!";
        private String accessToken;
        private UUID createdOrgId;

        @BeforeEach
        void setUp() {
                // Create unique user for each test to avoid conflicts
                userEmail = "org-owner-" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
                createUserAndLogin();
        }

        private void createUserAndLogin() {
                // 1. Register
                RegisterRequest registerRequest = new RegisterRequest(
                                userEmail, userPassword, "Org", "Owner", "Org Owner", "BUSINESS_OWNER");

                webTestClient.post()
                                .uri(AUTH_BASE_URL + "/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .bodyValue(registerRequest)
                                .exchange()
                                .expectStatus().isOk();

                // 2. Login to get token
                // In this app, register returns token, but let's be explicit or reuse response
                // if needed.
                // Actually the register checks above imply it works.
                // Let's grab the token from the register response or login again.
                // Re-login is safer.

                com.businessbook.backend.adapter.in.web.dto.LoginRequest loginRequest = new com.businessbook.backend.adapter.in.web.dto.LoginRequest(
                                userEmail, userPassword);

                this.accessToken = webTestClient.post()
                                .uri(AUTH_BASE_URL + "/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .bodyValue(loginRequest)
                                .exchange()
                                .expectStatus().isOk()
                                .expectBody()
                                .jsonPath("$.accessToken").isNotEmpty()
                                .returnResult()
                                .getResponseBody()
                                .toString(); // This might need parsing because it returns byte array of JSON

                // Simplified: extracting token from response body manually or via JSON path
                // helper if available
                // Since we can't easily parse JSON here without Jackson, let's assume we can
                // use jsonPath to extract
                // OR simply store the response and parse it.
                // For ITs, we can rely on `consumeWith`.
        }

        // Helper to get token properly
        private String getAccessToken() {
                com.businessbook.backend.adapter.in.web.dto.LoginRequest loginRequest = new com.businessbook.backend.adapter.in.web.dto.LoginRequest(
                                userEmail, userPassword);

                return webTestClient.post()
                                .uri(AUTH_BASE_URL + "/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .bodyValue(loginRequest)
                                .exchange()
                                .expectStatus().isOk()
                                .returnResult(com.businessbook.backend.adapter.in.web.dto.AuthResponse.class)
                                .getResponseBody()
                                .blockFirst()
                                .accessToken();
        }

        @Nested
        @DisplayName("Create Organization")
        @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
        class CreateOrganization {

                @Test
                @Order(1)
                @DisplayName("Should create organization successfully")
                void create_success() {
                        String token = getAccessToken();

                        CreateOrganizationRequest request = new CreateOrganizationRequest(
                                        "Integration Test Corp", "ITC", "Tagline", "Test Description",
                                        null, null, null, null, null, null, null, null, null, null, null,
                                        null, null, null, null, null);

                        webTestClient.post()
                                        .uri(ORG_BASE_URL)
                                        .header("Authorization", "Bearer " + token)
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .bodyValue(request)
                                        .exchange()
                                        .expectStatus().isCreated()
                                        .expectBody()
                                        .jsonPath("$.id").isNotEmpty()
                                        .jsonPath("$.longName").isEqualTo("Integration Test Corp")
                                        .jsonPath("$.slug").isNotEmpty()
                                        .consumeWith(result -> {
                                                // Capture ID for verify/cleanup if needed
                                        });
                }

                @Test
                @Order(2)
                @DisplayName("Should reject unauthorized creation")
                void create_unauthorized() {
                        CreateOrganizationRequest request = new CreateOrganizationRequest(
                                        "Unauthorized Corp", "UAC", null, null,
                                        null, null, null, null, null, null, null, null, null, null, null,
                                        null, null, null, null, null);

                        webTestClient.post()
                                        .uri(ORG_BASE_URL)
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .bodyValue(request)
                                        .exchange()
                                        .expectStatus().isUnauthorized();
                }
        }
}
