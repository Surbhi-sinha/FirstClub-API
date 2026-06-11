package com.firstclub.membership.controller;

import com.firstclub.membership.dto.response.PlanResponse;
import com.firstclub.membership.service.MembershipPlanService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;


@RestController
@RequestMapping("/plans")
@RequiredArgsConstructor
public class MembershipPlanController {
    private final MembershipPlanService planService;   // depends on the INTERFACE, not the impl

    @GetMapping
    public ResponseEntity<List<PlanResponse>> getAllPlans() {
        return ResponseEntity.ok(planService.getAllActivePlans());
    }

    @GetMapping("/{id}")
    public ResponseEntity<PlanResponse> getPlan(@PathVariable String id) {
        return ResponseEntity.ok(planService.getPlanById(id));
    }
}
