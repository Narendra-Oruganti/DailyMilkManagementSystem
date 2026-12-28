package com.milkapp.filter;

import javax.servlet.*;
import javax.servlet.http.*;
import java.io.IOException;

public class AuthFilter implements Filter {

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;
        HttpSession session = request.getSession(false);
        String path = request.getServletPath();
        response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0");
        response.setHeader("Pragma", "no-cache");
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("X-Frame-Options", "DENY");
        response.setHeader("Referrer-Policy", "same-origin");

        if (session == null || session.getAttribute("role") == null) {
            response.sendRedirect(request.getContextPath() + "/index.html");
            return;
        }

        String role = (String) session.getAttribute("role");

        if (!canAccess(path, role)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        chain.doFilter(req, res);
    }

    // Match Tomcat's mapped servlet path, independent of the context and URL parameters.
    static boolean canAccess(String path, String role) {
        if (path == null) return false;
        if (path.startsWith("/admin/")) return "ADMIN".equals(role);
        if (path.startsWith("/customer/")) return "CUSTOMER".equals(role);
        return path.startsWith("/account/") &&
                ("ADMIN".equals(role) || "CUSTOMER".equals(role));
    }
}

