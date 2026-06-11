package com.firstclub.membership.service.impl;

import com.firstclub.membership.dto.response.*;
import com.firstclub.membership.entity.MembershipPlan;
import com.firstclub.membership.entity.MembershipTier;
import com.firstclub.membership.exception.ResourceNotFoundException;
import com.firstclub.membership.repository.MembershipPlanRepository;
import com.firstclub.membership.repository.MembershipTierRepository;
import com.firstclub.membership.service.MembershipPlanService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;


@Service
@RequiredArgsConstructor            // generates the constructor → Spring injects the two repos
public class MembershipPlanServiceImpl implements MembershipPlanService {
    private final MembershipPlanRepository planRepository;
    private final MembershipTierRepository tierRepository;

    @Override
    public List<PlanResponse> getAllActivePlans(){
        return planRepository.findByIsActiveTrue().stream()
                .map(this::toPlanResponse).toList();
    }

    @Override
    public PlanResponse getPlanById(String id) {
        return planRepository.findById(id)
                .map(this::toPlanResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Plan not found: " + id));
    }

    // --- entity → DTO mapping (kept here, not in the entity or controller) ---

    private PlanResponse toPlanResponse(MembershipPlan plan){
        // Resolve the referenced tier ids into full tier documents, then to DTOs
        List<TierResponse> tiers = tierRepository.findAllById(plan.getSupportedTierIds())
                .stream().map(this::toTierResponse).toList();

        return PlanResponse.builder()
                .id(plan.getId())
                .planType(plan.getPlanType())
                .name(plan.getName())
                .price(plan.getPrice())
                .durationDays(plan.getDurationDays())
                .supportedTiers(tiers)
                .build();
    }
    private TierResponse toTierResponse(MembershipTier tier) {
        List<BenefitResponse> benefits = tier.getBenefits() == null ? List.of() :
                tier.getBenefits().stream()
                        .filter(b -> Boolean.TRUE.equals(b.getIsActive()))   // only active benefits
                        .map(b -> BenefitResponse.builder()
                                .type(b.getType())
                                .value(b.getValue())
                                .description(b.getDescription())
                                .build())
                        .toList();

        return TierResponse.builder()
                .id(tier.getId())
                .name(tier.getName())
                .description(tier.getDescription())
                .minOrderCount(tier.getMinOrderCount())
                .minMonthlySpend(tier.getMinMonthlySpend())
                .benefits(benefits)
                .build();
    }
}
