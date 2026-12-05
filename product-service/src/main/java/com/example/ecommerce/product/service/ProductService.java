package com.example.ecommerce.product.service;

import com.example.ecommerce.product.dto.ProductRequest;
import com.example.ecommerce.product.dto.ProductResponse;
import com.example.ecommerce.product.exception.DuplicateSkuException;
import com.example.ecommerce.product.exception.ProductNotFoundException;
import com.example.ecommerce.product.model.Product;
import com.example.ecommerce.product.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository repository;

    public ProductService(ProductRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        if (repository.existsBySkuCode(request.skuCode())) {
            throw new DuplicateSkuException(request.skuCode());
        }
        Product saved = repository.save(new Product(
                request.skuCode(), request.name(), request.description(), request.price(),
                request.categoryOrDefault(), request.imageUrl()));
        return ProductResponse.from(saved);
    }

    public List<ProductResponse> findAll() {
        return repository.findAll().stream().map(ProductResponse::from).toList();
    }

    public ProductResponse findById(Long id) {
        return repository.findById(id)
                .map(ProductResponse::from)
                .orElseThrow(() -> new ProductNotFoundException("No product with id " + id));
    }

    public ProductResponse findBySku(String skuCode) {
        return repository.findBySkuCode(skuCode)
                .map(ProductResponse::from)
                .orElseThrow(() -> new ProductNotFoundException("No product with SKU " + skuCode));
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        Product product = repository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException("No product with id " + id));
        product.update(request.name(), request.description(), request.price(),
                request.categoryOrDefault(), request.imageUrl());
        return ProductResponse.from(product);
    }

    @Transactional
    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new ProductNotFoundException("No product with id " + id);
        }
        repository.deleteById(id);
    }
}
