package com.firstclub.membership.scheduler;

import com.firstclub.membership.enums.SubscriptionStatus;
import com.firstclub.membership.entity.Subscription;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class MembershipScheduler {

    private final MongoTemplate mongoTemplate;  // using MongoTemplate to avoid the bug

    // Runs every hour (3,600,000 ms)
    // Finds all subscriptions that are still ACTIVE but whose endDate
    // has passed, and marks them EXPIRED
    // fixedDelay means: wait 1 hour AFTER the previous run finishes
    // (safer than fixedRate which could pile up if a run takes long)
    @Scheduled(fixedDelay = 3600000)
    public void expireSubscriptions() {
        log.info("Running subscription expiry job at {}", LocalDateTime.now());

        // Find all active subscriptions whose end date is in the past
        Query query = new Query(
                Criteria.where("status").is(SubscriptionStatus.ACTIVE.name())
                        .and("endDate").lt(LocalDateTime.now())
        );
        List<Subscription> expired = mongoTemplate.find(query, Subscription.class);

        if (expired.isEmpty()) {
            log.info("Expiry job: no subscriptions to expire");
            return;
        }

        // Bulk update: mark all as EXPIRED in one operation
        // More efficient than loading and saving each one individually
        Update update = new Update()
                .set("status", SubscriptionStatus.EXPIRED.name())
                .set("updatedAt", LocalDateTime.now());

        mongoTemplate.updateMulti(query, update, Subscription.class);
        log.info("Expiry job: expired {} subscriptions", expired.size());
    }
}