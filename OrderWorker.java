package com.harvesthub.service;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

public class OrderWorker implements Runnable {
    private final OrderService orderService;
    private final int customerId;
    private final Map<Integer, Integer> cart;
    private boolean successful;

    public OrderWorker(OrderService orderService, int customerId,
                       Map<Integer, Integer> cart) {
        this.orderService = orderService;
        this.customerId = customerId;
        this.cart = new HashMap<>(cart);
    }

    @Override
    public void run() {
        System.out.println("Order worker started: " + Thread.currentThread().getName());
        try {
            successful = orderService.placeOrder(customerId, cart);
        } catch (SQLException e) {
            System.out.println("Could not process order: " + e.getMessage());
            successful = false;
        }
    }

    public boolean isSuccessful() {
        return successful;
    }
}
