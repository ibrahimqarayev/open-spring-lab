package com.openspringlab.ecommerce.service;

import com.openspringlab.ecommerce.dto.common.PagedResponse;
import com.openspringlab.ecommerce.dto.product.CreateProductRequest;
import com.openspringlab.ecommerce.dto.product.ProductResponse;
import com.openspringlab.ecommerce.dto.product.ProductSearchCriteria;
import com.openspringlab.ecommerce.dto.product.UpdateProductRequest;
import com.openspringlab.ecommerce.exception.CategoryNotFoundException;
import com.openspringlab.ecommerce.exception.ProductNotFoundException;
import com.openspringlab.ecommerce.mapper.ProductMapper;
import com.openspringlab.ecommerce.model.Category;
import com.openspringlab.ecommerce.model.Product;
import com.openspringlab.ecommerce.repository.CategoryRepository;
import com.openspringlab.ecommerce.repository.ProductRepository;
import com.openspringlab.ecommerce.specification.ProductSpecification;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProductService {
    public static final int MAX_PAGE_SIZE = 100;
    private static final String DEFAULT_SORT_FIELD = "name";
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("name", "price");

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ProductMapper productMapper;

    public List<ProductResponse> getAll() {
        List<Product> products = productRepository.findAll();
        return products.stream().map(productMapper::toDto).collect(Collectors.toList());
    }

    /**
     * Searches, filters, paginates, and sorts products based on the supplied criteria.
     */
    @Transactional(readOnly = true)
    public PagedResponse<ProductResponse> searchProducts(ProductSearchCriteria criteria) {
        if (criteria == null) {
            throw new IllegalArgumentException("Search criteria must not be null");
        }

        validatePagination(criteria.getPage(), criteria.getSize());
        validatePriceRange(criteria.getMinPrice(), criteria.getMaxPrice());

        String sortField = resolveSortField(criteria.getSortBy());
        Sort.Direction sortDirection = resolveSortDirection(criteria.getDirection());

        Sort sort = Sort.by(sortDirection, sortField).and(Sort.by(Sort.Direction.ASC, "id"));
        Pageable pageable = PageRequest.of(criteria.getPage(), criteria.getSize(), sort);

        Specification<Product> specification = ProductSpecification.withFilters(
                criteria.getKeyword(),
                criteria.getCategory(),
                criteria.getMinPrice(),
                criteria.getMaxPrice()
        );

        Page<ProductResponse> productPage = productRepository.findAll(specification, pageable)
                .map(productMapper::toDto);

        return PagedResponse.from(
                productPage,
                sortField,
                sortDirection.name().toLowerCase(Locale.ROOT)
        );
    }

    public ProductResponse getProductById(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException("Product with id " + id + " not found"));
        return productMapper.toDto(product);
    }

    public List<ProductResponse> getProductsByCategoryId(Long categoryId) {
        List<Product> products = productRepository.findByCategoryId(categoryId);
        return products.stream().map(productMapper::toDto).collect(Collectors.toList());
    }

    @Transactional
    public ProductResponse create(CreateProductRequest request) {
        validateProductRequest(request.getName(),request.getPrice(),request.getSku());

        Product product = productMapper.toEntity(request);

        Optional.ofNullable(request.getCategoryId())
                .ifPresent(categoryId -> {
                    Category category = categoryRepository.findById(categoryId)
                            .orElseThrow(() ->
                                    new CategoryNotFoundException(
                                            "Category with id " + categoryId + " not found"
                                    )
                            );
                    product.setCategory(category);
                });

        Product savedProduct = productRepository.save(product);

        return productMapper.toDto(savedProduct);
    }

    @Transactional
    public ProductResponse update(Long id, UpdateProductRequest request) {

        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(
                        "Product with id " + id + " not found"));

        validateProductRequest(request.getName(),request.getPrice(),request.getSku());

        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setPrice(request.getPrice());
        product.setSku(request.getSku());
        product.setStockQuantity(request.getStockQuantity());

        if (request.getCategoryId() != null) {
            Category category = categoryRepository.findById(request.getCategoryId())
                    .orElseThrow(() -> new CategoryNotFoundException(
                            "Category with id " + request.getCategoryId() + " not found"));
            product.setCategory(category);
        }

        Product updatedProduct = productRepository.save(product);
        return productMapper.toDto(updatedProduct);
    }

    @Transactional
    public void delete(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(
                        "Product with id " + id + " not found"));
        productRepository.delete(product);
    }

    private void validatePagination(int page, int size) {
        if (page < 0) {
            throw new IllegalArgumentException("Page index must not be less than zero");
        }
        if (size < 1) {
            throw new IllegalArgumentException("Page size must be at least 1");
        }
        if (size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("Page size must not exceed " + MAX_PAGE_SIZE);
        }
    }

    private void validatePriceRange(BigDecimal minPrice, BigDecimal maxPrice) {
        if (minPrice != null && minPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Minimum price must not be negative");
        }
        if (maxPrice != null && maxPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Maximum price must not be negative");
        }
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new IllegalArgumentException("Minimum price must not be greater than maximum price");
        }
    }

    private String resolveSortField(String sortBy) {
        if (sortBy == null) {
            return DEFAULT_SORT_FIELD;
        }
        String normalized = sortBy.trim().toLowerCase(Locale.ROOT);
        if (!ALLOWED_SORT_FIELDS.contains(normalized)) {
            throw new IllegalArgumentException("Invalid sortBy field. Allowed values: name, price");
        }
        return normalized;
    }

    private Sort.Direction resolveSortDirection(String direction) {
        if (direction == null) {
            return Sort.Direction.ASC;
        }
        String normalized = direction.trim().toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "asc" -> Sort.Direction.ASC;
            case "desc" -> Sort.Direction.DESC;
            default -> throw new IllegalArgumentException("Invalid sort direction. Allowed values: asc, desc");
        };
    }

    private void validateProductRequest(String name, BigDecimal price, String sku) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Product name is required");
        }
        if (price == null || price.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Product price must be non-negative");
        }
        if (sku == null || sku.isBlank()) {
            throw new IllegalArgumentException("Product SKU is required");
        }
    }
}
