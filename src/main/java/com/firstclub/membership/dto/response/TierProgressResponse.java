package com.firstclub.membership.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class TierProgressResponse {
    private String userId;
    private Integer orderCount;
    private Double totalMonthlySpend;
    private String currentTierName;
    private String message;            // e.g. "5 more orders to reach GOLD"
}