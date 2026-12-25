package com.milkapp.servlet;

import com.milkapp.dao.CustomerDAO;
import com.milkapp.model.Customer;
import com.milkapp.util.HtmlPage;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.SQLException;
import java.util.List;
import java.security.SecureRandom;
import java.util.Base64;

@WebServlet("/admin/customers")
public class CustomerServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("text/html;charset=UTF-8");
        String q = req.getParameter("q");
        try {
            CustomerDAO dao = new CustomerDAO();
            List<Customer> customers = (q != null && !q.trim().isEmpty()) ? dao.search(q.trim()) : dao.findAll();
            PrintWriter out = resp.getWriter();
            out.println(HtmlPage.header("Customers", "Customers", "ADMIN"));
            HttpSession session = req.getSession(true);
            String csrf = (String) session.getAttribute("customerCsrf");
            if (csrf == null) { byte[] token = new byte[32]; new SecureRandom().nextBytes(token); csrf = Base64.getUrlEncoder().withoutPadding().encodeToString(token); session.setAttribute("customerCsrf", csrf); }
            out.println("<h1>Customers</h1>");
            if ("invalid".equals(req.getParameter("status"))) out.println("<p class='error' role='alert'>Invalid details or customer has linked records and cannot be deleted.</p>");
            out.println("<form method='get' class='inline-form'>");
            out.println("<input type='text' name='q' placeholder='Search by name or phone' value='" + HtmlPage.escape(q) + "'>");
            out.println("<button type='submit'>Search</button>");
            out.println("</form>");
            out.println("<h2>Add Customer</h2>");
            out.println("<form method='post' class='inline-form'><input type='hidden' name='csrf' value='" + csrf + "'>");
            out.println("<input type='hidden' name='action' value='add'>");
            out.println("<input type='text' name='name' placeholder='Name' required>");
            out.println("<input type='text' name='phone' placeholder='Phone' required>");
            out.println("<input type='text' name='village' placeholder='Village' required>");
            out.println("<button type='submit'>Add</button>");
            out.println("</form>");
            out.println("<table class='data-table'><tr><th>ID</th><th>Name</th><th>Phone</th><th>Village</th><th>Action</th></tr>");
            for (Customer c : customers) {
                out.println("<tr><td>" + c.getCustomerId() + "</td><td>" + HtmlPage.escape(c.getName()) + "</td><td>" +
                        HtmlPage.escape(c.getPhone()) + "</td><td>" + HtmlPage.escape(c.getVillage()) + "</td><td>");
                out.println("<form method='post' class='inline-form'><input type='hidden' name='csrf' value='" + csrf + "'>");
                out.println("<input type='hidden' name='action' value='delete'>");
                out.println("<input type='hidden' name='customerId' value='" + c.getCustomerId() + "'>");
                out.println("<button type='submit'>Delete</button>");
                out.println("</form></td></tr>");
            }
            out.println("</table>");
            out.println(HtmlPage.footer());
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        String expected = session == null ? null : (String) session.getAttribute("customerCsrf");
        String supplied = req.getParameter("csrf");
        if (expected == null || supplied == null || !java.security.MessageDigest.isEqual(expected.getBytes(java.nio.charset.StandardCharsets.UTF_8), supplied.getBytes(java.nio.charset.StandardCharsets.UTF_8))) { resp.sendError(HttpServletResponse.SC_FORBIDDEN); return; }
        String action = req.getParameter("action");
        try {
            CustomerDAO dao = new CustomerDAO();
            if ("add".equals(action)) {
                Customer c = new Customer();
                String name = req.getParameter("name");
                String phone = req.getParameter("phone");
                String village = req.getParameter("village");
                if (name == null || name.trim().isEmpty() || name.trim().length() > 100 || phone == null || !phone.matches("[0-9+() -]{7,20}") || village == null || village.trim().isEmpty() || village.trim().length() > 100) { resp.sendRedirect(req.getContextPath() + "/admin/customers?status=invalid"); return; }
                c.setName(name.trim()); c.setPhone(phone.trim()); c.setVillage(village.trim());
                dao.insert(c);
            } else if ("delete".equals(action)) {
                int id;
                try { id = Integer.parseInt(req.getParameter("customerId")); }
                catch (NumberFormatException | NullPointerException ex) { resp.sendRedirect(req.getContextPath() + "/admin/customers?status=invalid"); return; }
                if (id <= 0 || !dao.delete(id)) { resp.sendRedirect(req.getContextPath() + "/admin/customers?status=invalid"); return; }
            }
            resp.sendRedirect(req.getContextPath() + "/admin/customers");
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }
}
