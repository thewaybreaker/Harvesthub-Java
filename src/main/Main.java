
import db.DatabaseSetup;
import model.Product;
import model.User;
import service.AuthService;
import service.OrderService;
import service.OrderWorker;
import service.ProductService;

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
