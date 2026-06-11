// dto/response/SubscriptionResponse.java
package com.firstclub.membership.dto.response;

import com.firstclub.membership.enums.SubscriptionStatus;
import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Builder
public class SubscriptionResponse {
    private String id;
    private String userId;
    private String planName;           // human-readable — resolved from plan
    private String tierName;           // human-readable — resolved from tier
    private SubscriptionStatus status;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private long daysRemaining;        // computed in the service
    private PlanResponse plan;         // full plan detail
    private TierResponse tier;         // full tier detail with benefits
}