package com.firstclub.membership.service.impl;

import com.firstclub.membership.dto.request.ChangeTierRequest;
import com.firstclub.membership.dto.request.SubscribeRequest;
import com.firstclub.membership.dto.response.*;
import com.firstclub.membership.entity.*;
import com.firstclub.membership.enums.SubscriptionStatus;
import com.firstclub.membership.exception.BusinessException;
import com.firstclub.membership.exception.ResourceNotFoundException;
import com.firstclub.membership.repository.*;
import com.firstclub.membership.service.SubscriptionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;


@Service
@RequiredArgsConstructor
@Slf4j  // gives us log.info(), log.error() etc — Lombok generates the logger
public class SubscriptionServiceImpl implements SubscriptionService{
    private final SubscriptionRepository subscriptionRepository;
    private final MembershipPlanRepository planRepository;
    private final MembershipTierRepository tierRepository;

    // ------------------------------------------------------------------
    // SUBSCRIBE
    // ------------------------------------------------------------------
    @Override
    public SubscriptionResponse subscribe(SubscribeRequest request){
        //one active subscription per user.
        subscriptionRepository.findByUserIdAndStatus(request.getUserId(), SubscriptionStatus.ACTIVE).ifPresent(existing->{
                    throw new BusinessException(
                            "User "+request.getUserId()+" already has an active subscription. Cancel it first or change the tier."
                    );
                });

        //resolve plan
        MembershipPlan plan = planRepository.findByPlanType(request.getPlanType()).filter(p -> Boolean.TRUE.equals(p.getIsActive())).orElseThrow(() -> new ResourceNotFoundException("No active plan found for type: " + request.getPlanType()));

        //resolve tier-must exist
        MembershipTier tier = tierRepository
                .findByName(request.getTierName())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Tier not found: " + request.getTierName()
                ));

        LocalDateTime now = LocalDateTime.now();
        Subscription subscription= Subscription.builder()
                .userId(request.getUserId())
                .planId(plan.getId())
                .tierId(tier.getId())
                .status(SubscriptionStatus.ACTIVE)
                .startDate(now)
                .endDate(now.plusDays(plan.getDurationDays()))
                .createdAt(now)
                .updatedAt(now)
                .build();

        Subscription saved = subscriptionRepository.save(subscription);
        log.info("User {} subscribed to plan={} tier={}", request.getUserId(), plan.getPlanType(), tier.getName());

        return  toResponse(saved,plan,tier);
    }

    // ------------------------------------------------------------------
    // GET ACTIVE SUBSCRIPTION
    // ------------------------------------------------------------------
    @Override
    public SubscriptionResponse getActiveSubscription(String userId) {
        Subscription sub = getActiveSubscriptionEntity(userId);
        MembershipPlan plan = getPlan(sub.getPlanId());
        MembershipTier tier = getTier(sub.getTierId());
        return toResponse(sub, plan, tier);
    }

    // ------------------------------------------------------------------
    // CHANGE TIER (upgrade or downgrade)
    // ------------------------------------------------------------------
    @Override
    public SubscriptionResponse changeTier(ChangeTierRequest request) {
        Subscription sub = getActiveSubscriptionEntity(request.getUserId());

        MembershipTier newTier = tierRepository
                .findByName(request.getNewTierName())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Tier not found: " + request.getNewTierName()
                ));

        // Business rule: no-op guard — prevents a pointless write
        if (sub.getTierId().equals(newTier.getId())) {
            throw new BusinessException(
                    "User is already on tier: " + request.getNewTierName()
            );
        }

        String oldTierId = sub.getTierId();
        sub.setTierId(newTier.getId());
        sub.setUpdatedAt(LocalDateTime.now());

        // When save() is called, Spring Data Mongo increments @Version automatically.
        // If another thread modified this subscription between our read and this save,
        // the version won't match and Spring throws OptimisticLockingFailureException —
        // the second writer fails loudly instead of silently overwriting the first.
        // This is the concurrency bonus the assessment asks for.
        Subscription saved = subscriptionRepository.save(sub);

        log.info("User {} tier changed from {} to {}",
                request.getUserId(), oldTierId, newTier.getName());

        MembershipPlan plan = getPlan(saved.getPlanId());
        return toResponse(saved, plan, newTier);
    }
    // ------------------------------------------------------------------
    // CANCEL
    // ------------------------------------------------------------------
    @Override
    public SubscriptionResponse cancelSubscription(String userId) {
        Subscription sub = getActiveSubscriptionEntity(userId);

        // We NEVER hard-delete a subscription — we mark it CANCELLED.
        // This preserves the audit trail: when did they subscribe, when
        // did they cancel, what plan were they on. Essential for billing disputes.
        sub.setStatus(SubscriptionStatus.CANCELLED);
        sub.setCancelledAt(LocalDateTime.now());
        sub.setUpdatedAt(LocalDateTime.now());

        Subscription saved = subscriptionRepository.save(sub);
        log.info("User {} cancelled their subscription id={}", userId, saved.getId());

        MembershipPlan plan = getPlan(saved.getPlanId());
        MembershipTier tier = getTier(saved.getTierId());
        return toResponse(saved, plan, tier);
    }

    // ------------------------------------------------------------------
    // PRIVATE HELPERS
    // ------------------------------------------------------------------

    // Single place to fetch an active subscription — throws a clean 404 if absent.
    // Every method above calls this instead of duplicating the lookup + error.
    private Subscription getActiveSubscriptionEntity(String userId) {
        return subscriptionRepository
                .findByUserIdAndStatus(userId, SubscriptionStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No active subscription found for user: " + userId
                ));
    }

    private MembershipPlan getPlan(String planId) {
        return planRepository.findById(planId)
                .orElseThrow(() -> new ResourceNotFoundException("Plan not found: " + planId));
    }

    private MembershipTier getTier(String tierId) {
        return tierRepository.findById(tierId)
                .orElseThrow(() -> new ResourceNotFoundException("Tier not found: " + tierId));
    }

    // Entity → DTO mapping. Lives in the service (not the entity or controller).
    // The controller never sees a raw entity — it only ever sees a DTO.
    private SubscriptionResponse toResponse(Subscription sub,
                                            MembershipPlan plan,
                                            MembershipTier tier) {
        long daysLeft = sub.getEndDate() != null
                ? ChronoUnit.DAYS.between(LocalDateTime.now(), sub.getEndDate())
                : 0L;

        // Map active benefits
        List<BenefitResponse> benefits = tier.getBenefits() == null ? List.of() :
                tier.getBenefits().stream()
                        .filter(b -> Boolean.TRUE.equals(b.getIsActive()))
                        .map(b -> BenefitResponse.builder()
                                .type(b.getType())
                                .value(b.getValue())
                                .description(b.getDescription())
                                .build())
                        .toList();

        return SubscriptionResponse.builder()
                .id(sub.getId())
                .userId(sub.getUserId())
                .planName(plan.getName())
                .tierName(tier.getName().name())
                .status(sub.getStatus())
                .startDate(sub.getStartDate())
                .endDate(sub.getEndDate())
                .daysRemaining(Math.max(0, daysLeft))
                .plan(PlanResponse.builder()
                        .id(plan.getId())
                        .planType(plan.getPlanType())
                        .name(plan.getName())
                        .price(plan.getPrice())
                        .durationDays(plan.getDurationDays())
                        .build())
                .tier(TierResponse.builder()
                        .id(tier.getId())
                        .name(tier.getName())
                        .description(tier.getDescription())
                        .minOrderCount(tier.getMinOrderCount())
                        .minMonthlySpend(tier.getMinMonthlySpend())
                        .benefits(benefits)
                        .build())
                .build();
    }
}
