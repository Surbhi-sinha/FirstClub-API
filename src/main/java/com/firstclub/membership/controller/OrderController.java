package com.firstclub.membership.controller;

import com.firstclub.membership.dto.request.RecordOrderRequest;
import com.firstclub.membership.dto.response.OrderHistoryResponse;
import com.firstclub.membership.dto.response.TierProgressResponse;
import com.firstclub.membership.service.TierEvaluationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
public class OrderController {

    private final TierEvaluationService tierEvaluationService;

    // POST /orders — simulates a completed order from checkout
    // In production this would be triggered by an order service event
    @PostMapping
    public ResponseEntity<TierProgressResponse> recordOrder(
            @Valid @RequestBody RecordOrderRequest request) {
        return ResponseEntity.ok(tierEvaluationService.recordOrder(request));
    }

    // GET /orders/progress/{userId} — see where a user stands toward next tier
    @GetMapping("/progress/{userId}")
    public ResponseEntity<TierProgressResponse> getProgress(
            @PathVariable String userId) {
        return ResponseEntity.ok(tierEvaluationService.getProgress(userId));
    }

    // GET /orders/recent/{userId} — last 5 orders for the dashboard history panel
    @GetMapping("/recent/{userId}")
    public ResponseEntity<List<OrderHistoryResponse>> getRecentOrders(
            @PathVariable String userId) {
        return ResponseEntity.ok(tierEvaluationService.getRecentOrders(userId));
    }
}