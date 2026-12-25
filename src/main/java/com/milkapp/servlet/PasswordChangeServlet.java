package com.milkapp.servlet;

import com.milkapp.dao.UserDAO;
import com.milkapp.model.User;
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

@WebServlet("/account/password")
public class PasswordChangeServlet extends HttpServlet {
    private static final SecureRandom RANDOM = new SecureRandom();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("userId") == null) { resp.sendRedirect(req.getContextPath() + "/index.html"); return; }
        String token = (String) session.getAttribute("passwordCsrf");
        if (token == null) { byte[] bytes = new byte[32]; RANDOM.nextBytes(bytes); token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes); session.setAttribute("passwordCsrf", token); }
        resp.setContentType("text/html;charset=UTF-8");
        String role = (String) session.getAttribute("role");
        String status = req.getParameter("status");
        StringBuilder page = new StringBuilder(HtmlPage.header("Change Password", "Change Password", role));
        page.append("<h1>Change Password</h1>");
        if ("saved".equals(status)) page.append("<p role='status'>Password changed successfully.</p>");
        if ("invalid".equals(status)) page.append("<p role='alert'>Check your current password and ensure the new password is at least 12 characters, with upper/lowercase letters, a number and a symbol.</p>");
        page.append("<form method='post' class='card inline-form'><input type='hidden' name='csrf' value='").append(token).append("'>");
        page.append("<label>Current password</label><input type='password' name='currentPassword' autocomplete='current-password' required>");
        page.append("<label>New password</label><input type='password' name='newPassword' autocomplete='new-password' minlength='12' required>");
        page.append("<label>Confirm new password</label><input type='password' name='confirmPassword' autocomplete='new-password' minlength='12' required><button type='submit'>Update Password</button></form>");
        page.append(HtmlPage.footer());
        resp.getWriter().println(page);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("userId") == null) { resp.sendError(HttpServletResponse.SC_UNAUTHORIZED); return; }
        String expected = (String) session.getAttribute("passwordCsrf");
        String supplied = req.getParameter("csrf");
        if (expected == null || supplied == null || !java.security.MessageDigest.isEqual(expected.getBytes(java.nio.charset.StandardCharsets.UTF_8), supplied.getBytes(java.nio.charset.StandardCharsets.UTF_8))) { resp.sendError(HttpServletResponse.SC_FORBIDDEN); return; }
        String current = req.getParameter("currentPassword"), next = req.getParameter("newPassword"), confirm = req.getParameter("confirmPassword");
        if (current == null || next == null || !next.equals(confirm) || !strongEnough(next) || next.equals(current)) { resp.sendRedirect(req.getContextPath() + "/account/password?status=invalid"); return; }
        try {
            UserDAO dao = new UserDAO();
            User user = dao.findByUsername((String) session.getAttribute("username"));
            if (user == null || !PasswordUtil.matches(current, user.getPasswordHash())) { resp.sendRedirect(req.getContextPath() + "/account/password?status=invalid"); return; }
            if (!dao.updatePasswordHash(user.getId(), PasswordUtil.hash(next), user.getPasswordHash())) { resp.sendRedirect(req.getContextPath() + "/account/password?status=invalid"); return; }
            session.removeAttribute("passwordCsrf");
            resp.sendRedirect(req.getContextPath() + "/account/password?status=saved");
        } catch (SQLException e) { throw new ServletException("Unable to update password", e); }
    }

    private boolean strongEnough(String value) {
        return value != null && value.length() >= 12 && value.getBytes(StandardCharsets.UTF_8).length <= 72
                && value.matches(".*[a-z].*") && value.matches(".*[A-Z].*")
                && value.matches(".*[0-9].*") && value.matches(".*[^A-Za-z0-9].*");
    }
}
