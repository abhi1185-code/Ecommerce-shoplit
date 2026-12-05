package com.example.ecommerce.product.service;

import com.example.ecommerce.product.dto.ProductRequest;
import com.example.ecommerce.product.dto.ProductResponse;
import com.example.ecommerce.product.exception.DuplicateSkuException;
import com.example.ecommerce.product.model.Product;
import com.example.ecommerce.product.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProductServiceTest {

    private ProductRepository repository;
    private ProductService service;

    @BeforeEach
    void setUp() {
        repository = mock(ProductRepository.class);
        service = new ProductService(repository);
        when(repository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void createKeepsCategoryAndPhoto() {
        ProductResponse r = service.create(new ProductRequest("SHIRT-1", "Check Shirt", "Cotton",
                new BigDecimal("1299.00"), "Men's Wear", "/products/shirt.webp"));

        assertThat(r.category()).isEqualTo("Men's Wear");
        assertThat(r.imageUrl()).isEqualTo("/products/shirt.webp");
    }

    @Test
    void missingCategoryFallsBackToGeneralAndPhotoIsOptional() {
        ProductResponse r = service.create(new ProductRequest("CABLE-1", "Cable", null,
                new BigDecimal("499.00"), "  ", null));

        assertThat(r.category()).isEqualTo(ProductRequest.DEFAULT_CATEGORY);
        assertThat(r.imageUrl()).isNull();
    }

    @Test
    void duplicateSkuIsRejected() {
        when(repository.existsBySkuCode("SHIRT-1")).thenReturn(true);

        assertThatThrownBy(() -> service.create(new ProductRequest("SHIRT-1", "Shirt", null,
                BigDecimal.TEN, "Men's Wear", null)))
                .isInstanceOf(DuplicateSkuException.class);
        verify(repository, never()).save(any());
    }
}
