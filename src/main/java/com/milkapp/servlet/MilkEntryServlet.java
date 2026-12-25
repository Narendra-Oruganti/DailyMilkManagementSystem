package com.milkapp.servlet;

import com.milkapp.dao.CustomerDAO;
import com.milkapp.dao.FatRateDAO;
import com.milkapp.dao.MilkCollectionDAO;
import com.milkapp.model.Customer;
import com.milkapp.model.MilkCollection;
import com.milkapp.util.HtmlPage;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.IOException;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.security.SecureRandom;
import java.util.Base64;

@WebServlet("/admin/milk-entry")
public class MilkEntryServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("text/html;charset=UTF-8");
        String customerIdParam = req.getParameter("customerId");
        String q = req.getParameter("q");
        try {
            PrintWriter out = resp.getWriter();
            out.println(HtmlPage.header("Milk Entry", "Milk Entry", "ADMIN"));
            HttpSession session = req.getSession(true);
            String csrf = (String) session.getAttribute("milkEntryCsrf");
            if (csrf == null) { byte[] token = new byte[32]; new SecureRandom().nextBytes(token); csrf = Base64.getUrlEncoder().withoutPadding().encodeToString(token); session.setAttribute("milkEntryCsrf", csrf); }
            out.println("<h1>Milk Collection Entry</h1>");
            String error = req.getParameter("error");
            if ("invalid".equals(error)) {
                out.println("<p class='error' role='alert'>Enter a valid positive quantity, valid fat percentage, and a supported shift.</p>");
            } else if ("rate".equals(error)) {
                out.println("<p class='error' role='alert'>No milk rate is configured for that fat percentage. Configure the rate before saving this entry.</p>");
            }
            out.println("<form method='get' class='inline-form'>");
            out.println("<input type='text' name='q' placeholder='Search customer by name or phone' value='" + HtmlPage.escape(q) + "'>");
            out.println("<button type='submit'>Search</button>");
            out.println("</form>");

            CustomerDAO customerDao = new CustomerDAO();
            if (q != null && !q.trim().isEmpty()) {
                List<Customer> results = customerDao.search(q.trim());
                out.println("<table class='data-table'><tr><th>ID</th><th>Name</th><th>Phone</th><th>Village</th><th>Action</th></tr>");
                for (Customer c : results) {
                    out.println("<tr><td>" + c.getCustomerId() + "</td><td>" + HtmlPage.escape(c.getName()) + "</td><td>" +
                            HtmlPage.escape(c.getPhone()) + "</td><td>" + HtmlPage.escape(c.getVillage()) + "</td><td>" +
                            "<a href='" + req.getContextPath() + "/admin/milk-entry?customerId=" + c.getCustomerId() + "'>Select</a></td></tr>");
                }
                out.println("</table>");
            }

            if (customerIdParam != null) {
                int customerId;
                try {
                    customerId = Integer.parseInt(customerIdParam);
                } catch (NumberFormatException ex) {
                    customerId = -1;
                }
                if (customerId <= 0) {
                    out.println("<p class='error' role='alert'>Invalid customer selection. Search and select a valid customer.</p>");
                } else {
                    Customer c = customerDao.findById(customerId);
                    if (c != null) {
                        LocalDate today = LocalDate.now();
                        List<MilkCollection> todays = new MilkCollectionDAO().findByCustomerAndDate(customerId, today);
                        double morningQty = 0, morningFat = 0, eveningQty = 0, eveningFat = 0;
                        for (MilkCollection mc : todays) {
                            if ("MORNING".equals(mc.getShift())) {
                                morningQty = mc.getMilkQty();
                                morningFat = mc.getFat();
                            } else {
                                eveningQty = mc.getMilkQty();
                                eveningFat = mc.getFat();
                            }
                        }
                        out.println("<h2>Entry for " + HtmlPage.escape(c.getName()) + " (" + today + ")</h2>");
                        out.println(entryForm(customerId, "MORNING", morningQty, morningFat, csrf));
                        out.println(entryForm(customerId, "EVENING", eveningQty, eveningFat, csrf));
                    } else {
                        out.println("<p class='error' role='alert'>Customer not found. Search and select a valid customer.</p>");
                    }
                }
            }
            out.println(HtmlPage.footer());
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }

    private boolean hasAtMostOneDecimal(String value) {
        try { return new BigDecimal(value).stripTrailingZeros().scale() <= 1; }
        catch (NumberFormatException | NullPointerException ex) { return false; }
    }

    private String entryForm(int customerId, String shift, double qty, double fat, String csrf) {
        StringBuilder sb = new StringBuilder();
        sb.append("<form method='post' class='card inline-form'>");
        sb.append("<input type='hidden' name='csrf' value='").append(csrf).append("'>");
        sb.append("<input type='hidden' name='customerId' value='").append(customerId).append("'>");
        sb.append("<input type='hidden' name='shift' value='").append(shift).append("'>");
        sb.append("<label>").append(shift).append("</label>");
        sb.append("<input type='number' min='0.01' step='0.01' name='milkQty' placeholder='Milk Qty (L)' value='").append(qty == 0 ? "" : qty).append("' required>");
        sb.append("<input type='number' min='0.1' max='20' step='0.1' name='fat' placeholder='Fat %' value='").append(fat == 0 ? "" : fat).append("' required>");
        sb.append("<button type='submit'>Save ").append(shift).append("</button>");
        sb.append("</form>");
        return sb.toString();
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        String expected = session == null ? null : (String) session.getAttribute("milkEntryCsrf");
        String supplied = req.getParameter("csrf");
        if (expected == null || supplied == null || !java.security.MessageDigest.isEqual(expected.getBytes(java.nio.charset.StandardCharsets.UTF_8), supplied.getBytes(java.nio.charset.StandardCharsets.UTF_8))) { resp.sendError(HttpServletResponse.SC_FORBIDDEN); return; }
        String customerIdParam = req.getParameter("customerId");
        String shift = req.getParameter("shift");
        String quantityParam = req.getParameter("milkQty");
        String fatParam = req.getParameter("fat");

        final int customerId;
        final double milkQty;
        final double fat;
        if (!"MORNING".equals(shift) && !"EVENING".equals(shift)) {
            resp.sendRedirect(req.getContextPath() + "/admin/milk-entry?error=invalid");
            return;
        }
        try {
            customerId = Integer.parseInt(customerIdParam);
            milkQty = Double.parseDouble(quantityParam);
            fat = Double.parseDouble(fatParam);
        } catch (NumberFormatException | NullPointerException ex) {
            resp.sendRedirect(req.getContextPath() + "/admin/milk-entry?error=invalid");
            return;
        }
        if (customerId <= 0 || !Double.isFinite(milkQty) || milkQty <= 0 || milkQty > 9999.99
                || !Double.isFinite(fat) || fat <= 0 || fat > 20 || !hasAtMostOneDecimal(fatParam)) {
            resp.sendRedirect(req.getContextPath() + "/admin/milk-entry?error=invalid");
            return;
        }

        try {
            Double rate = new FatRateDAO().findRateByFat(fat);
            if (rate == null || !Double.isFinite(rate) || rate <= 0) {
                resp.sendRedirect(req.getContextPath() + "/admin/milk-entry?customerId=" + customerId + "&error=rate");
                return;
            }

            double amount = milkQty * rate;
            if (!Double.isFinite(amount) || amount > 99999999.99) {
                resp.sendRedirect(req.getContextPath() + "/admin/milk-entry?customerId=" + customerId + "&error=invalid");
                return;
            }

            MilkCollection mc = new MilkCollection();
            mc.setCustomerId(customerId);
            mc.setEntryDate(LocalDate.now());
            mc.setShift(shift);
            mc.setMilkQty(milkQty);
            mc.setFat(fat);
            mc.setRate(rate);
            mc.setAmount(amount);
            new MilkCollectionDAO().upsert(mc);

            resp.sendRedirect(req.getContextPath() + "/admin/milk-entry?customerId=" + customerId);
        } catch (SQLException e) {
            throw new ServletException("Unable to save milk collection entry", e);
        }
    }
}
