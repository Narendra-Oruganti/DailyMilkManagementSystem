package com.milkapp.servlet;

import com.milkapp.dao.CustomerDAO;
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
            PrintWriter out = resp.getWriter();
            out.println(HtmlPage.header("Dashboard", "Dashboard", "ADMIN"));
            out.println("<h1>Admin Dashboard</h1>");
            out.println("<div class='card'><p>Total Customers: <strong>" + customerCount + "</strong></p></div>");
            out.println("<div class='card'><ul>");
            out.println("<li><a href='" + req.getContextPath() + "/admin/customers'>Manage Customers</a></li>");
            out.println("<li><a href='" + req.getContextPath() + "/admin/fatrates'>Manage Fat Rates</a></li>");
            out.println("<li><a href='" + req.getContextPath() + "/admin/milk-entry'>Enter Milk Collection</a></li>");
            out.println("<li><a href='" + req.getContextPath() + "/admin/monthly-bill'>View Monthly Bill</a></li>");
            out.println("</ul></div>");
            out.println(HtmlPage.footer());
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }
}
