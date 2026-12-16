package com.harvesthub;

import com.harvesthub.db.DatabaseSetup;
import com.harvesthub.model.Product;
import com.harvesthub.model.User;
import com.harvesthub.service.AuthService;
import com.harvesthub.service.OrderService;
import com.harvesthub.service.OrderWorker;
import com.harvesthub.service.ProductService;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

public class Main {
    private static final Scanner sc = new Scanner(System.in);
    private static final AuthService authService = new AuthService();
    private static final ProductService productService = new ProductService();
    private static final OrderService orderService = new OrderService();
    private static final Map<Integer, Integer> cart = new HashMap<>();

    public static void main(String[] args) {
        DatabaseSetup.initializeDatabase();

        while (true) {
            System.out.println("\n========================================");
            System.out.println("              HARVEST HUB");
            System.out.println("     Farmer to Consumer Marketplace");
            System.out.println("========================================");
            System.out.println("1. Customer Login");
            System.out.println("2. Farmer Login");
            System.out.println("3. Register as Customer");
            System.out.println("4. Register as Farmer");
            System.out.println("5. Exit");

            int choice = readInt("Enter your choice: ");

            try {
                switch (choice) {
                    case 1 -> login("CUSTOMER");
                    case 2 -> login("FARMER");
                    case 3 -> register("CUSTOMER");
                    case 4 -> register("FARMER");
                    case 5 -> {
                        System.out.println("Thank you for using Harvest Hub!");
                        sc.close();
                        return;
                    }
                    default -> System.out.println("Invalid choice. Try again.");
                }
            } catch (SQLException e) {
                System.out.println("Database error: " + e.getMessage());
            }
        }
    }

    private static void register(String role) throws SQLException {
        System.out.println("\n--- " + role + " REGISTRATION ---");
        String name = readText("Enter name: ");
        String email = readText("Enter email: ");
        String password = readText("Enter password: ");

        if (name.isBlank() || email.isBlank() || password.isBlank()) {
            System.out.println("All fields are required.");
            return;
        }

        if (authService.register(name, email, password, role)) {
            System.out.println(role + " registration successful!");
        }
    }

    private static void login(String role) throws SQLException {
        System.out.println("\n--- " + role + " LOGIN ---");
        String email = readText("Email: ");
        String password = readText("Password: ");

        User user = authService.login(email, password, role);
        if (user == null) {
            System.out.println("Invalid credentials or incorrect account type.");
            return;
        }

        System.out.println("Welcome, " + user.getName() + "!");
        if (role.equals("FARMER")) {
            farmerMenu(user);
        } else {
            customerMenu(user);
        }
    }

    private static void farmerMenu(User farmer) throws SQLException {
        while (true) {
            System.out.println("\n------- FARMER DASHBOARD -------");
            System.out.println("1. Add New Product");
            System.out.println("2. View My Products");
            System.out.println("3. Search My Products");
            System.out.println("4. Update Product");
            System.out.println("5. Delete Product");
            System.out.println("6. View Received Orders");
            System.out.println("7. Logout");

            int choice = readInt("Enter choice: ");
            switch (choice) {
                case 1 -> addProduct(farmer.getUserId());
                case 2 -> showProducts(productService.getFarmerProducts(farmer.getUserId()));
                case 3 -> searchProducts();
                case 4 -> updateProduct(farmer.getUserId());
                case 5 -> deleteProduct(farmer.getUserId());
                case 6 -> orderService.showFarmerOrders(farmer.getUserId());
                case 7 -> {
                    return;
                }
                default -> System.out.println("Invalid choice.");
            }
        }
    }

    private static void customerMenu(User customer) throws SQLException {
        while (true) {
            System.out.println("\n------ CUSTOMER DASHBOARD ------");
            System.out.println("1. View All Products");
            System.out.println("2. Search Products");
            System.out.println("3. Sort Products by Price");
            System.out.println("4. Add Product to Cart");
            System.out.println("5. View Cart");
            System.out.println("6. Remove Item from Cart");
            System.out.println("7. Place Order");
            System.out.println("8. View My Orders");
            System.out.println("9. Logout");

            int choice = readInt("Enter choice: ");
            switch (choice) {
                case 1 -> showProducts(productService.getAllProducts());
                case 2 -> searchProducts();
                case 3 -> showProducts(productService.sortByPrice());
                case 4 -> addToCart();
                case 5 -> viewCart();
                case 6 -> removeFromCart();
                case 7 -> checkout(customer.getUserId());
                case 8 -> orderService.showCustomerOrders(customer.getUserId());
                case 9 -> {
                    cart.clear();
                    return;
                }
                default -> System.out.println("Invalid choice.");
            }
        }
    }

