package com.firstclub.membership.service.impl;

import com.firstclub.membership.dto.request.RecordOrderRequest;
import com.firstclub.membership.dto.response.OrderHistoryResponse;
import com.firstclub.membership.dto.response.TierProgressResponse;
import com.firstclub.membership.entity.MembershipTier;
import com.firstclub.membership.entity.Order;
import com.firstclub.membership.entity.TierProgress;
import com.firstclub.membership.entity.Subscription;
import com.firstclub.membership.enums.SubscriptionStatus;
import com.firstclub.membership.enums.TierName;
import com.firstclub.membership.exception.ResourceNotFoundException;
import com.firstclub.membership.repository.MembershipTierRepository;
import com.firstclub.membership.repository.OrderRepository;
import com.firstclub.membership.repository.SubscriptionRepository;
import com.firstclub.membership.repository.TierProgressRepository;
import com.firstclub.membership.service.TierEvaluationService;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class TierEvaluationServiceImpl implements TierEvaluationService {
    private final TierProgressRepository progressRepository;
    private final MembershipTierRepository tierRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final OrderRepository orderRepository;
    private final MongoTemplate mongoTemplate;

    // ------------------------------------------------------------------
    // RECORD ORDER — the main entry point from checkout
    // ------------------------------------------------------------------
    @Override
    public TierProgressResponse recordOrder(RecordOrderRequest request) {

        // Find or create the user's progress document
        // If this is their first order ever, we create a fresh one
        TierProgress progress = progressRepository
                .findByUserId(request.getUserId())
                .orElseGet(() -> TierProgress.builder()
                        .userId(request.getUserId())
                        .orderCount(0)
                        .totalMonthlySpend(0.0)
                        .isInSpecialCohort(false)
                        .lastResetDate(LocalDate.now())
                        .build());

        // Monthly reset logic:
        // If we're in a new month compared to the last reset date,
        // wipe the counters. This means tier evaluation is always based
        // on the CURRENT month's activity, not all-time.
        // e.g. a user who ordered 20 times in January starts fresh in February.
        if (isNewMonth(progress.getLastResetDate())) {
            log.info("Monthly reset for user {}", request.getUserId());
            progress.setOrderCount(0);
            progress.setTotalMonthlySpend(0.0);
            progress.setLastResetDate(LocalDate.now());
        }

        // Persist the raw order document for order history
        orderRepository.save(Order.builder()
                .userId(request.getUserId())
                .amount(request.getOrderAmount())
                .placedAt(java.time.LocalDateTime.now())
                .build());

        // Update counters with this new order
        progress.setOrderCount(progress.getOrderCount() + 1);
        progress.setTotalMonthlySpend(
                progress.getTotalMonthlySpend() + request.getOrderAmount()
        );

        // Re-evaluate which tier this user deserves based on new counters
        // The criteria come from the DB, not hardcoded here — that's the extensibility
        MembershipTier earnedTier = evaluateTier(progress);
        progress.setCurrentTierId(earnedTier.getId());

        TierProgress saved = progressRepository.save(progress);

        // If the user has an active subscription and their tier changed,
        // auto-upgrade the subscription tier too
        syncSubscriptionTier(request.getUserId(), earnedTier);

        log.info("User {} recorded order ₹{} — now on tier {} (orders={}, spend={})",
                request.getUserId(), request.getOrderAmount(),
                earnedTier.getName(), saved.getOrderCount(), saved.getTotalMonthlySpend());

        return toResponse(saved, earnedTier);
    }
    // ------------------------------------------------------------------
    // GET PROGRESS
    // ------------------------------------------------------------------
    @Override
    public TierProgressResponse getProgress(String userId) {
        TierProgress progress = progressRepository.findByUserId(userId)
                .orElse(null);

        if (progress == null || progress.getCurrentTierId() == null) {
            // No orders placed yet — return a zero-progress Silver baseline
            MembershipTier silver = tierRepository.findByName(TierName.SILVER)
                    .orElseThrow(() -> new ResourceNotFoundException("Silver tier not configured"));
            TierProgress empty = TierProgress.builder()
                    .userId(userId)
                    .orderCount(0)
                    .totalMonthlySpend(0.0)
                    .isInSpecialCohort(false)
                    .lastResetDate(LocalDate.now())
                    .currentTierId(silver.getId())
                    .build();
            return toResponse(empty, silver);
        }

        MembershipTier tier = getTierById(progress.getCurrentTierId());
        return toResponse(progress, tier);
    }

    // ------------------------------------------------------------------
    // GET RECENT ORDERS
    // ------------------------------------------------------------------
    @Override
    public List<OrderHistoryResponse> getRecentOrders(String userId) {
        return orderRepository.findTop5ByUserIdOrderByPlacedAtDesc(userId)
                .stream()
                .map(o -> OrderHistoryResponse.builder()
                        .id(o.getId())
                        .amount(o.getAmount())
                        .placedAt(o.getPlacedAt())
                        .build())
                .collect(Collectors.toList());
    }

    // ------------------------------------------------------------------
    // PRIVATE: THE CONFIGURABLE TIER EVALUATION LOGIC
    // ------------------------------------------------------------------

    // The evaluation order: cohort check first (VIP override), then tiers
    // from highest to lowest. First tier whose threshold is met wins.
    private MembershipTier evaluateTier(TierProgress progress){
        // special cohort members always get the Platinum, regardless of spend
        if(Boolean.TRUE.equals(progress.getIsInSpecialCohort())){
            return tierRepository.findByName(TierName.PLATINUM).orElseThrow(()-> new ResourceNotFoundException("Platinum tier not configured"));
        }

        // Load all tiers from DB, sort highest to lowest by order threshold
        // Then return the first (highest) tier whose criteria this user meets
        // This loop automatically handles any number of tiers — add a new tier
        // to the DB, and it's evaluated here with zero code changes
        List<MembershipTier> allTiers = tierRepository.findAll();
        allTiers.sort(Comparator.comparingInt(t->t.getMinOrderCount() == null ? 0 : t.getMinOrderCount()));

        // Reverse to go highest → lowest
        java.util.Collections.reverse(allTiers);

        for (MembershipTier tier : allTiers) {
            if (meetsThreshold(progress, tier)) {
                return tier;
            }
        }

        // Default: Silver (entry level, everyone qualifies)
        return tierRepository.findByName(TierName.SILVER)
                .orElseThrow(() -> new ResourceNotFoundException("Silver tier not configured"));
    }

    // A user meets a tier's threshold if they hit EITHER the order count
    // OR the monthly spend target — whichever is easier for them
    private boolean meetsThreshold(TierProgress progress, MembershipTier tier){
        boolean meetsOrders = tier.getMinOrderCount() != null
                && progress.getOrderCount() >= tier.getMinOrderCount();

        boolean meetsSpend = tier.getMinMonthlySpend() != null
                && progress.getTotalMonthlySpend() >= tier.getMinMonthlySpend();

        return meetsOrders || meetsSpend;
    }

    // Auto-sync the subscription tier when a user earns a higher tier
    private void syncSubscriptionTier(String userId, MembershipTier earnedTier) {
        Query query = new Query(
                Criteria.where("userId").is(userId)
                        .and("status").is(SubscriptionStatus.ACTIVE.name())
        );
        Subscription activeSub = mongoTemplate.findOne(query, Subscription.class);

        if (activeSub != null && !activeSub.getTierId().equals(earnedTier.getId())) {
            // Update only the tierId field — leave everything else untouched
            // This is an atomic field-level update, safer than loading and saving
            // the whole document when we only need to change one field
            Query updateQuery = new Query(Criteria.where("_id").is(activeSub.getId()));
            Update update = new Update()
                    .set("tierId", earnedTier.getId())
                    .set("updatedAt", java.time.LocalDateTime.now());
            mongoTemplate.updateFirst(updateQuery, update, Subscription.class);

            log.info("Auto-synced subscription tier for user {} to {}",
                    userId, earnedTier.getName());
        }
    }

    private boolean isNewMonth(LocalDate lastResetDate) {
        if (lastResetDate == null) return true;
        LocalDate now = LocalDate.now();
        return now.getYear() != lastResetDate.getYear()
                || now.getMonthValue() != lastResetDate.getMonthValue();
    }

    private MembershipTier getTierById(String tierId) {
        return tierRepository.findById(tierId)
                .orElseThrow(() -> new ResourceNotFoundException("Tier not found: " + tierId));
    }

    // Build the progress response with a helpful hint about the next tier
    private TierProgressResponse toResponse(TierProgress progress, MembershipTier currentTier) {
        String message = buildProgressMessage(progress, currentTier);
        return TierProgressResponse.builder()
                .userId(progress.getUserId())
                .orderCount(progress.getOrderCount())
                .totalMonthlySpend(progress.getTotalMonthlySpend())
                .currentTierName(currentTier.getName().name())
                .message(message)
                .build();
    }
    // Tells the user how far they are from the next tier
    // e.g. "5 more orders or ₹15000 more spend to reach GOLD"
    private String buildProgressMessage(TierProgress progress, MembershipTier currentTier) {
        // Find the next tier above current
        List<MembershipTier> allTiers = tierRepository.findAll();
        allTiers.sort(Comparator.comparingInt(t ->
                t.getMinOrderCount() == null ? 0 : t.getMinOrderCount()
        ));

        int currentIndex = -1;
        for (int i = 0; i < allTiers.size(); i++) {
            if (allTiers.get(i).getId().equals(currentTier.getId())) {
                currentIndex = i;
                break;
            }
        }

        // Already at the top tier
        if (currentIndex == allTiers.size() - 1) {
            return "You're at the top tier — " + currentTier.getName() + "!";
        }

        MembershipTier nextTier = allTiers.get(currentIndex + 1);
        int ordersNeeded = nextTier.getMinOrderCount() == null ? 0
                : Math.max(0, nextTier.getMinOrderCount() - progress.getOrderCount());
        double spendNeeded = nextTier.getMinMonthlySpend() == null ? 0
                : Math.max(0, nextTier.getMinMonthlySpend() - progress.getTotalMonthlySpend());

        return String.format(
                "%d more orders or ₹%.0f more spend this month to reach %s",
                ordersNeeded, spendNeeded, nextTier.getName()
        );
    }
}
