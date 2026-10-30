package com.milkapp.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnection {

    public static Connection getConnection() throws SQLException {

        try {
            System.out.println("==================================");
            System.out.println("Loading MySQL Driver...");
            Class.forName("com.mysql.cj.jdbc.Driver");
            System.out.println("Driver Loaded Successfully!");
            System.out.println("==================================");
        } catch (Exception e) {
            System.out.println("==================================");
            e.printStackTrace();
            System.out.println("==================================");
            throw new SQLException("MySQL JDBC driver not found", e);
        }

        return DriverManager.getConnection(
                "jdbc:mysql://localhost:3306/milkapp",
                "root",
                "Chinna@0322");
    }
}