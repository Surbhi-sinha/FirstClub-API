package com.firstclub.membership.service;

import com.firstclub.membership.dto.request.RecordOrderRequest;
import com.firstclub.membership.dto.response.OrderHistoryResponse;
import com.firstclub.membership.dto.response.TierProgressResponse;
import java.util.List;

public interface TierEvaluationService {
    TierProgressResponse recordOrder(RecordOrderRequest request);
    TierProgressResponse getProgress(String userId);
    List<OrderHistoryResponse> getRecentOrders(String userId);
}
