package com.openspringlab.ecommerce.controller;

import com.openspringlab.ecommerce.model.Category;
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

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CategoryControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @BeforeEach
    void setUp() {
        productRepository.deleteAll();
        categoryRepository.deleteAll();
    }

    @Test
    void createCategory_trimsNameAndRejectsDuplicateIgnoringCase() throws Exception {
        mockMvc.perform(post("/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"  Electronics  \",\"description\":\"Devices\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name", is("Electronics")));

        mockMvc.perform(post("/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"electronics\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void updateCategory_rejectsAnotherCategoryNameAndAllowsItsCurrentName() throws Exception {
        Category first = saveCategory("First");
        Category second = saveCategory("Second");

        mockMvc.perform(put("/categories/{id}", first.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\" first \",\"description\":\"Updated\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("first")));

        mockMvc.perform(put("/categories/{id}", second.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"FIRST\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void categoryEndpoints_returnNotFoundForMissingCategory() throws Exception {
        mockMvc.perform(get("/categories/{id}", 999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", is("Category with id 999 not found")));

        mockMvc.perform(delete("/categories/{id}", 999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", is("Category with id 999 not found")));
    }

    @Test
    void getAndDeleteCategory_existingCategory_returnsExpectedResponses() throws Exception {
        Category category = saveCategory("Home");

        mockMvc.perform(get("/categories/{id}", category.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Home")));

        mockMvc.perform(delete("/categories/{id}", category.getId()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/categories/{id}", category.getId()))
                .andExpect(status().isNotFound());
    }

    @Test
    void createCategory_withInvalidName_returnsBadRequest() throws Exception {
        mockMvc.perform(post("/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.error", is("Bad Request")))
                .andExpect(jsonPath("$.path", is("/categories")))
                .andExpect(jsonPath("$.details[0].field", is("name")))
                .andExpect(jsonPath("$.details[0].message").exists());
    }

    private Category saveCategory(String name) {
        Category category = new Category();
        category.setName(name);
        category.setDescription(name + " description");
        return categoryRepository.save(category);
    }
}
