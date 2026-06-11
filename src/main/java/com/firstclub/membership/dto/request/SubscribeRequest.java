// dto/request/SubscribeRequest.java
package com.firstclub.membership.dto.request;

import com.firstclub.membership.enums.PlanType;
import com.firstclub.membership.enums.TierName;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

// This is the body the client sends to POST /subscriptions
@Data
public class SubscribeRequest {

    // @NotNull means if this field is missing, @Valid in the controller
    // catches it and GlobalExceptionHandler returns a clean 400 error
    // — you never write that check manually
    private String userId;

    @NotNull(message = "planType is required — MONTHLY, QUARTERLY or YEARLY")
    private PlanType planType;

    @NotNull(message = "tierName is required — SILVER, GOLD or PLATINUM")
    private TierName tierName;
}