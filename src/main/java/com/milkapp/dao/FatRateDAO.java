package com.milkapp.dao;

import com.milkapp.model.FatRate;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class FatRateDAO {

    public List<FatRate> findAll() throws SQLException {
        List<FatRate> list = new ArrayList<>();
        String sql = "SELECT fat, rate FROM fat_rate ORDER BY fat";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new FatRate(rs.getDouble("fat"), rs.getDouble("rate")));
            }
        }
        return list;
    }

    public Double findRateByFat(double fat) throws SQLException {
        String sql = "SELECT rate FROM fat_rate WHERE fat = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setDouble(1, fat);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getDouble("rate");
                }
            }
        }
        return null;
    }

    public void upsert(double fat, double rate) throws SQLException {
        String sql = "INSERT INTO fat_rate (fat, rate) VALUES (?, ?) ON DUPLICATE KEY UPDATE rate = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setDouble(1, fat);
            ps.setDouble(2, rate);
            ps.setDouble(3, rate);
            ps.executeUpdate();
        }
    }

    public void delete(double fat) throws SQLException {
        String sql = "DELETE FROM fat_rate WHERE fat = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setDouble(1, fat);
            ps.executeUpdate();
        }
    }
}
