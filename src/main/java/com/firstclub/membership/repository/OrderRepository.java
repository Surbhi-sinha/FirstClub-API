package com.firstclub.membership.repository;

import com.firstclub.membership.entity.Order;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;

public interface OrderRepository extends MongoRepository<Order, String> {

    // Returns the most recent N orders for a user, newest first
    List<Order> findTop5ByUserIdOrderByPlacedAtDesc(String userId);
}
