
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