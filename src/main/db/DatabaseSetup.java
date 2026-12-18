package db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.sql.SQLException;

public class DatabaseSetup {

    private static final String URL = "jdbc:mysql://localhost:3306/";
    private static final String USER = "root";
    private static final String PASSWORD = "root";

    public static void initializeDatabase() {
        try (Connection con = DriverManager.getConnection(URL, USER, PASSWORD);
             Statement st = con.createStatement()) {

            st.executeUpdate("CREATE DATABASE IF NOT EXISTS harvesthub");
            st.executeUpdate("USE harvesthub");

            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS users (
                    user_id INT PRIMARY KEY AUTO_INCREMENT,
                    name VARCHAR(100) NOT NULL,
                    email VARCHAR(120) UNIQUE NOT NULL,
                    password VARCHAR(100) NOT NULL,
                    role ENUM('CUSTOMER', 'FARMER') NOT NULL
                )
            """);

            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS products (
                    product_id INT PRIMARY KEY AUTO_INCREMENT,
                    farmer_id INT NOT NULL,
                    product_name VARCHAR(100) NOT NULL,
                    category VARCHAR(60),
                    price DECIMAL(10,2) NOT NULL,
                    stock INT NOT NULL,
                    FOREIGN KEY (farmer_id) REFERENCES users(user_id)
                )
            """);

            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS orders (
                    order_id INT PRIMARY KEY AUTO_INCREMENT,
                    customer_id INT NOT NULL,
                    total_amount DECIMAL(10,2) NOT NULL,
                    status VARCHAR(30) DEFAULT 'PENDING',
                    order_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    FOREIGN KEY (customer_id) REFERENCES users(user_id)
                )
            """);

            // Upgrade an older database that already has the orders table.
            try {
                st.executeUpdate(
                    "ALTER TABLE orders ADD COLUMN status VARCHAR(30) DEFAULT 'PENDING'");
            } catch (SQLException e) {
                // MySQL error 1060 means the column already exists.
                if (e.getErrorCode() != 1060) {
                    throw e;
                }
            }

            // Convert orders created by the older version.
            st.executeUpdate(
                "UPDATE orders SET status='PENDING' WHERE status='PLACED'");

            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS order_items (
                    item_id INT PRIMARY KEY AUTO_INCREMENT,
                    order_id INT NOT NULL,
                    product_id INT NOT NULL,
                    quantity INT NOT NULL,
                    price DECIMAL(10,2) NOT NULL,
                    FOREIGN KEY (order_id) REFERENCES orders(order_id),
                    FOREIGN KEY (product_id) REFERENCES products(product_id)
                )
            """);

            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS reviews (
                    review_id INT PRIMARY KEY AUTO_INCREMENT,
                    order_id INT NOT NULL,
                    product_id INT NOT NULL,
                    customer_id INT NOT NULL,
                    rating INT NOT NULL,
                    review_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    UNIQUE (order_id, product_id),
                    CHECK (rating BETWEEN 1 AND 5),
                    FOREIGN KEY (order_id) REFERENCES orders(order_id),
                    FOREIGN KEY (product_id) REFERENCES products(product_id),
                    FOREIGN KEY (customer_id) REFERENCES users(user_id)
                )
            """);

            System.out.println("Database created successfully!");
            System.out.println("All tables are ready.");

        } catch (SQLException e) {
            System.out.println("Database setup failed: " + e.getMessage());
        }
    }
}
