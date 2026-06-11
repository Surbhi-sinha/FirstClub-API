package com.firstclub.membership.service;

import com.firstclub.membership.dto.request.ChangeTierRequest;
import com.firstclub.membership.dto.request.SubscribeRequest;
import com.firstclub.membership.dto.response.SubscriptionResponse;

public interface SubscriptionService {
    // Creates a new subscription — enforces no duplicate active subs
    SubscriptionResponse subscribe(SubscribeRequest request);

    // Gets the user's current active subscription
    SubscriptionResponse getActiveSubscription(String userId);

    // Changes only the tier — plan and dates stay the same
    SubscriptionResponse changeTier(ChangeTierRequest request);

    // Marks the subscription CANCELLED — does not delete it (audit trail)
    SubscriptionResponse cancelSubscription(String userId);
}
