package com.firstclub.membership.entity;

import com.firstclub.membership.enums.SubscriptionStatus;
import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version; // Mongo optimistic-lock annotation
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.LocalDateTime;


// Subscription records what a user bought
@Document(collection = "subscriptions")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Subscription {
    @Id
    private String id;

    private  String userId;

    private String planId; // references to a MembershipPlan document
    private String tierId; // reference to a MembershipTier document

    private SubscriptionStatus status;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private LocalDateTime cancelledAt;


    // Concurrency guard: if two threads update the same subscription at once,
    // the second save fails instead of silently overwriting the first.
    @Version
    private Long version;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
