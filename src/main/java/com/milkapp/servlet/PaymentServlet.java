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
            String status = req.getParameter("status");
            if ("saved".equals(status)) out.println("<p class='success' role='status'>Payment recorded successfully.</p>");
            if ("invalid".equals(status)) out.println("<p class='error' role='alert'>Enter a valid customer, positive amount, date and payment method.</p>");
            List<Customer> customers = new CustomerDAO().findAll();
            out.println("<form method='post' class='card inline-form'>");
            out.println("<label>Customer</label><select name='customerId' required><option value=''>Select customer</option>");
            for (Customer c : customers) out.println("<option value='" + c.getCustomerId() + "'>" + HtmlPage.escape(c.getName()) + " (" + c.getCustomerId() + ")</option>");
            out.println("</select><label>Payment date</label><input type='date' name='paymentDate' value='" + LocalDate.now() + "' required>");
            out.println("<label>Amount</label><input type='number' name='amount' min='0.01' max='99999999' step='0.01' required>");
            out.println("<label>Method</label><select name='method' required><option value='CASH'>Cash</option><option value='UPI'>UPI</option><option value='BANK_TRANSFER'>Bank transfer</option></select>");
            out.println("<label>Reference / note</label><input type='text' name='note' maxlength='255'><button type='submit'>Save payment</button></form>");
            out.println(HtmlPage.footer());
        } catch (SQLException e) { throw new ServletException("Unable to load payment screen", e); }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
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
        if (customerId <= 0 || amount.scale() > 2 || amount.compareTo(BigDecimal.ZERO) <= 0 || amount.precision() > 10
                || date.isAfter(LocalDate.now()) || !("CASH".equals(method) || "UPI".equals(method) || "BANK_TRANSFER".equals(method))) {
            resp.sendRedirect(req.getContextPath() + "/admin/payments?status=invalid"); return;
        }
        try {
            if (new CustomerDAO().findById(customerId) == null) {
                resp.sendRedirect(req.getContextPath() + "/admin/payments?status=invalid"); return;
            }
            new PaymentDAO().record(customerId, date, amount, method, req.getParameter("note"));
            resp.sendRedirect(req.getContextPath() + "/admin/payments?status=saved");
        } catch (SQLException e) { throw new ServletException("Unable to record payment", e); }
    }
}
