package com.openspringlab.ecommerce.dto.order.item;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateOrderItemRequest {
    @NotNull
    @Positive
    private Long productId;

    @Positive
    private int quantity;
}
