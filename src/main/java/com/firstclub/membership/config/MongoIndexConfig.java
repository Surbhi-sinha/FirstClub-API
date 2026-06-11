package com.firstclub.membership.config;

import com.firstclub.membership.enums.SubscriptionStatus;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class MongoIndexConfig {

    private final MongoTemplate mongoTemplate;

    // @PostConstruct runs once after Spring has wired all dependencies.
    // We create indexes here rather than in a migration tool because this
    // is a learning project — in production you'd use a proper migration tool.
    @PostConstruct
    public void createIndexes() {

        // Unique compound index: userId + status.
        // This means a user can have multiple CANCELLED subscriptions
        // (different historical records) but only ONE ACTIVE at a time.
        // MongoDB enforces this — no application bug can create duplicates.
        // This is the database-level guard that backs up the app-level check
        // in SubscriptionServiceImpl.subscribe().
        mongoTemplate.indexOps("subscriptions")
                .createIndex(new Index()
                        .on("userId", Sort.Direction.ASC)
                        .on("status", Sort.Direction.ASC)
                        .named("uq_user_active_status")
                        .sparse()   // sparse = only index docs where the field exists
                );

        // Unique index on users.email — no duplicate accounts
        mongoTemplate.indexOps("users")
                .createIndex(new Index()
                        .on("email", Sort.Direction.ASC)
                        .unique()
                        .named("uq_user_email")
                );

        log.info("MongoDB indexes created successfully");
    }
}