package com.milkapp.servlet;

import com.milkapp.dao.CustomerDAO;
import com.milkapp.dao.MilkCollectionDAO;
import com.milkapp.dao.PaymentDAO;
import com.milkapp.model.Customer;
import com.milkapp.util.HtmlPage;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.YearMonth;
import java.util.List;

@WebServlet("/admin/reports")
public class ReportsServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        YearMonth selected;
        try { selected = req.getParameter("month") == null ? YearMonth.now() : YearMonth.parse(req.getParameter("month")); }
        catch (RuntimeException ex) { resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid report month"); return; }
        if ("csv".equalsIgnoreCase(req.getParameter("export"))) {
            exportCsv(req, resp, selected);
            return;
        }
        resp.setContentType("text/html;charset=UTF-8");
        try {
            CustomerDAO customersDao = new CustomerDAO();
            MilkCollectionDAO milkDao = new MilkCollectionDAO();
            PaymentDAO paymentDao = new PaymentDAO();
            List<Customer> customers = customersDao.findAll();
            BigDecimal totalBilled = milkDao.sumAllAmountByMonth(selected);
            BigDecimal totalReceived = paymentDao.sumAllPaymentsForMonth(selected);
            BigDecimal totalBalance = totalBilled.subtract(totalReceived);
            StringBuilder page = new StringBuilder(HtmlPage.header("Financial Reports", "Reports", "ADMIN"));
            page.append("<h1>Financial Reports</h1><form method='get' class='inline-form'><label>Month</label><input type='month' name='month' value='").append(selected).append("'><button type='submit'>Generate</button><button type='submit' name='export' value='csv'>Export CSV</button></form>");
            page.append("<div class='card'><h2>Summary - ").append(selected).append("</h2><p>Total milk billed: <strong>").append(totalBilled).append("</strong></p><p>Total payments received: <strong>").append(totalReceived).append("</strong></p><p>Monthly net (billed minus payments): <strong>").append(totalBalance).append("</strong></p></div>");
            page.append("<h2>Customer-wise monthly totals</h2><table class='data-table'><tr><th>Customer ID</th><th>Customer</th><th>Phone</th><th>Milk billed</th><th>Payments</th><th>Monthly net</th></tr>");
            for (Customer customer : customers) {
                BigDecimal billed = milkDao.sumAmountExactByCustomerAndMonth(customer.getCustomerId(), selected);
                BigDecimal paid = paymentDao.sumByCustomerAndMonth(customer.getCustomerId(), selected);
                page.append("<tr><td>").append(customer.getCustomerId()).append("</td><td>").append(HtmlPage.escape(customer.getName())).append("</td><td>").append(HtmlPage.escape(customer.getPhone())).append("</td><td>").append(billed).append("</td><td>").append(paid).append("</td><td>").append(billed.subtract(paid)).append("</td></tr>");
            }
            page.append("</table><h2>Yearly trend - ").append(selected.getYear()).append("</h2><table class='data-table'><tr><th>Month</th><th>Milk billed</th><th>Payments received</th><th>Monthly net</th></tr>");
            for (int m = 1; m <= 12; m++) {
                YearMonth month = YearMonth.of(selected.getYear(), m);
                BigDecimal billed = milkDao.sumAllAmountByMonth(month);
                BigDecimal paid = paymentDao.sumAllPaymentsForMonth(month);
                page.append("<tr><td>").append(month).append("</td><td>").append(billed).append("</td><td>").append(paid).append("</td><td>").append(billed.subtract(paid)).append("</td></tr>");
            }
            page.append("</table>").append(HtmlPage.footer());
            resp.getWriter().println(page);
        } catch (SQLException e) { throw new ServletException("Unable to generate financial reports", e); }
    }

    private void exportCsv(HttpServletRequest req, HttpServletResponse resp, YearMonth month) throws IOException, ServletException {
        try {
            CustomerDAO customersDao = new CustomerDAO();
            MilkCollectionDAO milkDao = new MilkCollectionDAO();
            PaymentDAO paymentDao = new PaymentDAO();
            resp.setContentType("text/csv;charset=UTF-8");
            resp.setHeader("Content-Disposition", "attachment; filename=milk-financial-report-" + month + ".csv");
            java.io.PrintWriter out = resp.getWriter();
            out.println("Customer ID,Customer,Phone,Month,Milk Billed,Payments Received,Monthly Net (Billed - Payments)");
            for (Customer customer : customersDao.findAll()) {
                BigDecimal billed = milkDao.sumAmountExactByCustomerAndMonth(customer.getCustomerId(), month);
                BigDecimal paid = paymentDao.sumByCustomerAndMonth(customer.getCustomerId(), month);
                out.println(customer.getCustomerId() + "," + csv(customer.getName()) + "," + csv(customer.getPhone()) + "," + month + "," + billed + "," + paid + "," + billed.subtract(paid));
            }
            out.flush();
        } catch (SQLException e) { throw new ServletException("Unable to export financial report", e); }
    }

    private String csv(String value) {
        if (value == null) return "\"\"";
        String safe = value.replace("\"", "\"\"");
        if (!safe.isEmpty() && "=+-@".indexOf(safe.charAt(0)) >= 0) safe = "'" + safe;
        return "\"" + safe + "\"";
    }
}
