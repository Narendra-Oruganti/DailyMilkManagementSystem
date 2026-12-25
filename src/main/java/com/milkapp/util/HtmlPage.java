package com.milkapp.util;

public class HtmlPage {

    public static String header(String title, String activeNav, String role) {
        StringBuilder sb = new StringBuilder();
        sb.append("<!DOCTYPE html><html><head><meta charset='UTF-8'>");
        sb.append("<title>").append(title).append("</title>");
        sb.append("<link rel='stylesheet' href='/MilkCollectionSystem/css/style.css'></head><body>");
        sb.append("<div class='navbar'><div class='brand'>Milk Collection System</div><div class='nav-links'>");
        if ("ADMIN".equals(role)) {
            sb.append(navLink("/MilkCollectionSystem/admin/dashboard", "Dashboard", activeNav));
            sb.append(navLink("/MilkCollectionSystem/admin/customers", "Customers", activeNav));
            sb.append(navLink("/MilkCollectionSystem/admin/customer-accounts", "Customer Accounts", activeNav));
            sb.append(navLink("/MilkCollectionSystem/admin/fatrates", "Fat Rates", activeNav));
            sb.append(navLink("/MilkCollectionSystem/admin/milk-entry", "Milk Entry", activeNav));
            sb.append(navLink("/MilkCollectionSystem/admin/monthly-bill", "Monthly Bill", activeNav));
            sb.append(navLink("/MilkCollectionSystem/admin/payments", "Payments", activeNav));
            sb.append(navLink("/MilkCollectionSystem/admin/reports", "Reports", activeNav));
        } else if ("CUSTOMER".equals(role)) {
            sb.append(navLink("/MilkCollectionSystem/customer/history", "My Bills", activeNav));
        }
        sb.append("<a class='nav-link' href='/MilkCollectionSystem/account/password'>Change Password</a>");
        sb.append("<a class='nav-link' href='/MilkCollectionSystem/logout'>Logout</a>");
        sb.append("</div></div><div class='container'>");
        return sb.toString();
    }

    public static String footer() {
        return "</div></body></html>";
    }

    private static String navLink(String href, String label, String activeNav) {
        String cls = label.equals(activeNav) ? "nav-link active" : "nav-link";
        return "<a class='" + cls + "' href='" + href + "'>" + label + "</a>";
    }

    public static String escape(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
