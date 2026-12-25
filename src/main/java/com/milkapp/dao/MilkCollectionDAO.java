package com.milkapp.dao;

import com.milkapp.model.MilkCollection;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

public class MilkCollectionDAO {

    public void upsert(MilkCollection mc) throws SQLException {
        String sql = "INSERT INTO milk_collection (customer_id, entry_date, shift, milk_qty, fat, rate, amount) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?) " +
                "ON DUPLICATE KEY UPDATE milk_qty = ?, fat = ?, rate = ?, amount = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, mc.getCustomerId());
            ps.setDate(2, Date.valueOf(mc.getEntryDate()));
            ps.setString(3, mc.getShift());
            ps.setDouble(4, mc.getMilkQty());
            ps.setDouble(5, mc.getFat());
            ps.setDouble(6, mc.getRate());
            ps.setDouble(7, mc.getAmount());
            ps.setDouble(8, mc.getMilkQty());
            ps.setDouble(9, mc.getFat());
            ps.setDouble(10, mc.getRate());
            ps.setDouble(11, mc.getAmount());
            ps.executeUpdate();
        }
    }

    public List<MilkCollection> findByCustomerAndDate(int customerId, LocalDate date) throws SQLException {
        List<MilkCollection> list = new ArrayList<>();
        String sql = "SELECT * FROM milk_collection WHERE customer_id = ? AND entry_date = ? ORDER BY shift";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            ps.setDate(2, Date.valueOf(date));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        }
        return list;
    }

    public List<MilkCollection> findByCustomerAndMonth(int customerId, YearMonth month) throws SQLException {
        List<MilkCollection> list = new ArrayList<>();
        String sql = "SELECT * FROM milk_collection WHERE customer_id = ? AND MONTH(entry_date) = ? " +
                "AND YEAR(entry_date) = ? ORDER BY entry_date, shift";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            ps.setInt(2, month.getMonthValue());
            ps.setInt(3, month.getYear());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        }
        return list;
    }

    public double sumAmountByCustomerAndMonth(int customerId, YearMonth month) throws SQLException {
        String sql = "SELECT SUM(amount) AS total FROM milk_collection WHERE customer_id = ? " +
                "AND MONTH(entry_date) = ? AND YEAR(entry_date) = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            ps.setInt(2, month.getMonthValue());
            ps.setInt(3, month.getYear());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    BigDecimal total = rs.getBigDecimal("total");
                    return total == null ? 0.0 : total.doubleValue();
                }
            }
        }
        return 0.0;
    }

    public BigDecimal sumAmountExactByCustomerAndMonth(int customerId, YearMonth month) throws SQLException {
        String sql = "SELECT COALESCE(SUM(amount), 0) AS total FROM milk_collection WHERE customer_id = ? AND entry_date >= ? AND entry_date < ?";
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            ps.setDate(2, Date.valueOf(month.atDay(1)));
            ps.setDate(3, Date.valueOf(month.plusMonths(1).atDay(1)));
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getBigDecimal("total"); }
        }
    }

    public BigDecimal sumAllAmountByMonth(YearMonth month) throws SQLException {
        String sql = "SELECT COALESCE(SUM(amount), 0) AS total FROM milk_collection WHERE entry_date >= ? AND entry_date < ?";
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(month.atDay(1)));
            ps.setDate(2, Date.valueOf(month.plusMonths(1).atDay(1)));
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getBigDecimal("total"); }
        }
    }

    private MilkCollection map(ResultSet rs) throws SQLException {
        MilkCollection mc = new MilkCollection();
        mc.setCollectionId(rs.getInt("collection_id"));
        mc.setCustomerId(rs.getInt("customer_id"));
        mc.setEntryDate(rs.getDate("entry_date").toLocalDate());
        mc.setShift(rs.getString("shift"));
        mc.setMilkQty(rs.getDouble("milk_qty"));
        mc.setFat(rs.getDouble("fat"));
        mc.setRate(rs.getDouble("rate"));
        mc.setAmount(rs.getDouble("amount"));
        return mc;
    }
}
