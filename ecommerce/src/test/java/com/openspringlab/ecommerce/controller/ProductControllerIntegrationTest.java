package com.openspringlab.ecommerce.controller;

import com.openspringlab.ecommerce.model.Category;
import com.openspringlab.ecommerce.model.Product;
import com.openspringlab.ecommerce.repository.CategoryRepository;
import com.openspringlab.ecommerce.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProductControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    private Category electronics;
    private Category books;

    @BeforeEach
    void setUp() {
        productRepository.deleteAll();
        categoryRepository.deleteAll();

        electronics = new Category();
        electronics.setName("Electronics");
        electronics.setDescription("Electronic devices");
        electronics = categoryRepository.save(electronics);

        books = new Category();
        books.setName("Books");
        books.setDescription("Printed and digital books");
        books = categoryRepository.save(books);

        productRepository.saveAll(List.of(
                createProduct("Alpha Phone", "Entry smartphone", new BigDecimal("600.00"), "SKU-1", 20, electronics),
                createProduct("Pro Phone Max", "Flagship smartphone", new BigDecimal("1500.00"), "SKU-2", 15, electronics),
                createProduct("Mini Phone", "Compact phone", new BigDecimal("400.00"), "SKU-3", 30, electronics),
                createProduct("Bluetooth Speaker", "Portable audio speaker", new BigDecimal("350.00"), "SKU-4", 40, electronics),
                createProduct("Phone Case 100% Grip", "Protective phone case", new BigDecimal("650.00"), "SKU-5", 50, books),
                createProduct("Spring Boot Guide", "Java book", new BigDecimal("55.00"), "SKU-6", 100, books)
        ));
    }

    @Test
    void getProducts_withoutParams_returnsDefaultPaginatedSortedByNameAsc() throws Exception {
        mockMvc.perform(get("/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(6)))
                .andExpect(jsonPath("$.content[0].name", is("Alpha Phone")))
                .andExpect(jsonPath("$.content[5].name", is("Spring Boot Guide")))
                .andExpect(jsonPath("$.page", is(0)))
                .andExpect(jsonPath("$.size", is(10)))
                .andExpect(jsonPath("$.totalElements", is(6)))
                .andExpect(jsonPath("$.totalPages", is(1)))
                .andExpect(jsonPath("$.first", is(true)))
                .andExpect(jsonPath("$.last", is(true)))
                .andExpect(jsonPath("$.empty", is(false)))
                .andExpect(jsonPath("$.sortBy", is("name")))
                .andExpect(jsonPath("$.direction", is("asc")));
    }

    @Test
    void getProducts_withKeyword_performsCaseInsensitiveNameSearch() throws Exception {
        mockMvc.perform(get("/products").param("keyword", "PHONE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", is(4)))
                .andExpect(jsonPath("$.content[*].name",
                        contains("Alpha Phone", "Mini Phone", "Phone Case 100% Grip", "Pro Phone Max")));
    }

    @Test
    void getProducts_withLikeWildcardKeyword_escapesSpecialCharacters() throws Exception {
        mockMvc.perform(get("/products").param("keyword", "100%"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", is(1)))
                .andExpect(jsonPath("$.content[0].name", is("Phone Case 100% Grip")));
    }

    @Test
    void getProducts_withCategory_filtersCaseInsensitively() throws Exception {
        mockMvc.perform(get("/products").param("category", "electronics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", is(4)))
                .andExpect(jsonPath("$.content[*].categoryId",
                        contains(electronics.getId().intValue(),
                                electronics.getId().intValue(),
                                electronics.getId().intValue(),
                                electronics.getId().intValue())));
    }

    @Test
    void getProducts_withPriceRange_filtersInclusively() throws Exception {
        mockMvc.perform(get("/products")
                        .param("minPrice", "400")
                        .param("maxPrice", "650")
                        .param("sortBy", "price")
                        .param("direction", "asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", is(3)))
                .andExpect(jsonPath("$.content[*].name",
                        contains("Mini Phone", "Alpha Phone", "Phone Case 100% Grip")));
    }

    @Test
    void getProducts_withCombinedFiltersPaginationAndSorting_returnsExpectedPage() throws Exception {
        mockMvc.perform(get("/products")
                        .param("keyword", "phone")
                        .param("category", "electronics")
                        .param("minPrice", "500")
                        .param("maxPrice", "50000")
                        .param("page", "0")
                        .param("size", "1")
                        .param("sortBy", "price")
                        .param("direction", "desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].name", is("Pro Phone Max")))
                .andExpect(jsonPath("$.page", is(0)))
                .andExpect(jsonPath("$.size", is(1)))
                .andExpect(jsonPath("$.totalElements", is(2)))
                .andExpect(jsonPath("$.totalPages", is(2)))
                .andExpect(jsonPath("$.first", is(true)))
                .andExpect(jsonPath("$.last", is(false)))
                .andExpect(jsonPath("$.sortBy", is("price")))
                .andExpect(jsonPath("$.direction", is("desc")));

        mockMvc.perform(get("/products")
                        .param("keyword", "phone")
                        .param("category", "electronics")
                        .param("minPrice", "500")
                        .param("maxPrice", "50000")
                        .param("page", "1")
                        .param("size", "1")
                        .param("sortBy", "price")
                        .param("direction", "desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].name", is("Alpha Phone")))
                .andExpect(jsonPath("$.first", is(false)))
                .andExpect(jsonPath("$.last", is(true)));
    }

    @Test
    void getProducts_withSortByNameDesc_sortsDescending() throws Exception {
        mockMvc.perform(get("/products")
                        .param("category", "books")
                        .param("sortBy", "name")
                        .param("direction", "desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name",
                        contains("Spring Boot Guide", "Phone Case 100% Grip")));
    }

    @Test
    void getProductsByCategoryId_preservesExistingListEndpoint() throws Exception {
        mockMvc.perform(get("/products").param("categoryId", books.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void createProduct_withInvalidRequest_returnsBadRequest() throws Exception {
        mockMvc.perform(post("/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\" \",\"price\":-1,\"sku\":\"\",\"stockQuantity\":-2}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void createOrder_withInvalidNestedItem_returnsBadRequest() throws Exception {
        mockMvc.perform(post("/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"productId\":0,\"quantity\":0}]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void getProducts_withInvalidPagination_returnsBadRequest() throws Exception {
        mockMvc.perform(get("/products").param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is("Page index must not be less than zero")));

        mockMvc.perform(get("/products").param("size", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is("Page size must be at least 1")));

        mockMvc.perform(get("/products").param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is("Page size must not exceed 100")));
    }

    @Test
    void getProducts_withInvalidSorting_returnsBadRequest() throws Exception {
        mockMvc.perform(get("/products").param("sortBy", "stockQuantity"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is("Invalid sortBy field. Allowed values: name, price")));

        mockMvc.perform(get("/products").param("direction", "invalid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is("Invalid sort direction. Allowed values: asc, desc")));
    }

    @Test
    void getProducts_withInvalidPriceRange_returnsBadRequest() throws Exception {
        mockMvc.perform(get("/products").param("minPrice", "-10"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is("Minimum price must not be negative")));

        mockMvc.perform(get("/products").param("minPrice", "1000").param("maxPrice", "500"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is("Minimum price must not be greater than maximum price")));

        mockMvc.perform(get("/products").param("minPrice", "not-a-number"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is("Invalid value for parameter 'minPrice': not-a-number")));
    }

    private Product createProduct(
            String name,
            String description,
            BigDecimal price,
            String sku,
            int stockQuantity,
            Category category) {
        Product product = new Product();
        product.setName(name);
        product.setDescription(description);
        product.setPrice(price);
        product.setSku(sku);
        product.setStockQuantity(stockQuantity);
        product.setCategory(category);
        return product;
    }
}
