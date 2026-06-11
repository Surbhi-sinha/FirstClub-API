// dto/request/RecordOrderRequest.java
package com.firstclub.membership.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

// Body for POST /orders — simulates the checkout event that drives tier evaluation
@Data
public class RecordOrderRequest {


    private String userId;

    @NotNull
    @Positive(message = "orderAmount must be greater than zero")
    private Double orderAmount;
}