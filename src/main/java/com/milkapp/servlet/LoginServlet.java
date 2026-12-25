package com.milkapp.servlet;

import com.milkapp.dao.UserDAO;
import com.milkapp.model.User;
import com.milkapp.util.PasswordUtil;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.IOException;
import java.sql.SQLException;

@WebServlet("/LoginServlet")
public class LoginServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String username = req.getParameter("username");
        String password = req.getParameter("password");
        String ctx = req.getContextPath();
        if (username == null || username.trim().isEmpty() || password == null || password.isEmpty()) {
            resp.sendRedirect(ctx + "/index.html?error=1");
            return;
        }
        try {
            UserDAO dao = new UserDAO();
            User user = dao.findByUsername(username.trim());
            if (user == null || !PasswordUtil.matches(password, user.getPasswordHash())) {
                resp.sendRedirect(ctx + "/index.html?error=1");
                return;
            }

            // Transparently migrate legacy SHA-256 hashes after credentials are verified.
            if (PasswordUtil.needsRehash(user.getPasswordHash())) {
                dao.updatePasswordHash(user.getId(), PasswordUtil.hash(password));
            }

            HttpSession session = req.getSession(true);
            req.changeSessionId();
            session.setAttribute("userId", user.getId());
            session.setAttribute("username", user.getUsername());
            session.setAttribute("role", user.getRole());
            session.setAttribute("customerId", user.getCustomerId());
            if ("ADMIN".equals(user.getRole())) {
                resp.sendRedirect(ctx + "/admin/dashboard");
            } else if ("CUSTOMER".equals(user.getRole())) {
                resp.sendRedirect(ctx + "/customer/history");
            } else {
                session.invalidate();
                resp.sendRedirect(ctx + "/index.html?error=1");
            }
        } catch (SQLException e) {
            throw new ServletException("Unable to authenticate user", e);
        }
    }
}
