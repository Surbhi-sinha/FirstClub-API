// dto/response/TierResponse.java
package com.firstclub.membership.dto.response;

import com.firstclub.membership.enums.TierName;
import lombok.Builder; import lombok.Data;
import java.util.List;

@Data @Builder
public class TierResponse {
    private String id;
    private TierName name;
    private String description;
    private Integer minOrderCount;
    private Double minMonthlySpend;
    private List<BenefitResponse> benefits;
}