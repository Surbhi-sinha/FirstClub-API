// repository/MembershipPlanRepository.java
package com.firstclub.membership.repository;

import com.firstclub.membership.entity.MembershipPlan;
import com.firstclub.membership.enums.PlanType;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.Optional;

public interface MembershipPlanRepository extends MongoRepository<MembershipPlan, String> {
    Optional<MembershipPlan> findByPlanType(PlanType planType);
    List<MembershipPlan> findByIsActiveTrue();
}