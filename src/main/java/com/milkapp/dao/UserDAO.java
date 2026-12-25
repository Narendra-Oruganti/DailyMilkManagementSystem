package com.milkapp.dao;

import com.milkapp.model.User;
import java.sql.*;

public class UserDAO {

    public User findByUsername(String username) throws SQLException {
        String sql = "SELECT id, username, password_hash, role, customer_id FROM users WHERE username = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    User u = new User();
                    u.setId(rs.getInt("id"));
                    u.setUsername(rs.getString("username"));
                    u.setPasswordHash(rs.getString("password_hash"));
                    u.setRole(rs.getString("role"));
                    int customerId = rs.getInt("customer_id");
                    u.setCustomerId(rs.wasNull() ? null : customerId);
                    return u;
                }
            }
        }
        return null;
    }

    public void updatePasswordHash(int userId, String passwordHash) throws SQLException {
        String sql = "UPDATE users SET password_hash = ? WHERE id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, passwordHash);
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }

    public boolean updatePasswordHash(int userId, String passwordHash, String currentHash) throws SQLException {
        String sql = "UPDATE users SET password_hash = ? WHERE id = ? AND password_hash = ?";
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, passwordHash);
            ps.setInt(2, userId);
            ps.setString(3, currentHash);
            return ps.executeUpdate() == 1;
        }
    }

    public User findByCustomerId(int customerId) throws SQLException {
        String sql = "SELECT id, username, password_hash, role, customer_id FROM users WHERE customer_id = ? AND role = 'CUSTOMER'";
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) { User u = new User(); u.setId(rs.getInt("id")); u.setUsername(rs.getString("username")); u.setPasswordHash(rs.getString("password_hash")); u.setRole(rs.getString("role")); u.setCustomerId(rs.getInt("customer_id")); return u; }
            }
        }
        return null;
    }

    public boolean updateCustomerCredentials(int customerId, String username, String passwordHash) throws SQLException {
        String sql = "UPDATE users SET username = ?, password_hash = ? WHERE customer_id = ? AND role = 'CUSTOMER'";
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) { ps.setString(1, username); ps.setString(2, passwordHash); ps.setInt(3, customerId); return ps.executeUpdate() == 1; }
    }

    public void insert(User u) throws SQLException {
        String sql = "INSERT INTO users (username, password_hash, role, customer_id) VALUES (?, ?, ?, ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, u.getUsername());
            ps.setString(2, u.getPasswordHash());
            ps.setString(3, u.getRole());
            if (u.getCustomerId() != null) {
                ps.setInt(4, u.getCustomerId());
            } else {
                ps.setNull(4, Types.INTEGER);
            }
            ps.executeUpdate();
        }
    }
}
