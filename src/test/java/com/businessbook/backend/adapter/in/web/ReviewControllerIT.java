package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.adapter.in.web.dto.*;
import com.businessbook.backend.domain.organization.model.Organization;
import com.businessbook.backend.domain.organization.port.out.OrganizationRepository;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.time.LocalDate;
import java.util.UUID;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
@ActiveProfiles("test")
@DisplayName("ReviewController Integration Tests")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ReviewControllerIT {

    @Autowired
    private WebTestClient webTestClient;

    @Autowired
    private OrganizationRepository organizationRepository;

    private static final String AUTH_BASE_URL = "/api/auth";
    private static final String REVIEW_BASE_URL = "/api/reviews";
    private static final String ORG_BASE_URL = "/api/organizations";

    // Test data
    private String userEmail;
    private String userPassword = "TestPassword123!";
    private String accessToken;
    private UUID organizationId;
    private static UUID reviewId;

    @BeforeEach
    void setUp() {
        userEmail = "reviewer-" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
        createUserAndLogin();
        createTestOrganization();
    }

    private void createUserAndLogin() {
        RegisterRequest registerRequest = new RegisterRequest(
                userEmail, userPassword, "Review", "User", "Review User", "USER");

        webTestClient.post()
                .uri(AUTH_BASE_URL + "/register")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(registerRequest)
                .exchange()
                .expectStatus().isOk();

        LoginRequest loginRequest = new LoginRequest(userEmail, userPassword);

        this.accessToken = webTestClient.post()
                .uri(AUTH_BASE_URL + "/login")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(loginRequest)
                .exchange()
                .expectStatus().isOk()
                .returnResult(AuthResponse.class)
                .getResponseBody()
                .blockFirst()
                .accessToken();
    }

    private void createTestOrganization() {
        Organization org = new Organization();
        org.setId(UUID.randomUUID());
        org.setLongName("Review Test Org " + UUID.randomUUID());
        org.setSlug("review-test-org-" + UUID.randomUUID());
        org.setStatus("active");
        org.setOwnerId(UUID.randomUUID()); // Just random owner

        Organization savedOrg = organizationRepository.save(org).block();
        this.organizationId = savedOrg.getId();
    }

    @Nested
    @DisplayName("Create Review")
    @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
    class CreateReview {

        @Test
        @Order(1)
        @DisplayName("Should submit review successfully")
        void create_success() {
            CreateReviewRequest request = new CreateReviewRequest(
                    "organization",
                    organizationId,
                    (short) 5,
                    "Amazing!",
                    "Great experience at this place.",
                    true,
                    LocalDate.now());

            webTestClient.post()
                    .uri(ORG_BASE_URL + "/" + organizationId + "/reviews")
                    .header("Authorization", "Bearer " + accessToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(request)
                    .exchange()
                    .expectStatus().isCreated()
                    .expectBody()
                    .jsonPath("$.id").isNotEmpty()
                    .jsonPath("$.rating").isEqualTo(5)
                    .jsonPath("$.title").isEqualTo("Amazing!")
                    .consumeWith(result -> {
                        // Store review ID for later tests if strictly ordered,
                        // but better to rely on returned body in this same test context
                        // or setup new review for other tests.
                        // Here we just verify creation.
                        // For static field persistence across tests (not recommended but often done in
                        // ordered ITs):
                        // reviewId = UUID.fromString(...)
                        // But let's keep tests independent per Nested class if possible,
                        // or rely on a shared setup if strictly ordered.
                    });
        }

        @Test
        @Order(2)
        @DisplayName("Should reject unauthenticated review")
        void create_unauthenticated() {
            CreateReviewRequest request = new CreateReviewRequest(
                    "organization",
                    organizationId,
                    (short) 4,
                    "Good",
                    "Nice place.",
                    false,
                    LocalDate.now());

            webTestClient.post()
                    .uri(ORG_BASE_URL + "/" + organizationId + "/reviews")
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(request)
                    .exchange()
                    .expectStatus().isUnauthorized();
        }
    }

    @Nested
    @DisplayName("Get Organization Reviews")
    class GetReviews {

        @Test
        @DisplayName("Should list reviews")
        void list_success() {
            // Create a review first
            CreateReviewRequest request = new CreateReviewRequest(
                    "organization",
                    organizationId,
                    (short) 4,
                    "Good list",
                    "For listing.",
                    true,
                    LocalDate.now());

            webTestClient.post()
                    .uri(ORG_BASE_URL + "/" + organizationId + "/reviews")
                    .header("Authorization", "Bearer " + accessToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(request)
                    .exchange()
                    .expectStatus().isCreated();

            webTestClient.get()
                    .uri(ORG_BASE_URL + "/" + organizationId + "/reviews")
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody()
                    .jsonPath("$.content").isArray()
                    .jsonPath("$.content[0].title").isNotEmpty();
        }
    }
}
