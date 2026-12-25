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
