package com.openspringlab.ecommerce.service;

import com.openspringlab.ecommerce.dto.common.PagedResponse;
import com.openspringlab.ecommerce.dto.product.ProductResponse;
import com.openspringlab.ecommerce.dto.product.ProductSearchCriteria;
import com.openspringlab.ecommerce.mapper.ProductMapper;
import com.openspringlab.ecommerce.model.Category;
import com.openspringlab.ecommerce.model.Product;
import com.openspringlab.ecommerce.repository.CategoryRepository;
import com.openspringlab.ecommerce.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceSearchTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private ProductMapper productMapper;

    @InjectMocks
    private ProductService productService;

    @Test
    void searchProducts_withDefaultCriteria_returnsPagedResponseSortedByNameAsc() {
        Category category = new Category();
        category.setId(1L);
        category.setName("Electronics");

        Product product = new Product();
        product.setId(10L);
        product.setName("Smartphone");
        product.setPrice(new BigDecimal("699.99"));
        product.setSku("SKU-10");
        product.setStockQuantity(25);
        product.setCategory(category);

        ProductResponse response = new ProductResponse();
        response.setId(10L);
        response.setName("Smartphone");
        response.setPrice(new BigDecimal("699.99"));
        response.setSku("SKU-10");
        response.setStockQuantity(25);
        response.setCategoryId(1L);

        Pageable expectedPageable = PageRequest.of(
                0,
                10,
                Sort.by(Sort.Direction.ASC, "name").and(Sort.by(Sort.Direction.ASC, "id"))
        );
        Page<Product> pageResult = new PageImpl<>(List.of(product), expectedPageable, 1);

        when(productRepository.findAll(ArgumentMatchers.<Specification<Product>>any(), any(Pageable.class)))
                .thenReturn(pageResult);
        when(productMapper.toDto(product)).thenReturn(response);

        PagedResponse<ProductResponse> result = productService.searchProducts(ProductSearchCriteria.builder().build());

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(productRepository).findAll(ArgumentMatchers.<Specification<Product>>any(), pageableCaptor.capture());

        Pageable captured = pageableCaptor.getValue();
        assertThat(captured.getPageNumber()).isZero();
        assertThat(captured.getPageSize()).isEqualTo(10);
        assertThat(captured.getSort().getOrderFor("name")).isNotNull();
        assertThat(captured.getSort().getOrderFor("name").getDirection()).isEqualTo(Sort.Direction.ASC);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getName()).isEqualTo("Smartphone");
        assertThat(result.getPage()).isZero();
        assertThat(result.getSize()).isEqualTo(10);
        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getTotalPages()).isEqualTo(1);
        assertThat(result.isFirst()).isTrue();
        assertThat(result.isLast()).isTrue();
        assertThat(result.isEmpty()).isFalse();
        assertThat(result.getSortBy()).isEqualTo("name");
        assertThat(result.getDirection()).isEqualTo("asc");
    }

    @Test
    void searchProducts_withPriceDescSortAndEqualPriceBounds_normalizesSortAndReturnsEmptyPage() {
        ProductSearchCriteria criteria = ProductSearchCriteria.builder()
                .keyword("phone")
                .category("electronics")
                .minPrice(new BigDecimal("500.00"))
                .maxPrice(new BigDecimal("500.00"))
                .page(1)
                .size(5)
                .sortBy("PRICE")
                .direction("DESC")
                .build();

        when(productRepository.findAll(ArgumentMatchers.<Specification<Product>>any(), any(Pageable.class)))
                .thenReturn(Page.empty(PageRequest.of(1, 5)));

        PagedResponse<ProductResponse> result = productService.searchProducts(criteria);

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(productRepository).findAll(ArgumentMatchers.<Specification<Product>>any(), pageableCaptor.capture());

        Pageable captured = pageableCaptor.getValue();
        assertThat(captured.getPageNumber()).isEqualTo(1);
        assertThat(captured.getPageSize()).isEqualTo(5);
        assertThat(captured.getSort().getOrderFor("price")).isNotNull();
        assertThat(captured.getSort().getOrderFor("price").getDirection()).isEqualTo(Sort.Direction.DESC);

        assertThat(result.getContent()).isEmpty();
        assertThat(result.isEmpty()).isTrue();
        assertThat(result.getSortBy()).isEqualTo("price");
        assertThat(result.getDirection()).isEqualTo("desc");
    }

    @Test
    void searchProducts_withNullCriteria_throwsIllegalArgumentException() {
        assertThatThrownBy(() -> productService.searchProducts(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("criteria");
        verifyNoInteractions(productRepository);
    }

    @Test
    void searchProducts_withNegativePage_throwsIllegalArgumentException() {
        ProductSearchCriteria criteria = ProductSearchCriteria.builder()
                .page(-1)
                .build();

        assertThatThrownBy(() -> productService.searchProducts(criteria))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Page index");
        verifyNoInteractions(productRepository);
    }

    @Test
    void searchProducts_withNonPositiveSize_throwsIllegalArgumentException() {
        ProductSearchCriteria criteria = ProductSearchCriteria.builder()
                .size(0)
                .build();

        assertThatThrownBy(() -> productService.searchProducts(criteria))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Page size");
        verifyNoInteractions(productRepository);
    }

    @Test
    void searchProducts_withSizeExceedingMax_throwsIllegalArgumentException() {
        ProductSearchCriteria criteria = ProductSearchCriteria.builder()
                .size(ProductService.MAX_PAGE_SIZE + 1)
                .build();

        assertThatThrownBy(() -> productService.searchProducts(criteria))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("exceed");
        verifyNoInteractions(productRepository);
    }

    @Test
    void searchProducts_withNegativeMinPrice_throwsIllegalArgumentException() {
        ProductSearchCriteria criteria = ProductSearchCriteria.builder()
                .minPrice(new BigDecimal("-1.00"))
                .build();

        assertThatThrownBy(() -> productService.searchProducts(criteria))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Minimum price");
        verifyNoInteractions(productRepository);
    }

    @Test
    void searchProducts_withNegativeMaxPrice_throwsIllegalArgumentException() {
        ProductSearchCriteria criteria = ProductSearchCriteria.builder()
                .maxPrice(new BigDecimal("-0.01"))
                .build();

        assertThatThrownBy(() -> productService.searchProducts(criteria))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Maximum price");
        verifyNoInteractions(productRepository);
    }

    @Test
    void searchProducts_withMinPriceGreaterThanMaxPrice_throwsIllegalArgumentException() {
        ProductSearchCriteria criteria = ProductSearchCriteria.builder()
                .minPrice(new BigDecimal("1000.00"))
                .maxPrice(new BigDecimal("500.00"))
                .build();

        assertThatThrownBy(() -> productService.searchProducts(criteria))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Minimum price must not be greater than maximum price");
        verifyNoInteractions(productRepository);
    }

    @Test
    void searchProducts_withInvalidSortField_throwsIllegalArgumentException() {
        ProductSearchCriteria criteria = ProductSearchCriteria.builder()
                .sortBy("rating")
                .build();

        assertThatThrownBy(() -> productService.searchProducts(criteria))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid sortBy field");
        verifyNoInteractions(productRepository);
    }

    @Test
    void searchProducts_withInvalidSortDirection_throwsIllegalArgumentException() {
        ProductSearchCriteria criteria = ProductSearchCriteria.builder()
                .direction("upward")
                .build();

        assertThatThrownBy(() -> productService.searchProducts(criteria))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid sort direction");
        verifyNoInteractions(productRepository);
    }
}
