package com.milkapp.servlet;

import com.milkapp.dao.CustomerDAO;
import com.milkapp.dao.UserDAO;
import com.milkapp.model.Customer;
import com.milkapp.model.User;
import com.milkapp.listener.ActiveSessionRegistry;
import com.milkapp.util.HtmlPage;
import com.milkapp.util.PasswordUtil;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.sql.SQLException;
import java.util.Base64;
import java.util.List;

@WebServlet("/admin/customer-accounts")
public class CustomerAccountServlet extends HttpServlet {
    private static final SecureRandom RANDOM = new SecureRandom();

    @Override protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("text/html;charset=UTF-8");
        try {
            HttpSession session = req.getSession(true);
            String csrf = (String) session.getAttribute("customerAccountCsrf");
            if (csrf == null) { byte[] b = new byte[32]; RANDOM.nextBytes(b); csrf = Base64.getUrlEncoder().withoutPadding().encodeToString(b); session.setAttribute("customerAccountCsrf", csrf); }
            List<Customer> customers = new CustomerDAO().findAll();
            UserDAO users = new UserDAO();
            StringBuilder page = new StringBuilder(HtmlPage.header("Customer Accounts", "Customer Accounts", "ADMIN"));
            page.append("<h1>Customer Login Accounts</h1>");
            if ("saved".equals(req.getParameter("status"))) page.append("<p role='status'>Customer login account saved.</p>");
            if ("invalid".equals(req.getParameter("status"))) page.append("<p role='alert'>Invalid details, weak password, or username already exists.</p>");
            page.append("<form method='post' class='card inline-form'><input type='hidden' name='csrf' value='").append(csrf).append("'><label>Customer</label><select name='customerId' required><option value=''>Select customer</option>");
            for (Customer customer : customers) page.append("<option value='").append(customer.getCustomerId()).append("'>").append(HtmlPage.escape(customer.getName())).append(" (#").append(customer.getCustomerId()).append(")</option>");
            page.append("</select><label>Username</label><input name='username' maxlength='50' required><label>Initial / reset password</label><input type='password' name='password' minlength='12' required><button type='submit'>Create or Reset Login</button></form>");
            page.append("<table class='data-table'><tr><th>Customer</th><th>Login username</th><th>Account</th></tr>");
            for (Customer customer : customers) { User u = users.findByCustomerId(customer.getCustomerId()); page.append("<tr><td>").append(HtmlPage.escape(customer.getName())).append("</td><td>").append(u == null ? "-" : HtmlPage.escape(u.getUsername())).append("</td><td>").append(u == null ? "Not created" : "Active").append("</td></tr>"); }
            page.append("</table>").append(HtmlPage.footer());
            resp.getWriter().println(page);
        } catch (SQLException e) { throw new ServletException("Unable to load customer accounts", e); }
    }

    @Override protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        String expected = session == null ? null : (String) session.getAttribute("customerAccountCsrf");
        String supplied = req.getParameter("csrf");
        if (expected == null || supplied == null || !java.security.MessageDigest.isEqual(expected.getBytes(java.nio.charset.StandardCharsets.UTF_8), supplied.getBytes(java.nio.charset.StandardCharsets.UTF_8))) { resp.sendError(HttpServletResponse.SC_FORBIDDEN); return; }
        try {
            int customerId = Integer.parseInt(req.getParameter("customerId"));
            String username = req.getParameter("username");
            String password = req.getParameter("password");
            if (customerId <= 0 || username == null || !username.matches("[A-Za-z0-9_.-]{3,50}") || !strongEnough(password) || new CustomerDAO().findById(customerId) == null) { resp.sendRedirect(req.getContextPath() + "/admin/customer-accounts?status=invalid"); return; }
            UserDAO dao = new UserDAO();
            User existing = dao.findByCustomerId(customerId);
            if (existing != null) {
                if (!existing.getUsername().equals(username) && dao.findByUsername(username) != null) { resp.sendRedirect(req.getContextPath() + "/admin/customer-accounts?status=invalid"); return; }
                if (!dao.updateCustomerCredentials(customerId, username, PasswordUtil.hash(password))) {
                    resp.sendRedirect(req.getContextPath() + "/admin/customer-accounts?status=invalid"); return;
                }
                ActiveSessionRegistry.invalidateUserSessions(existing.getId());
                resp.sendRedirect(req.getContextPath() + "/admin/customer-accounts?status=saved"); return;
            }
            if (dao.findByUsername(username) != null) { resp.sendRedirect(req.getContextPath() + "/admin/customer-accounts?status=invalid"); return; }
            User user = new User(); user.setUsername(username); user.setPasswordHash(PasswordUtil.hash(password)); user.setRole("CUSTOMER"); user.setCustomerId(customerId); dao.insert(user);
            resp.sendRedirect(req.getContextPath() + "/admin/customer-accounts?status=saved");
        } catch (NumberFormatException | NullPointerException ex) { resp.sendRedirect(req.getContextPath() + "/admin/customer-accounts?status=invalid"); }
        catch (SQLException e) { throw new ServletException("Unable to save customer account", e); }
    }

    private boolean strongEnough(String p) { return p != null && p.length() >= 12 && p.getBytes(StandardCharsets.UTF_8).length <= 72 && p.matches(".*[a-z].*") && p.matches(".*[A-Z].*") && p.matches(".*[0-9].*") && p.matches(".*[^A-Za-z0-9].*"); }
}
