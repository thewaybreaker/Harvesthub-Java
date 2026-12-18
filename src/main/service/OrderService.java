package service;

import db.DBConnection;
import java.sql.*;
import java.util.*;

public class OrderService {

    // synchronized prevents two threads using this shared service object
    // from processing orders at the same time inside this application.
  public synchronized boolean placeOrder(int customerId, Map<Integer, Integer> cart)
        throws SQLException {
    if (cart.isEmpty()) {
        System.out.println("Your cart is empty.");
        return false;
    }

    try (Connection con = DBConnection.getConnection()) {
        con.setAutoCommit(false);

        try {
            // 1. Fetch farmer_id + price once, and group cart items by farmerId
            Map<Integer, Map<Integer, Integer>> farmerCarts = new HashMap<>();
            Map<Integer, Double> priceMap = new HashMap<>();

            for (Map.Entry<Integer, Integer> item : cart.entrySet()) {
                int productId = item.getKey();
                int quantity = item.getValue();

                String checkSql = "SELECT farmer_id, price FROM products WHERE product_id = ?";
                try (PreparedStatement ps = con.prepareStatement(checkSql)) {
                    ps.setInt(1, productId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Product ID " + productId + " not found.");
                        }
                        int farmerId = rs.getInt("farmer_id");
                        double price = rs.getDouble("price");

                        priceMap.put(productId, price);
                        if (!farmerCarts.containsKey(farmerId)) {
                            farmerCarts.put(farmerId, new HashMap<>());
                        }
                        farmerCarts.get(farmerId).put(productId, quantity);
                    }
                }
            }

            List<Integer> createdOrderIds = new ArrayList<>();
            double grandTotal = 0;

            // 2. Create one separate order row per farmer inside the SAME transaction
            for (Map.Entry<Integer, Map<Integer, Integer>> farmerEntry : farmerCarts.entrySet()) {
                Map<Integer, Integer> items = farmerEntry.getValue();
                double farmerTotal = 0;

                for (Map.Entry<Integer, Integer> item : items.entrySet()) {
                    farmerTotal += priceMap.get(item.getKey()) * item.getValue();
                }

                String orderSql = "INSERT INTO orders(customer_id, total_amount, status) "
                                + "VALUES (?, ?, 'PENDING')";
                int orderId;

                try (PreparedStatement ps = con.prepareStatement(
                        orderSql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, customerId);
                    ps.setDouble(2, farmerTotal);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("Could not get order ID.");
                        orderId = keys.getInt(1);
                    }
                }

                for (Map.Entry<Integer, Integer> item : items.entrySet()) {
                    int productId = item.getKey();
                    int quantity = item.getValue();
                    double price = priceMap.get(productId);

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

                createdOrderIds.add(orderId);
                grandTotal += farmerTotal;
            }

            // 3. Commit ONLY after every farmer's order and stock update succeeds
            con.commit();
            System.out.println("Order(s) placed successfully. Order ID(s): " + createdOrderIds);
            System.out.printf("Grand total: Rs. %.2f%n", grandTotal);
            System.out.println("Current status: PENDING");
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

    public void showLowStockProducts(int farmerId, int limit) throws SQLException {
        String sql = "SELECT p.product_id, p.product_name, p.stock, u.name AS farmer_name "
                   + "FROM products p JOIN users u ON p.farmer_id = u.user_id "
                   + "WHERE p.farmer_id=? AND p.stock<=? ORDER BY p.stock";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, farmerId);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                System.out.println("\nLOW STOCK PRODUCTS (5 or fewer)");
                boolean found = false;
                while (rs.next()) {
                    found = true;
                    System.out.printf("ID: %d | %-20s | Farmer: %-15s | Remaining stock: %d%n",
                            rs.getInt("product_id"), rs.getString("product_name"),
                            rs.getString("farmer_name"), rs.getInt("stock"));
                }
                if (!found) System.out.println("You have no low-stock products.");
            }
        }
    }

    public boolean updateOrderStatus(int orderId, int farmerId, String newStatus)
            throws SQLException {
        String currentStatus = null;

        try (Connection con = DBConnection.getConnection()) {
            String ownerSql = """
                SELECT o.status,
                       COUNT(oi.item_id) AS item_count,
                       SUM(CASE WHEN p.farmer_id = ? THEN 1 ELSE 0 END) AS farmer_items
                FROM orders o
                JOIN order_items oi ON o.order_id = oi.order_id
                JOIN products p ON oi.product_id = p.product_id
                WHERE o.order_id = ?
                GROUP BY o.order_id, o.status
            """;

            try (PreparedStatement ps = con.prepareStatement(ownerSql)) {
                ps.setInt(1, farmerId);
                ps.setInt(2, orderId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        System.out.println("Order not found.");
                        return false;
                    }
                    if (rs.getInt("item_count") != rs.getInt("farmer_items")) {
                        System.out.println("This order contains products from another farmer.");
                        return false;
                    }
                    currentStatus = rs.getString("status");
                }
            }

            if ("CANCELLED".equals(currentStatus)) {
                System.out.println("This order was cancelled by the customer. Its status cannot be changed.");
                return false;
            }

            String expectedStatus;
            if (newStatus.equals("CONFIRMED")) {
                expectedStatus = "PENDING";
            } else if (newStatus.equals("SHIPPED")) {
                expectedStatus = "CONFIRMED";
            } else if (newStatus.equals("DELIVERED")) {
                expectedStatus = "SHIPPED";
            } else {
                System.out.println("Invalid new status.");
                return false;
            }

            if (!expectedStatus.equals(currentStatus)) {
                System.out.println("Status cannot be changed from " + currentStatus
                        + " to " + newStatus + ".");
                return false;
            }

            String updateSql = "UPDATE orders SET status=? WHERE order_id=? AND status=?";
            try (PreparedStatement ps = con.prepareStatement(updateSql)) {
                ps.setString(1, newStatus);
                ps.setInt(2, orderId);
                ps.setString(3, expectedStatus);
                return ps.executeUpdate() == 1;
            }
        }
    }

    public boolean cancelOrder(int orderId, int customerId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);

            try {
                String lockSql = "SELECT status FROM orders "
                               + "WHERE order_id=? AND customer_id=? FOR UPDATE";
                String status;

                try (PreparedStatement ps = con.prepareStatement(lockSql)) {
                    ps.setInt(1, orderId);
                    ps.setInt(2, customerId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            System.out.println("Order not found.");
                            con.rollback();
                            return false;
                        }
                        status = rs.getString("status");
                    }
                }

                if ("CANCELLED".equals(status)) {
                    System.out.println("This order is already cancelled.");
                    con.rollback();
                    return false;
                }
                if (!"PENDING".equals(status)) {
                    System.out.println("This order cannot be cancelled because the farmer has already "
                            + status.toLowerCase() + " it.");
                    con.rollback();
                    return false;
                }

                String itemsSql = "SELECT product_id, quantity FROM order_items WHERE order_id=?";
                try (PreparedStatement ps = con.prepareStatement(itemsSql)) {
                    ps.setInt(1, orderId);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            String stockSql = "UPDATE products SET stock=stock+? WHERE product_id=?";
                            try (PreparedStatement stockPs = con.prepareStatement(stockSql)) {
                                stockPs.setInt(1, rs.getInt("quantity"));
                                stockPs.setInt(2, rs.getInt("product_id"));
                                stockPs.executeUpdate();
                            }
                        }
                    }
                }

                String updateSql = "UPDATE orders SET status='CANCELLED' "
                                 + "WHERE order_id=? AND customer_id=? AND status='PENDING'";
                try (PreparedStatement ps = con.prepareStatement(updateSql)) {
                    ps.setInt(1, orderId);
                    ps.setInt(2, customerId);
                    if (ps.executeUpdate() != 1) {
                        throw new SQLException("Could not cancel the order.");
                    }
                }

                con.commit();
                System.out.println("Order cancelled. Product stock has been restored.");
                return true;

            } catch (SQLException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    public record ReviewableItem(int orderId, int productId, String productName) { }

    public List<ReviewableItem> showProductsToReview(int customerId) throws SQLException {
        String sql = """
            SELECT o.order_id, p.product_id, p.product_name
            FROM orders o
            JOIN order_items oi ON o.order_id=oi.order_id
            JOIN products p ON oi.product_id=p.product_id
            LEFT JOIN reviews r
                ON r.order_id=o.order_id AND r.product_id=p.product_id
            WHERE o.customer_id=? AND o.status='DELIVERED'
              AND r.review_id IS NULL
            ORDER BY o.order_id, p.product_id
        """;

        List<ReviewableItem> items = new ArrayList<>();

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(new ReviewableItem(
                            rs.getInt("order_id"),
                            rs.getInt("product_id"),
                            rs.getString("product_name")));
                }
            }
        }

        System.out.println("\nPRODUCTS WAITING FOR YOUR REVIEW");
        if (items.isEmpty()) {
            System.out.println("No delivered products are waiting for a review.");
        } else {
            for (ReviewableItem item : items) {
                System.out.printf("Order ID: %d | Product ID: %d | %s%n",
                        item.orderId(), item.productId(), item.productName());
            }
        }
        return items;
    }

    public boolean addReview(int customerId, int orderId, int productId, int rating)
            throws SQLException {
        if (rating < 1 || rating > 5) {
            System.out.println("Rating must be between 1 and 5.");
            return false;
        }

        String checkSql = """
            SELECT o.order_id
            FROM orders o
            JOIN order_items oi ON o.order_id=oi.order_id
            WHERE o.order_id=? AND o.customer_id=?
              AND o.status='DELIVERED' AND oi.product_id=?
        """;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement check = con.prepareStatement(checkSql)) {
            check.setInt(1, orderId);
            check.setInt(2, customerId);
            check.setInt(3, productId);

            try (ResultSet rs = check.executeQuery()) {
                if (!rs.next()) {
                    System.out.println("You can review only a product from your delivered order.");
                    return false;
                }
            }

            String insertSql = "INSERT INTO reviews(order_id, product_id, customer_id, rating) "
                             + "VALUES (?, ?, ?, ?)";
            try (PreparedStatement ps = con.prepareStatement(insertSql)) {
                ps.setInt(1, orderId);
                ps.setInt(2, productId);
                ps.setInt(3, customerId);
                ps.setInt(4, rating);
                ps.executeUpdate();
                System.out.println("Thank you! Your review has been saved.");
                return true;
            } catch (SQLException e) {
                if (e.getErrorCode() == 1062) {
                    System.out.println("You have already reviewed this product for this order.");
                    return false;
                }
                throw e;
            }
        }
    }
}
