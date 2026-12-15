package com.harvesthub.service;

import com.harvesthub.db.DBConnection;

import java.sql.*;
import java.util.Map;

public class OrderService {
    public synchronized boolean placeOrder(int customerId, Map<Integer, Integer> cart)
            throws SQLException {
        if (cart.isEmpty()) {
            System.out.println("Your cart is empty.");
            return false;
        }

        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);

            try {
                double total = 0;

                for (Map.Entry<Integer, Integer> item : cart.entrySet()) {
                    String checkSql = "SELECT price FROM products WHERE product_id = ?";
                    try (PreparedStatement ps = con.prepareStatement(checkSql)) {
                        ps.setInt(1, item.getKey());
                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next()) {
                                throw new SQLException("Product ID " + item.getKey() + " not found.");
                            }
                            total += rs.getDouble("price") * item.getValue();
                        }
                    }
                }

                String orderSql = "INSERT INTO orders(customer_id, total_amount, status) "
                                + "VALUES (?, ?, 'PLACED')";
                int orderId;

                try (PreparedStatement ps = con.prepareStatement(
                        orderSql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, customerId);
                    ps.setDouble(2, total);
                    ps.executeUpdate();

                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        keys.next();
                        orderId = keys.getInt(1);
                    }
                }

                for (Map.Entry<Integer, Integer> item : cart.entrySet()) {
                    int productId = item.getKey();
                    int quantity = item.getValue();
                    double price;

                    String stockSql = "UPDATE products SET stock = stock - ? "
                                    + "WHERE product_id = ? AND stock >= ?";
                    try (PreparedStatement ps = con.prepareStatement(stockSql)) {
                        ps.setInt(1, quantity);
                        ps.setInt(2, productId);
                        ps.setInt(3, quantity);
                        if (ps.executeUpdate() != 1) {
                            throw new SQLException("Insufficient stock for product ID " + productId);
                        }
                    }

                    String priceSql = "SELECT price FROM products WHERE product_id = ?";
                    try (PreparedStatement ps = con.prepareStatement(priceSql)) {
                        ps.setInt(1, productId);
                        try (ResultSet rs = ps.executeQuery()) {
                            rs.next();
                            price = rs.getDouble("price");
                        }
                    }

                    String itemSql = "INSERT INTO order_items(order_id, product_id, quantity, price) "
                                   + "VALUES (?, ?, ?, ?)";
                    try (PreparedStatement ps = con.prepareStatement(itemSql)) {
                        ps.setInt(1, orderId);
                        ps.setInt(2, productId);
                        ps.setInt(3, quantity);
                        ps.setDouble(4, price);
                        ps.executeUpdate();
                    }
                }

                con.commit();
                System.out.println("Order placed successfully. Order ID: " + orderId);
                System.out.printf("Total amount: Rs. %.2f%n", total);
                return true;

            } catch (SQLException e) {
                con.rollback();
                System.out.println("Order failed: " + e.getMessage());
                return false;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    public void showCustomerOrders(int customerId) throws SQLException {
        String sql = "SELECT order_id, total_amount, status, order_date "
                   + "FROM orders WHERE customer_id=? ORDER BY order_date DESC";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                System.out.println("\nORDER ID   TOTAL        STATUS       DATE");
                while (rs.next()) {
                    System.out.printf("%-10d Rs.%-10.2f %-12s %s%n",
                            rs.getInt("order_id"), rs.getDouble("total_amount"),
                            rs.getString("status"), rs.getTimestamp("order_date"));
                }
            }
        }
    }

    public void showFarmerOrders(int farmerId) throws SQLException {
        String sql = "SELECT o.order_id, u.name AS customer_name, "
                   + "p.product_name, oi.quantity, oi.price, o.status "
                   + "FROM order_items oi "
                   + "JOIN orders o ON oi.order_id=o.order_id "
                   + "JOIN products p ON oi.product_id=p.product_id "
                   + "JOIN users u ON o.customer_id=u.user_id "
                   + "WHERE p.farmer_id=? ORDER BY o.order_date DESC";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, farmerId);
            try (ResultSet rs = ps.executeQuery()) {
                System.out.println("\nORDER   CUSTOMER       PRODUCT          QTY   PRICE      STATUS");
                while (rs.next()) {
                    System.out.printf("%-7d %-14s %-16s %-5d Rs.%-8.2f %s%n",
                            rs.getInt("order_id"), rs.getString("customer_name"),
                            rs.getString("product_name"), rs.getInt("quantity"),
                            rs.getDouble("price"), rs.getString("status"));
                }
            }
        }
    }
}
