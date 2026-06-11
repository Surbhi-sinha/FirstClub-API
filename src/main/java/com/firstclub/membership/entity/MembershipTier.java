package com.firstclub.membership.entity;

import com.firstclub.membership.enums.TierName;
import lombok.*;
import org.springframework.data.annotation.Id;          // NOTE: springframework, not jakarta
import org.springframework.data.mongodb.core.mapping.Document;
import java.util.List;

@Document(collection = "membership_tiers")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class MembershipTier {

    @Id
    private String id;

    private TierName name;             // SILVER, GOLD, PLATINUM

    private Integer minOrderCount;     // tier criteria — configurable
    private Double minMonthlySpend;
    private Boolean cohortEligible;

    private String description;

    private List<Benefit> benefits;    // EMBEDDED — stored inline in this document
}