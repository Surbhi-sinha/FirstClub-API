package com.firstclub.membership.repository;

import com.firstclub.membership.entity.Subscription;
import com.firstclub.membership.enums.SubscriptionStatus;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;


public interface SubscriptionRepository extends MongoRepository<Subscription, String>{

    // A user's current subscription in a given status (used to find their ACTIVE one)
    Optional<Subscription> findByUserIdAndStatus(String userId, SubscriptionStatus status);

    // Active subscriptions whose end date has passed — the scheduler uses this to expire them
    List<Subscription> findByStatusAndEndDateBefore(SubscriptionStatus status, LocalDateTime time);

}
