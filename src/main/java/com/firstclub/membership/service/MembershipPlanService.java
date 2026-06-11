package com.firstclub.membership.service;

import com.firstclub.membership.dto.response.PlanResponse;
import java.util.List;

//GET /plans
public interface MembershipPlanService {
    List<PlanResponse> getAllActivePlans();
    PlanResponse getPlanById(String id);
}