    private static void addProduct(int farmerId) throws SQLException {
        String name = readText("Product name: ");
        String category = readText("Category: ");
        double price = readDouble("Price per unit: ");
        int stock = readInt("Available quantity: ");

        if (name.isBlank() || price <= 0 || stock < 0) {
            System.out.println("Enter a valid name, positive price and non-negative stock.");
            return;
        }

        if (productService.addProduct(farmerId, name, category, price, stock)) {
            System.out.println("Product added successfully.");
        }
    }

    private static void updateProduct(int farmerId) throws SQLException {
        int id = readInt("Product ID to update: ");
        String name = readText("New product name: ");
        String category = readText("New category: ");
        double price = readDouble("New price: ");
        int stock = readInt("New stock: ");

        if (price <= 0 || stock < 0) {
            System.out.println("Invalid price or stock.");
            return;
        }

        if (productService.updateProduct(id, farmerId, name, category, price, stock)) {
            System.out.println("Product updated.");
        } else {
            System.out.println("Product not found or does not belong to you.");
        }
    }

    private static void deleteProduct(int farmerId) throws SQLException {
        int id = readInt("Product ID to delete: ");
        if (productService.deleteProduct(id, farmerId)) {
            System.out.println("Product deleted.");
        } else {
            System.out.println("Product not found or does not belong to you.");
        }
    }

    private static void searchProducts() throws SQLException {
        String keyword = readText("Enter product name or category: ");
        showProducts(productService.searchProducts(keyword));
    }

    private static void addToCart() throws SQLException {
        showProducts(productService.getAllProducts());
        int productId = readInt("Enter product ID: ");
        int quantity = readInt("Enter quantity: ");

        if (quantity <= 0) {
            System.out.println("Quantity must be greater than zero.");
            return;
        }

        boolean found = false;
        for (Product product : productService.getAllProducts()) {
            if (product.getProductId() == productId) {
                found = true;
                if (product.getStock() < quantity) {
                    System.out.println("Not enough stock available.");
                } else {
                    cart.put(productId, cart.getOrDefault(productId, 0) + quantity);
                    System.out.println("Product added to cart.");
                }
                break;
            }
        }
        if (!found)
            System.out.println("Product not found.");
    }

    private static void viewCart() throws SQLException {
        if (cart.isEmpty()) {
            System.out.println("Your cart is empty.");
            return;
        }

        double total = 0;
        System.out.println("\nPRODUCT                 QTY     PRICE");
        List<Product> products = productService.getAllProducts();
        for (Product product : products) {
            if (cart.containsKey(product.getProductId())) {
                int quantity = cart.get(product.getProductId());
                double amount = product.getPrice() * quantity;
                total += amount;
                System.out.printf("%-23s %-7d Rs.%.2f%n",
                        product.getProductName(), quantity, amount);
            }
        }
        System.out.printf("Cart total: Rs. %.2f%n", total);
    }

    private static void removeFromCart() {
        int productId = readInt("Product ID to remove: ");
        if (cart.remove(productId) != null) {
            System.out.println("Item removed from cart.");
        } else {
            System.out.println("That item is not in your cart.");
        }
    }

    private static void checkout(int customerId) {
        if (cart.isEmpty()) {
            System.out.println("Your cart is empty.");
            return;
        }

        Map<Integer, Integer> orderCart = new HashMap<>(cart);
        Thread orderThread = new Thread(
                new OrderWorker(orderService, customerId, orderCart),
                "Order-Processing-Thread");

        orderThread.start();
        try {
            orderThread.join();
            cart.clear();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println("Checkout was interrupted.");
        }
    }

    private static void showProducts(List<Product> products) {
        if (products.isEmpty()) {
            System.out.println("No products found.");
            return;
        }

        System.out.println("\nID    PRODUCT              CATEGORY        PRICE       STOCK");
        for (Product product : products) {
            System.out.println(product);
        }
    }

    private static String readText(String message) {
        System.out.print(message);
        return sc.nextLine().trim();
    }

    private static int readInt(String message) {
        while (true) {
            try {
                System.out.print(message);
                return Integer.parseInt(sc.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid whole number.");
            }
        }
    }

    private static double readDouble(String message) {
        while (true) {
            try {
                System.out.print(message);
                return Double.parseDouble(sc.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid number.");
            }
        }
    }
}
