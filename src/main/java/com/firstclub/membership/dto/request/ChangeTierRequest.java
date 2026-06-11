// dto/request/ChangeTierRequest.java
package com.firstclub.membership.dto.request;

import com.firstclub.membership.enums.TierName;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

// Body for PATCH /subscriptions/tier
@Data
public class ChangeTierRequest {

    private String userId;

    @NotNull(message = "newTierName is required — SILVER, GOLD or PLATINUM")
    private TierName newTierName;
}