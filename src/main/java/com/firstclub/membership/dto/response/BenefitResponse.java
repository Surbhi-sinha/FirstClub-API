package com.firstclub.membership.dto.response;

import com.firstclub.membership.enums.BenefitType;
import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;

@Data @Builder
public class BenefitResponse {
    private BenefitType type;
    private BigDecimal value;
    private String description;
}
