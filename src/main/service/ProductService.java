package service;

import db.DBConnection;
import model.Product;

import java.sql.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class ProductService {

    public boolean addProduct(int farmerId, String name, String category,
                              double price, int stock) throws SQLException {
        String sql = "INSERT INTO products(farmer_id, product_name, category, price, stock) "
                   + "VALUES (?, ?, ?, ?, ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, farmerId);
            ps.setString(2, name);
            ps.setString(3, category);
            ps.setDouble(4, price);
            ps.setInt(5, stock);
            return ps.executeUpdate() == 1;
        }
    }

    public List<Product> getAllProducts() throws SQLException {
        List<Product> products = new ArrayList<>();
        String sql = "SELECT p.*, u.name AS farmer_name FROM products p "
                   + "JOIN users u ON p.farmer_id = u.user_id ORDER BY p.product_id";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) products.add(readProduct(rs));
        }
        return products;
    }

    public List<Product> getFarmerProducts(int farmerId) throws SQLException {
        List<Product> products = new ArrayList<>();
        String sql = "SELECT p.*, u.name AS farmer_name FROM products p "
                   + "JOIN users u ON p.farmer_id = u.user_id WHERE p.farmer_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, farmerId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) products.add(readProduct(rs));
            }
        }
        return products;
    }

    public List<Product> getLowStockProducts(int farmerId, int limit) throws SQLException {
        List<Product> products = new ArrayList<>();
        String sql = "SELECT p.*, u.name AS farmer_name FROM products p "
                   + "JOIN users u ON p.farmer_id = u.user_id "
                   + "WHERE p.farmer_id=? AND p.stock<=? ORDER BY p.stock";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, farmerId);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) products.add(readProduct(rs));
            }
        }
        return products;
    }

    public boolean updateProduct(int productId, int farmerId, String name,
                                 String category, double price, int stock)
            throws SQLException {
        String sql = "UPDATE products SET product_name=?, category=?, price=?, stock=? "
                   + "WHERE product_id=? AND farmer_id=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, category);
            ps.setDouble(3, price);
            ps.setInt(4, stock);
            ps.setInt(5, productId);
            ps.setInt(6, farmerId);
            return ps.executeUpdate() == 1;
        }
    }

    public boolean deleteProduct(int productId, int farmerId) throws SQLException {
        String sql = "DELETE FROM products WHERE product_id=? AND farmer_id=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, productId);
            ps.setInt(2, farmerId);
            return ps.executeUpdate() == 1;
        }
    }

    public List<Product> searchProducts(String keyword) throws SQLException {
        List<Product> products = new ArrayList<>();
        String sql = "SELECT p.*, u.name AS farmer_name FROM products p "
                   + "JOIN users u ON p.farmer_id = u.user_id "
                   + "WHERE p.product_name LIKE ? OR p.category LIKE ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            String search = "%" + keyword + "%";
            ps.setString(1, search);
            ps.setString(2, search);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) products.add(readProduct(rs));
            }
        }
        return products;
    }

    public List<Product> sortByPrice() throws SQLException {
        List<Product> products = getAllProducts();
        products.sort(Comparator.comparingDouble(Product::getPrice));
        return products;
    }

    public List<Product> sortByRating() throws SQLException {
        List<Product> products = new ArrayList<>();
        String sql = """
            SELECT p.*, u.name AS farmer_name,
                   COALESCE(AVG(r.rating), 0) AS average_rating
            FROM products p
            JOIN users u ON p.farmer_id = u.user_id
            LEFT JOIN reviews r ON p.product_id = r.product_id
            GROUP BY p.product_id, u.user_id, u.name
            ORDER BY average_rating DESC, p.product_name
        """;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                products.add(new Product(
                    rs.getInt("product_id"), rs.getInt("farmer_id"),
                    rs.getString("product_name"), rs.getString("category"),
                    rs.getDouble("price"), rs.getInt("stock"),
                    rs.getDouble("average_rating"),
                    rs.getString("farmer_name")
                ));
            }
        }
        return products;
    }

    private Product readProduct(ResultSet rs) throws SQLException {
        return new Product(rs.getInt("product_id"), rs.getInt("farmer_id"),
                rs.getString("product_name"), rs.getString("category"),
                rs.getDouble("price"), rs.getInt("stock"), 0,
                rs.getString("farmer_name"));
    }
}
