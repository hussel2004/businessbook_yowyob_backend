package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.adapter.in.web.dto.CategoryResponse;
import com.businessbook.backend.domain.category.model.BusinessCategory;
import com.businessbook.backend.domain.category.port.out.CategoryRepository;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.time.Instant;
import java.util.UUID;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
@ActiveProfiles("test")
@DisplayName("CategoryController Integration Tests")
class CategoryControllerIT {

    @Autowired
    private WebTestClient webTestClient;

    @Autowired
    private CategoryRepository categoryRepository;

    private BusinessCategory testCategory;

    @BeforeEach
    void setUp() {
        // Create a category with all required fields
        testCategory = BusinessCategory.builder()
                .id(UUID.randomUUID())
                .name("Test Category " + UUID.randomUUID())
                .slug("test-category-" + UUID.randomUUID())
                .code("TEST_" + UUID.randomUUID().toString().substring(0, 8))
                .description("Description")
                .level(0)
                .organizationCount(0)
                .createdAt(Instant.now())
                .build();

        categoryRepository.save(testCategory).block();
    }

    @Test
    @DisplayName("Should list all categories")
    void getAllCategories() {
        webTestClient.get()
                .uri("/api/categories")
                .exchange()
                .expectStatus().isOk()
                .expectBodyList(CategoryResponse.class)
                .consumeWith(result -> {
                    Assertions.assertNotNull(result.getResponseBody());
                    Assertions.assertTrue(result.getResponseBody().stream()
                            .anyMatch(c -> c.id().equals(testCategory.getId())));
                });
    }

    @Test
    @DisplayName("Should get category by ID")
    void getCategoryById() {
        webTestClient.get()
                .uri("/api/categories/" + testCategory.getId())
                .exchange()
                .expectStatus().isOk()
                .expectBody(CategoryResponse.class)
                .consumeWith(result -> {
                    Assertions.assertNotNull(result.getResponseBody());
                    Assertions.assertEquals(testCategory.getId(), result.getResponseBody().id());
                });
    }
}
