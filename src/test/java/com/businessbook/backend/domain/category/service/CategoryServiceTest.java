package com.businessbook.backend.domain.category.service;

import com.businessbook.backend.domain.category.model.BusinessCategory;
import com.businessbook.backend.domain.category.port.out.CategoryRepository;
import com.businessbook.backend.domain.category.port.out.OrganizationCategoryRepository;
import com.businessbook.backend.infrastructure.exception.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("CategoryService Tests")
class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private OrganizationCategoryRepository organizationCategoryRepository;

    @InjectMocks
    private CategoryService categoryService;

    private BusinessCategory testCategory;
    private UUID categoryId;

    @BeforeEach
    void setUp() {
        categoryId = UUID.randomUUID();
        testCategory = BusinessCategory.builder()
                .id(categoryId)
                .name("Restaurant")
                .slug("restaurant")
                .isActive(true)
                .organizationCount(5)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
    }

    @Test
    @DisplayName("getAllCategories should return active categories")
    void getAllCategories_success() {
        when(categoryRepository.findActive()).thenReturn(Flux.just(testCategory));

        StepVerifier.create(categoryService.getAllCategories())
                .expectNext(testCategory)
                .verifyComplete();
    }

    @Test
    @DisplayName("getCategoryById should return category when found")
    void getCategoryById_success() {
        when(categoryRepository.findById(categoryId)).thenReturn(Mono.just(testCategory));

        StepVerifier.create(categoryService.getCategoryById(categoryId))
                .expectNextMatches(cat -> cat.getId().equals(categoryId) && cat.getName().equals("Restaurant"))
                .verifyComplete();
    }

    @Test
    @DisplayName("getCategoryById should throw NotFoundException when empty")
    void getCategoryById_notFound() {
        when(categoryRepository.findById(categoryId)).thenReturn(Mono.empty());

        StepVerifier.create(categoryService.getCategoryById(categoryId))
                .expectError(NotFoundException.class)
                .verify();
    }

    @Test
    @DisplayName("getCategoryBySlug should return category")
    void getCategoryBySlug_success() {
        String slug = "restaurant";
        when(categoryRepository.findBySlug(slug)).thenReturn(Mono.just(testCategory));

        StepVerifier.create(categoryService.getCategoryBySlug(slug))
                .expectNext(testCategory)
                .verifyComplete();
    }

    @Test
    @DisplayName("createCategory should save and return category")
    void createCategory_success() {
        when(categoryRepository.save(any(BusinessCategory.class))).thenReturn(Mono.just(testCategory));

        StepVerifier.create(categoryService.createCategory(testCategory))
                .expectNext(testCategory)
                .verifyComplete();

        verify(categoryRepository).save(any(BusinessCategory.class));
    }

    @Test
    @DisplayName("updateCategory should update existing category")
    void updateCategory_success() {
        when(categoryRepository.findById(categoryId)).thenReturn(Mono.just(testCategory));
        when(categoryRepository.save(any(BusinessCategory.class))).thenReturn(Mono.just(testCategory));

        StepVerifier.create(categoryService.updateCategory(testCategory))
                .expectNext(testCategory)
                .verifyComplete();

        verify(categoryRepository).save(any(BusinessCategory.class));
    }
}
