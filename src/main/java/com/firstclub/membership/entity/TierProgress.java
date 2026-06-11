// entity/TierProgress.java
package com.firstclub.membership.entity;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.LocalDate;

//TierProgress tracks what a user is earning toward their tier. It's a separate document because it changes for different reasons than a subscription does:
@Document(collection = "tier_progress")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class TierProgress {

    @Id
    private String id;

    private String userId;

    private Integer orderCount;            // orders this month
    private Double totalMonthlySpend;      // spend this month
    private Boolean isInSpecialCohort;     // VIP cohort → auto top tier
    private LocalDate lastResetDate;       // when monthly counters were last reset

    private String currentTierId;          // reference to their current MembershipTier

    @Version
    private Long version;                  // optimistic lock here too
}