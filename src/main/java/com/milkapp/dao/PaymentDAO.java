package com.milkapp.dao;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.YearMonth;

/** Persistence operations for customer payments. */
public class PaymentDAO {
    public void record(int customerId, LocalDate date, BigDecimal amount, String method, String note) throws SQLException {
        String sql = "INSERT INTO payment (customer_id, payment_date, amount, payment_method, reference_note) VALUES (?, ?, ?, ?, ?)";
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            ps.setDate(2, Date.valueOf(date));
            ps.setBigDecimal(3, amount);
            ps.setString(4, method);
            ps.setString(5, (note == null || note.trim().isEmpty()) ? null : note.trim());
            ps.executeUpdate();
        }
    }

    public BigDecimal sumByCustomerAndMonth(int customerId, YearMonth month) throws SQLException {
        String sql = "SELECT COALESCE(SUM(amount), 0) AS total FROM payment WHERE customer_id = ? AND payment_date >= ? AND payment_date < ?";
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            ps.setDate(2, Date.valueOf(month.atDay(1)));
            ps.setDate(3, Date.valueOf(month.plusMonths(1).atDay(1)));
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getBigDecimal("total"); }
        }
    }

    public String[] findById(long paymentId) throws SQLException {
        String sql = "SELECT p.payment_id, c.name, c.phone, p.payment_date, p.amount, p.payment_method, p.reference_note FROM payment p JOIN customer c ON c.customer_id = p.customer_id WHERE p.payment_id = ?";
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, paymentId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return new String[]{String.valueOf(rs.getLong("payment_id")), rs.getString("name"), rs.getString("phone"), rs.getDate("payment_date").toString(), rs.getBigDecimal("amount").toPlainString(), rs.getString("payment_method"), rs.getString("reference_note")};
            }
        }
        return null;
    }

    public java.util.List<String[]> findRecent(int limit) throws SQLException {
        java.util.List<String[]> rows = new java.util.ArrayList<>();
        String sql = "SELECT p.payment_id, c.name, p.payment_date, p.amount, p.payment_method, p.reference_note FROM payment p JOIN customer c ON c.customer_id = p.customer_id ORDER BY p.payment_date DESC, p.payment_id DESC LIMIT ?";
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, Math.max(1, Math.min(limit, 200)));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) rows.add(new String[]{String.valueOf(rs.getLong("payment_id")), rs.getString("name"), rs.getDate("payment_date").toString(), rs.getBigDecimal("amount").toPlainString(), rs.getString("payment_method"), rs.getString("reference_note")});
            }
        }
        return rows;
    }

    public BigDecimal sumAllByCustomer(int customerId) throws SQLException {
        String sql = "SELECT COALESCE(SUM(amount), 0) AS total FROM payment WHERE customer_id = ?";
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getBigDecimal("total"); }
        }
    }

    public BigDecimal sumAllPaymentsForMonth(YearMonth month) throws SQLException {
        String sql = "SELECT COALESCE(SUM(amount), 0) AS total FROM payment WHERE payment_date >= ? AND payment_date < ?";
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(month.atDay(1)));
            ps.setDate(2, Date.valueOf(month.plusMonths(1).atDay(1)));
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getBigDecimal("total"); }
        }
    }
}
