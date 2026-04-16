package com.quickbites.dto;

import com.quickbites.model.OrderStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class StatusUpdateRequest {

    @NotNull
    private OrderStatus status;
}
