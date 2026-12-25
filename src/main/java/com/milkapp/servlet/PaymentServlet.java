package com.milkapp.servlet;

import com.milkapp.dao.CustomerDAO;
import com.milkapp.dao.PaymentDAO;
import com.milkapp.model.Customer;
import com.milkapp.util.HtmlPage;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.IOException;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;

@WebServlet("/admin/payments")
public class PaymentServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("text/html;charset=UTF-8");
        try {
            PrintWriter out = resp.getWriter();
            out.println(HtmlPage.header("Payments", "Payments", "ADMIN"));
            out.println("<h1>Record Customer Payment</h1>");
            HttpSession session = req.getSession(true);
            String csrf = (String) session.getAttribute("paymentCsrf");
            if (csrf == null) { byte[] token = new byte[32]; new SecureRandom().nextBytes(token); csrf = Base64.getUrlEncoder().withoutPadding().encodeToString(token); session.setAttribute("paymentCsrf", csrf); }
            String status = req.getParameter("status");
            if ("saved".equals(status)) out.println("<p class='success' role='status'>Payment recorded successfully.</p>");
            if ("invalid".equals(status)) out.println("<p class='error' role='alert'>Enter a valid customer, positive amount, date and payment method.</p>");
            List<Customer> customers = new CustomerDAO().findAll();
            out.println("<form method='post' class='card inline-form'><input type='hidden' name='csrf' value='" + csrf + "'>");
            out.println("<label>Customer</label><select name='customerId' required><option value=''>Select customer</option>");
            for (Customer c : customers) out.println("<option value='" + c.getCustomerId() + "'>" + HtmlPage.escape(c.getName()) + " (" + c.getCustomerId() + ")</option>");
            out.println("</select><label>Payment date</label><input type='date' name='paymentDate' value='" + LocalDate.now() + "' required>");
            out.println("<label>Amount</label><input type='number' name='amount' min='0.01' max='99999999' step='0.01' required>");
            out.println("<label>Method</label><select name='method' required><option value='CASH'>Cash</option><option value='UPI'>UPI</option><option value='BANK_TRANSFER'>Bank transfer</option></select>");
            out.println("<label>Reference / note</label><input type='text' name='note' maxlength='255'><button type='submit'>Save payment</button></form>");
            out.println("<h2>Recent Payments</h2><table class='data-table'><tr><th>Receipt #</th><th>Customer</th><th>Date</th><th>Amount</th><th>Method</th><th>Reference</th></tr>");
            for (String[] row : new PaymentDAO().findRecent(100)) out.println("<tr><td><a href='" + req.getContextPath() + "/admin/payment-receipt?id=" + row[0] + "'>" + row[0] + "</a></td><td>" + HtmlPage.escape(row[1]) + "</td><td>" + row[2] + "</td><td>" + row[3] + "</td><td>" + row[4] + "</td><td>" + HtmlPage.escape(row[5]) + "</td></tr>");
            out.println("</table>");
            out.println(HtmlPage.footer());
        } catch (SQLException e) { throw new ServletException("Unable to load payment screen", e); }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        String expectedToken = session == null ? null : (String) session.getAttribute("paymentCsrf");
        String suppliedToken = req.getParameter("csrf");
        if (expectedToken == null || suppliedToken == null || !java.security.MessageDigest.isEqual(expectedToken.getBytes(java.nio.charset.StandardCharsets.UTF_8), suppliedToken.getBytes(java.nio.charset.StandardCharsets.UTF_8))) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Invalid form token. Reload the payment page and try again."); return;
        }
        int customerId;
        BigDecimal amount;
        LocalDate date;
        String method = req.getParameter("method");
        try {
            customerId = Integer.parseInt(req.getParameter("customerId"));
            amount = new BigDecimal(req.getParameter("amount"));
            date = LocalDate.parse(req.getParameter("paymentDate"));
        } catch (RuntimeException ex) {
            resp.sendRedirect(req.getContextPath() + "/admin/payments?status=invalid"); return;
        }
        String note = req.getParameter("note");
        if (note != null) note = note.trim();
        if (customerId <= 0 || amount.scale() > 2 || amount.compareTo(BigDecimal.ZERO) <= 0 || amount.precision() > 10
                || date.isAfter(LocalDate.now()) || !("CASH".equals(method) || "UPI".equals(method) || "BANK_TRANSFER".equals(method))
                || (note != null && note.length() > 255)) {
            resp.sendRedirect(req.getContextPath() + "/admin/payments?status=invalid"); return;
        }
        try {
            if (new CustomerDAO().findById(customerId) == null) {
                resp.sendRedirect(req.getContextPath() + "/admin/payments?status=invalid"); return;
            }
            new PaymentDAO().record(customerId, date, amount, method, note);
            resp.sendRedirect(req.getContextPath() + "/admin/payments?status=saved");
        } catch (SQLException e) { throw new ServletException("Unable to record payment", e); }
    }
}
