package com.milkapp.servlet;

import com.milkapp.dao.CustomerDAO;
import com.milkapp.dao.MilkCollectionDAO;
import com.milkapp.dao.PaymentDAO;
import java.math.BigDecimal;
import java.time.YearMonth;
import com.milkapp.util.HtmlPage;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.SQLException;

@WebServlet("/admin/dashboard")
public class AdminDashboardServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("text/html;charset=UTF-8");
        try {
            int customerCount = new CustomerDAO().findAll().size();
            YearMonth month = YearMonth.now();
            BigDecimal billed = new MilkCollectionDAO().sumAllAmountByMonth(month);
            BigDecimal received = new PaymentDAO().sumAllPaymentsForMonth(month);
            BigDecimal balance = billed.subtract(received);
            PrintWriter out = resp.getWriter();
            out.println(HtmlPage.header("Dashboard", "Dashboard", "ADMIN"));
            out.println("<h1>Admin Dashboard</h1>");
            out.println("<div class='card'><p>Total Customers: <strong>" + customerCount + "</strong></p></div>");
            out.println("<div class='card'><h2>This Month - " + month + "</h2><p>Milk billed: <strong>" + billed + "</strong></p><p>Payments received: <strong>" + received + "</strong></p><p>Monthly net (billed minus payments): <strong>" + balance + "</strong></p></div>");
            out.println("<div class='card'><ul>");
            out.println("<li><a href='" + req.getContextPath() + "/admin/customers'>Manage Customers</a></li>");
            out.println("<li><a href='" + req.getContextPath() + "/admin/fatrates'>Manage Fat Rates</a></li>");
            out.println("<li><a href='" + req.getContextPath() + "/admin/milk-entry'>Enter Milk Collection</a></li>");
            out.println("<li><a href='" + req.getContextPath() + "/admin/monthly-bill'>View Monthly Bill</a></li>");
            out.println("<li><a href='" + req.getContextPath() + "/admin/payments'>Record / View Payments</a></li>");
            out.println("<li><a href='" + req.getContextPath() + "/admin/reports'>Financial Reports / CSV Export</a></li>");
            out.println("</ul></div>");
            out.println(HtmlPage.footer());
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }
}
