package com.harvesthub.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.sql.SQLException;

public class DatabaseSetup {

    private static final String URL = "jdbc:mysql://localhost:3306/";
    private static final String USER = "root";
    private static final String PASSWORD = "root";

    public static void initializeDatabase() {

        try {
            // Connect to MySQL server
            Connection con = DriverManager.getConnection(URL, USER, PASSWORD);
            Statement st = con.createStatement();

            // Create database
            st.executeUpdate("CREATE DATABASE IF NOT EXISTS harvesthub");

            // Select the database
            st.executeUpdate("USE harvesthub");

            // Create users table
            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS users (
                    user_id INT PRIMARY KEY AUTO_INCREMENT,
                    name VARCHAR(100) NOT NULL,
                    email VARCHAR(120) UNIQUE NOT NULL,
                    password VARCHAR(100) NOT NULL,
                    role ENUM('CUSTOMER', 'FARMER') NOT NULL
                )
            """);

            // Create products table
            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS products (
                    product_id INT PRIMARY KEY AUTO_INCREMENT,
                    farmer_id INT NOT NULL,
                    product_name VARCHAR(100) NOT NULL,
                    category VARCHAR(60),
                    price DECIMAL(10,2) NOT NULL,
                    stock INT NOT NULL,
                    FOREIGN KEY (farmer_id)
                    REFERENCES users(user_id)
                )
            """);

            // Create orders table
            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS orders (
                    order_id INT PRIMARY KEY AUTO_INCREMENT,
                    customer_id INT NOT NULL,
                    total_amount DECIMAL(10,2) NOT NULL,
                    status VARCHAR(30) DEFAULT 'PLACED',
                    order_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    FOREIGN KEY (customer_id)
                    REFERENCES users(user_id)
                )
            """);

            // Create order_items table
            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS order_items (
                    item_id INT PRIMARY KEY AUTO_INCREMENT,
                    order_id INT NOT NULL,
                    product_id INT NOT NULL,
                    quantity INT NOT NULL,
                    price DECIMAL(10,2) NOT NULL,
                    FOREIGN KEY (order_id)
                    REFERENCES orders(order_id),
                    FOREIGN KEY (product_id)
                    REFERENCES products(product_id)
                )
            """);

            System.out.println("Database created successfully!");
            System.out.println("All tables are ready.");

            st.close();
            con.close();

        } catch (SQLException e) {
            System.out.println("Database setup failed: "
                    + e.getMessage());
        }
    }
}
