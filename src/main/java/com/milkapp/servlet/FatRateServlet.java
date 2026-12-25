package com.milkapp.servlet;

import com.milkapp.dao.FatRateDAO;
import com.milkapp.model.FatRate;
import com.milkapp.util.HtmlPage;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.IOException;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.security.SecureRandom;
import java.util.Base64;

@WebServlet("/admin/fatrates")
public class FatRateServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("text/html;charset=UTF-8");
        try {
            List<FatRate> rates = new FatRateDAO().findAll();
            PrintWriter out = resp.getWriter();
            out.println(HtmlPage.header("Fat Rates", "Fat Rates", "ADMIN"));
            HttpSession session = req.getSession(true);
            String csrf = (String) session.getAttribute("fatRateCsrf");
            if (csrf == null) { byte[] token = new byte[32]; new SecureRandom().nextBytes(token); csrf = Base64.getUrlEncoder().withoutPadding().encodeToString(token); session.setAttribute("fatRateCsrf", csrf); }
            out.println("<h1>Fat Rate Chart</h1>");
            out.println("<form method='post' class='inline-form'><input type='hidden' name='csrf' value='" + csrf + "'>");
            out.println("<input type='hidden' name='action' value='save'>");
            out.println("<input type='number' step='0.1' name='fat' placeholder='Fat %' required>");
            out.println("<input type='number' step='0.01' name='rate' placeholder='Rate per Litre' required>");
            out.println("<button type='submit'>Save</button>");
            out.println("</form>");
            out.println("<table class='data-table'><tr><th>Fat %</th><th>Rate</th><th>Action</th></tr>");
            for (FatRate r : rates) {
                out.println("<tr><td>" + r.getFat() + "</td><td>" + r.getRate() + "</td><td>");
                out.println("<form method='post' class='inline-form'><input type='hidden' name='csrf' value='" + csrf + "'>");
                out.println("<input type='hidden' name='action' value='delete'>");
                out.println("<input type='hidden' name='fat' value='" + r.getFat() + "'>");
                out.println("<button type='submit'>Delete</button>");
                out.println("</form></td></tr>");
            }
            out.println("</table>");
            out.println(HtmlPage.footer());
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }

    private boolean hasAtMostOneDecimal(String value) {
        try { return new BigDecimal(value).stripTrailingZeros().scale() <= 1; }
        catch (NumberFormatException | NullPointerException ex) { return false; }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        String expected = session == null ? null : (String) session.getAttribute("fatRateCsrf");
        String supplied = req.getParameter("csrf");
        if (expected == null || supplied == null || !java.security.MessageDigest.isEqual(expected.getBytes(java.nio.charset.StandardCharsets.UTF_8), supplied.getBytes(java.nio.charset.StandardCharsets.UTF_8))) { resp.sendError(HttpServletResponse.SC_FORBIDDEN); return; }
        String action = req.getParameter("action");
        try {
            double fat = Double.parseDouble(req.getParameter("fat"));
            if (!Double.isFinite(fat) || fat < 0.1 || fat > 20 || !hasAtMostOneDecimal(req.getParameter("fat"))) { resp.sendRedirect(req.getContextPath() + "/admin/fatrates"); return; }
            FatRateDAO dao = new FatRateDAO();
            if ("save".equals(action)) {
                double rate = Double.parseDouble(req.getParameter("rate"));
                if (!Double.isFinite(rate) || rate <= 0 || rate > 999999.99) { resp.sendRedirect(req.getContextPath() + "/admin/fatrates"); return; }
                dao.upsert(fat, rate);
            } else if ("delete".equals(action)) {
                dao.delete(fat);
            }
            resp.sendRedirect(req.getContextPath() + "/admin/fatrates");
        } catch (NumberFormatException ex) {
            resp.sendRedirect(req.getContextPath() + "/admin/fatrates");
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }
}
