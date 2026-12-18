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
            System.out.println("\\n========================================");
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
        System.out.println("\\n--- " + role + " REGISTRATION ---");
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
        System.out.println("\\n--- " + role + " LOGIN ---");
        String email = readText("Email: ");
        String password = readText("Password: ");

        User user = authService.login(email, password, role);
        if (user == null) {
            System.out.println("Invalid credentials or incorrect account type.");
            return;
        }

        System.out.println("Welcome, " + user.getName() + "!");
        if (role.equals("FARMER")) farmerMenu(user);
        else customerMenu(user);
    }

    private static void farmerMenu(User farmer) throws SQLException {
        while (true) {
            System.out.println("\\n------- FARMER DASHBOARD -------");
            System.out.println("1. Add New Product");
            System.out.println("2. View My Products");
            System.out.println("3. Search My Products");
            System.out.println("4. Update Product");
            System.out.println("5. Delete Product");
            System.out.println("6. View Received Orders");
            System.out.println("7. View Low Stock Products");
            System.out.println("8. Update Order Status");
            System.out.println("9. Logout");

            int choice = readInt("Enter choice: ");
            switch (choice) {
                case 1 -> addProduct(farmer.getUserId());
                case 2 -> showProducts(productService.getFarmerProducts(farmer.getUserId()));
                case 3 -> searchProducts();
                case 4 -> updateProduct(farmer.getUserId());
                case 5 -> deleteProduct(farmer.getUserId());
                case 6 -> orderService.showFarmerOrders(farmer.getUserId());
                case 7 -> orderService.showLowStockProducts(farmer.getUserId(), 5);
                case 8 -> updateOrderStatus(farmer.getUserId());
                case 9 -> { return; }
                default -> System.out.println("Invalid choice.");
            }
        }
    }

    private static void customerMenu(User customer) throws SQLException {
        while (true) {
            System.out.println("\\n------ CUSTOMER DASHBOARD ------");
            System.out.println("1. View All Products");
            System.out.println("2. Search Products");
            System.out.println("3. Sort Products by Price");
            System.out.println("4. Sort Products by Best Rating");
            System.out.println("5. Add Product to Cart");
            System.out.println("6. View Cart");
            System.out.println("7. Remove Item from Cart");
            System.out.println("8. Place Order");
            System.out.println("9. View My Orders");
            System.out.println("10. Cancel Pending Order");
            System.out.println("11. Review Delivered Products");
            System.out.println("12. Logout");

            int choice = readInt("Enter choice: ");
            switch (choice) {
                case 1 -> showProducts(productService.getAllProducts());
                case 2 -> searchProducts();
                case 3 -> showProducts(productService.sortByPrice());
                case 4 -> showRatedProducts(productService.sortByRating());
                case 5 -> addToCart();
                case 6 -> viewCart();
                case 7 -> removeFromCart();
                case 8 -> checkout(customer.getUserId());
                case 9 -> orderService.showCustomerOrders(customer.getUserId());
                case 10 -> cancelOrder(customer.getUserId());
                case 11 -> reviewDeliveredProduct(customer.getUserId());
                case 12 -> { cart.clear(); return; }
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
        List<Product> products = productService.getAllProducts();
        showProducts(products);
        int productId = readInt("Enter product ID: ");
        int quantity = readInt("Enter quantity: ");

        if (quantity <= 0) {
            System.out.println("Quantity must be greater than zero.");
            return;
        }

        Product selected = null;
        for (Product product : products) {
            if (product.getProductId() == productId) {
                selected = product;
                break;
            }
        }

        if (selected == null) {
            System.out.println("Product not found.");
            return;
        }

        // Keep one farmer's products in a single order so that one farmer
        // cannot update another farmer's order status.
        for (int existingId : cart.keySet()) {
            for (Product product : products) {
                if (product.getProductId() == existingId
                        && product.getFarmerId() != selected.getFarmerId()) {
                    System.out.println("Your cart already has products from another farmer.");
                    System.out.println("Place that order first, then shop from this farmer.");
                    return;
                }
            }
        }

        int alreadyInCart = cart.getOrDefault(productId, 0);
        if (selected.getStock() < alreadyInCart + quantity) {
            System.out.println("Not enough stock available.");
            return;
        }

        cart.put(productId, alreadyInCart + quantity);
        System.out.println("Product added to cart.");
    }

    private static void viewCart() throws SQLException {
        if (cart.isEmpty()) {
            System.out.println("Your cart is empty.");
            return;
        }

        double total = 0;
        System.out.println("\\nPRODUCT                 QTY     PRICE");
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
        OrderWorker worker = new OrderWorker(orderService, customerId, orderCart);
        Thread orderThread = new Thread(worker, "Order-Processing-Thread");

        orderThread.start();
        try {
            orderThread.join();
            if (worker.isSuccessful()) {
                cart.clear();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println("Checkout was interrupted.");
        }
    }

    private static void updateOrderStatus(int farmerId) throws SQLException {
        int orderId = readInt("Enter order ID: ");
        System.out.println("1. Accept order (CONFIRMED)");
        System.out.println("2. Mark as shipped (SHIPPED)");
        System.out.println("3. Mark as delivered (DELIVERED)");

        int choice = readInt("Choose new status: ");
        String status;

        switch (choice) {
            case 1 -> status = "CONFIRMED";
            case 2 -> status = "SHIPPED";
            case 3 -> status = "DELIVERED";
            default -> {
                System.out.println("Invalid choice.");
                return;
            }
        }

        if (orderService.updateOrderStatus(orderId, farmerId, status)) {
            System.out.println("Order status updated to " + status + ".");
        }
    }

    private static void cancelOrder(int customerId) throws SQLException {
        int orderId = readInt("Enter order ID to cancel: ");
        orderService.cancelOrder(orderId, customerId);
    }

    private static void reviewDeliveredProduct(int customerId) throws SQLException {
        orderService.showProductsToReview(customerId);

        int orderId = readInt("Enter order ID: ");
        int productId = readInt("Enter product ID: ");
        int rating = readInt("Give rating (1 to 5): ");

        orderService.addReview(customerId, orderId, productId, rating);
    }

    private static void showProducts(List<Product> products) {
        if (products.isEmpty()) {
            System.out.println("No products found.");
            return;
        }

        System.out.println("\\nID    PRODUCT              CATEGORY        PRICE       STOCK");
        for (Product product : products) System.out.println(product);
    }

    private static void showRatedProducts(List<Product> products) {
        if (products.isEmpty()) {
            System.out.println("No products found.");
            return;
        }

        System.out.println("\\nPRODUCTS SORTED BY AVERAGE RATING");
        System.out.println("ID    PRODUCT              PRICE       STOCK   RATING");
        for (Product product : products) {
            String rating = product.getAverageRating() == 0
                    ? "No ratings" : String.format("%.1f/5", product.getAverageRating());
            System.out.printf("%-5d %-20s Rs.%-10.2f %-7d %s%n",
                    product.getProductId(), product.getProductName(),
                    product.getPrice(), product.getStock(), rating);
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
