package com.firstclub.membership.controller;

import com.firstclub.membership.dto.request.ChangeTierRequest;
import com.firstclub.membership.dto.request.SubscribeRequest;
import com.firstclub.membership.dto.response.SubscriptionResponse;
import com.firstclub.membership.service.SubscriptionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/subscriptions")
@RequiredArgsConstructor
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    // POST /subscriptions
    // @Valid triggers bean validation on SubscribeRequest —
    // missing fields return 400 before the service is even called
    @PostMapping
    public ResponseEntity<SubscriptionResponse> subscribe(
            @Valid @RequestBody SubscribeRequest request) {
        // userId comes from JWT, not the request body
        request.setUserId(getCurrentUserId());
        return ResponseEntity
                .status(HttpStatus.CREATED)   // 201, not 200 — we created a resource
                .body(subscriptionService.subscribe(request));
    }

    @GetMapping("/me")
    public ResponseEntity<SubscriptionResponse> getMySubscription() {
        return ResponseEntity.ok(
                subscriptionService.getActiveSubscription(getCurrentUserId())
        );
    }


    // PATCH /subscriptions/tier — partial update, not a full replace
    // PATCH is correct here because we're changing one field (tier), not the whole resource
    @PatchMapping("/tier")
    public ResponseEntity<SubscriptionResponse> changeTier(
            @Valid @RequestBody ChangeTierRequest request) {
        request.setUserId(getCurrentUserId());
        return ResponseEntity.ok(subscriptionService.changeTier(request));
    }

    @DeleteMapping("/me")
    public ResponseEntity<SubscriptionResponse> cancel() {
        return ResponseEntity.ok(
                subscriptionService.cancelSubscription(getCurrentUserId())
        );
    }

    private String getCurrentUserId() {
        return (String) SecurityContextHolder.getContext()
                .getAuthentication().getPrincipal();
    }
}
