package com.milkapp.servlet;

import com.milkapp.dao.CustomerDAO;
import com.milkapp.dao.MilkCollectionDAO;
import com.milkapp.dao.PaymentDAO;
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
import java.time.YearMonth;
import java.util.List;

@WebServlet("/admin/monthly-bill")
public class MonthlyBillServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("text/html;charset=UTF-8");
        String customerIdParam = req.getParameter("customerId");
        String monthParam = req.getParameter("month");
        try {
            PrintWriter out = resp.getWriter();
            out.println(HtmlPage.header("Monthly Bill", "Monthly Bill", "ADMIN"));
            out.println("<h1>Monthly Bill</h1>");
            YearMonth month;
            try { month = (monthParam != null && !monthParam.isEmpty()) ? YearMonth.parse(monthParam) : YearMonth.now(); }
            catch (RuntimeException ex) { month = YearMonth.now(); }
            out.println("<form method='get' class='inline-form'><input type='number' min='1' name='customerId' placeholder='Customer ID' value='" + HtmlPage.escape(customerIdParam) + "' required><input type='month' name='month' value='" + month + "'><button type='submit'>View Bill</button></form>");
            if (customerIdParam != null && !customerIdParam.trim().isEmpty()) {
                int customerId;
                try { customerId = Integer.parseInt(customerIdParam); }
                catch (NumberFormatException ex) { out.println("<p class='error'>Invalid customer ID.</p>"); out.println(HtmlPage.footer()); return; }
                Customer c = new CustomerDAO().findById(customerId);
                if (c != null) {
                    MilkCollectionDAO mcDao = new MilkCollectionDAO();
                    List<MilkCollection> entries = mcDao.findByCustomerAndMonth(customerId, month);
                    BigDecimal billed = mcDao.sumAmountExactByCustomerAndMonth(customerId, month);
                    BigDecimal paid = new PaymentDAO().sumByCustomerAndMonth(customerId, month);
                    BigDecimal balance = billed.subtract(paid);
                    out.println("<h2>" + HtmlPage.escape(c.getName()) + " - " + month + "</h2>");
                    out.println("<table class='data-table'><tr><th>Date</th><th>Shift</th><th>Qty (L)</th><th>Fat %</th><th>Rate</th><th>Amount</th></tr>");
                    for (MilkCollection mc : entries) out.println("<tr><td>" + mc.getEntryDate() + "</td><td>" + mc.getShift() + "</td><td>" + mc.getMilkQty() + "</td><td>" + mc.getFat() + "</td><td>" + mc.getRate() + "</td><td>" + mc.getAmount() + "</td></tr>");
                    out.println("</table><div class='card'><p>Total milk bill: " + billed + "</p><p>Payments received: " + paid + "</p><strong>Monthly net (bill minus payments): " + balance + "</strong></div>");
                } else out.println("<p>Customer not found.</p>");
            }
            out.println(HtmlPage.footer());
        } catch (SQLException e) { throw new ServletException("Unable to load monthly bill", e); }
    }
}
