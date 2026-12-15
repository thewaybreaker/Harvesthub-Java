package com.harvesthub.service;

import com.harvesthub.db.DBConnection;
import com.harvesthub.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class AuthService {

    public boolean register(String name, String email,
                            String password, String role)
            throws SQLException {

        String sql = "INSERT INTO users(name, email, password, role) "
                    + "VALUES (?, ?, ?, ?)";

        try (Connection con = DBConnection.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, name);
            ps.setString(2, email);
            ps.setString(3, password);
            ps.setString(4, role);

            return ps.executeUpdate() == 1;
        }
    }

    public User login(String email, String password,
                    String requiredRole) throws SQLException {

        String sql = "SELECT user_id, name, email, password, role "
                + "FROM users WHERE email = ? AND password = ? AND role = ?";

        try (Connection con = DBConnection.getConnection();
            PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, email);
            ps.setString(2, password);
            ps.setString(3, requiredRole);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return new User(
                        rs.getInt("user_id"),
                        rs.getString("name"),
                        rs.getString("email"),
                        rs.getString("password"),
                        rs.getString("role")
                    );
                }
            }
        }

        return null;
    }
}
