
package com.firstclub.membership.entity;

import com.firstclub.membership.enums.PlanType;
import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import java.math.BigDecimal;
import java.util.List;

@Document(collection = "membership_plans")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class MembershipPlan {

    @Id
    private String id;

    private PlanType planType;             // MONTHLY, QUARTERLY, YEARLY
    private String name;
    private BigDecimal price;
    private Integer durationDays;
    private Boolean isActive;

    private List<String> supportedTierIds; // REFERENCES tier documents by id
}