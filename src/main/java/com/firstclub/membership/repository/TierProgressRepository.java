// repository/TierProgressRepository.java
package com.firstclub.membership.repository;

import com.firstclub.membership.entity.TierProgress;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.Optional;

public interface TierProgressRepository extends MongoRepository<TierProgress, String> {
    Optional<TierProgress> findByUserId(String userId);
}