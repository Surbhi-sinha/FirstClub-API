package com.firstclub.membership.seeder;

import com.firstclub.membership.entity.*;
import com.firstclub.membership.enums.*;
import com.firstclub.membership.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.util.List;

// inserts plans + tiers on first startup
@Component @RequiredArgsConstructor @Slf4j
public class DataSeeder implements CommandLineRunner {
    private final MembershipTierRepository tierRepo;
    private final MembershipPlanRepository planRepo;

    @Override
    public void run(String... args){
        if (tierRepo.count() > 0) {
            log.info("Data already seeded — skipping.");
            return;
        }
        log.info("Seeding tiers and plans...");

        MembershipTier silver = tierRepo.save(MembershipTier.builder()
                .name(TierName.SILVER)
                .minOrderCount(5).minMonthlySpend(5000.0).cohortEligible(false)
                .description("Entry level — free delivery on orders above ₹500")
                .benefits(List.of(
                        Benefit.builder().type(BenefitType.FREE_DELIVERY)
                                .value(new BigDecimal("500"))
                                .description("Free delivery above ₹500").isActive(true).build()))
                .build());


        MembershipTier gold = tierRepo.save(MembershipTier.builder()
                .name(TierName.GOLD)
                .minOrderCount(10).minMonthlySpend(20000.0).cohortEligible(false)
                .description("Mid tier — 10% discount + free delivery")
                .benefits(List.of(
                        Benefit.builder().type(BenefitType.FREE_DELIVERY)
                                .value(BigDecimal.ZERO).description("Free delivery, all orders").isActive(true).build(),
                        Benefit.builder().type(BenefitType.DISCOUNT_PERCENTAGE)
                                .value(new BigDecimal("10")).description("10% extra discount").isActive(true).build()))
                .build());

        MembershipTier platinum = tierRepo.save(MembershipTier.builder()
                .name(TierName.PLATINUM)
                .minOrderCount(20).minMonthlySpend(50000.0).cohortEligible(true)
                .description("Top tier — 20% discount + priority support")
                .benefits(List.of(
                        Benefit.builder().type(BenefitType.FREE_DELIVERY)
                                .value(BigDecimal.ZERO).description("Free delivery, all orders").isActive(true).build(),
                        Benefit.builder().type(BenefitType.DISCOUNT_PERCENTAGE)
                                .value(new BigDecimal("20")).description("20% extra discount").isActive(true).build(),
                        Benefit.builder().type(BenefitType.PRIORITY_SUPPORT)
                                .value(BigDecimal.ONE).description("Priority support").isActive(true).build(),
                        Benefit.builder().type(BenefitType.EXCLUSIVE_COUPONS)
                                .value(new BigDecimal("3")).description("3 coupons/month").isActive(true).build()))
                .build());

        // All plans support all three tiers — reference them by id
        List<String> allTierIds = List.of(silver.getId(), gold.getId(), platinum.getId());

        planRepo.save(MembershipPlan.builder()
                .planType(PlanType.MONTHLY).name("Monthly Plan")
                .price(new BigDecimal("199")).durationDays(30).isActive(true)
                .supportedTierIds(allTierIds).build());

        planRepo.save(MembershipPlan.builder()
                .planType(PlanType.QUARTERLY).name("Quarterly Plan")
                .price(new BigDecimal("499")).durationDays(90).isActive(true)
                .supportedTierIds(allTierIds).build());

        planRepo.save(MembershipPlan.builder()
                .planType(PlanType.YEARLY).name("Yearly Plan")
                .price(new BigDecimal("999")).durationDays(365).isActive(true)
                .supportedTierIds(allTierIds).build());

        log.info("Seeding complete: {} tiers, {} plans", tierRepo.count(), planRepo.count());
    }
}
