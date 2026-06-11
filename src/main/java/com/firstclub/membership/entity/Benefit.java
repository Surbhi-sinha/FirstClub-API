package com.firstclub.membership.entity;


import com.firstclub.membership.enums.BenefitType;
import lombok.*;
import java.math.BigDecimal;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Benefit {
    private BenefitType type;
    private BigDecimal value;       // e.g. 10.00 = 10% discount
    private String description;
    private Boolean isActive;
}
