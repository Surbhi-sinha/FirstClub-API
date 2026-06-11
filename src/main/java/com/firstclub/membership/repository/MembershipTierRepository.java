package com.firstclub.membership.repository;

import com.firstclub.membership.entity.MembershipTier;
import com.firstclub.membership.enums.TierName;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.Optional;

public interface MembershipTierRepository extends MongoRepository<MembershipTier, String>{
    Optional<MembershipTier> findByName(TierName name);
}
