// dto/response/PlanResponse.java
package com.firstclub.membership.dto.response;

import com.firstclub.membership.enums.PlanType;
import lombok.Builder; import lombok.Data;
import java.math.BigDecimal;
import java.util.List;

@Data @Builder
public class PlanResponse {
    private String id;
    private PlanType planType;
    private String name;
    private BigDecimal price;
    private Integer durationDays;
    private List<TierResponse> supportedTiers;   // resolved from the referenced tier ids
}