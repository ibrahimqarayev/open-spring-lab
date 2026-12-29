package com.openspringlab.ecommerce.dto.order;

import com.openspringlab.ecommerce.dto.order.item.CreateOrderItemRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class UpdateOrderRequest {
    @NotEmpty
    @Valid
    private List<CreateOrderItemRequest> items;
}