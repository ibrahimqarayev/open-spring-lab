package com.openspringlab.ecommerce.controller;

import com.openspringlab.ecommerce.dto.order.item.CreateOrderItemRequest;
import com.openspringlab.ecommerce.exception.GlobalExceptionHandler;
import com.openspringlab.ecommerce.mapper.OrderItemMapper;
import com.openspringlab.ecommerce.mapper.OrderMapper;
import com.openspringlab.ecommerce.model.Order;
import com.openspringlab.ecommerce.model.OrderItem;
import com.openspringlab.ecommerce.model.Product;
import com.openspringlab.ecommerce.repository.OrderRepository;
import com.openspringlab.ecommerce.repository.ProductRepository;
import com.openspringlab.ecommerce.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class OrderControllerStockTest {
    private final OrderRepository orderRepository = mock(OrderRepository.class);
    private final ProductRepository productRepository = mock(ProductRepository.class);
    private final OrderMapper orderMapper = mock(OrderMapper.class);
    private final OrderItemMapper orderItemMapper = mock(OrderItemMapper.class);

    private MockMvc mockMvc;
    private Product product;
    private Order order;
    private OrderItem existingItem;

    @BeforeEach
    void setUp() {
        OrderService service = new OrderService(orderRepository, orderMapper, productRepository, orderItemMapper);
        mockMvc = MockMvcBuilders.standaloneSetup(new OrderController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        product = new Product();
        product.setId(1L);
        product.setStockQuantity(5);
        product.setPrice(new BigDecimal("10.00"));
        order = new Order();
        order.setId(7L);
        order.setTotalAmount(new BigDecimal("20.00"));
        existingItem = new OrderItem();
        existingItem.setProduct(product);
        existingItem.setOrder(order);
        existingItem.setQuantity(2);
        order.getOrderItems().add(existingItem);

        when(productRepository.findAllById(any())).thenReturn(List.of(product));
        when(orderRepository.findById(7L)).thenReturn(Optional.of(order));
        when(orderItemMapper.toEntity(any(CreateOrderItemRequest.class))).thenAnswer(invocation -> new OrderItem());
        when(orderRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void createWithInsufficientStockReturnsConflict() throws Exception {
        mockMvc.perform(post("/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(6)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value("Insufficient stock for product with id 1"))
                .andExpect(jsonPath("$.path").value("/orders"));
        verify(orderRepository, never()).save(any());
    }

    @Test
    void updateWithInsufficientStockReturnsConflictWithoutChangingExistingItems() throws Exception {
        mockMvc.perform(put("/orders/7")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(6)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value("Insufficient stock for product with id 1"))
                .andExpect(jsonPath("$.path").value("/orders/7"));
        verify(orderRepository, never()).save(any());
        assertThat(order.getOrderItems()).containsExactly(existingItem);
        assertThat(existingItem.getQuantity()).isEqualTo(2);
        assertThat(order.getTotalAmount()).isEqualByComparingTo("20.00");
    }

    @Test
    void newOrderItemOnUpdateIsAlsoValidated() throws Exception {
        order.getOrderItems().clear();
        mockMvc.perform(put("/orders/7")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(6)))
                .andExpect(status().isConflict());
        verify(orderRepository, never()).save(any());
        assertThat(order.getOrderItems()).isEmpty();
    }

    @Test
    void repeatedProductItemsCannotExceedStockInTotal() throws Exception {
        String request = "{\"items\":[{\"productId\":1,\"quantity\":3},{\"productId\":1,\"quantity\":3}]}";
        mockMvc.perform(post("/orders").contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isConflict());
        mockMvc.perform(put("/orders/7").contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isConflict());
        verify(orderRepository, never()).save(any());
        assertThat(existingItem.getQuantity()).isEqualTo(2);
    }

    @Test
    void exactlyAvailableStockPermitsCreateAndUpdate() throws Exception {
        mockMvc.perform(post("/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(5)))
                .andExpect(status().isCreated());
        mockMvc.perform(put("/orders/7")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(5)))
                .andExpect(status().isOk());
        verify(orderRepository, times(2)).save(any());
        assertThat(existingItem.getQuantity()).isEqualTo(5);
        assertThat(order.getTotalAmount()).isEqualByComparingTo("50.00");
    }

    private String body(int quantity) {
        return "{\"items\":[{\"productId\":1,\"quantity\":" + quantity + "}]}";
    }
}
