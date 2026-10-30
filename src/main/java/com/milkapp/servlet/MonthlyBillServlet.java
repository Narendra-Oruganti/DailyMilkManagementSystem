package com.milkapp.servlet;

import com.milkapp.dao.CustomerDAO;
import com.milkapp.dao.MilkCollectionDAO;
import com.milkapp.model.Customer;
import com.milkapp.model.MilkCollection;
import com.milkapp.util.HtmlPage;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.IOException;
import java.io.PrintWriter;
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
            YearMonth month = (monthParam != null && !monthParam.isEmpty()) ? YearMonth.parse(monthParam) : YearMonth.now();

            out.println("<form method='get' class='inline-form'>");
            out.println("<input type='number' name='customerId' placeholder='Customer ID' value='" +
                    (customerIdParam != null ? customerIdParam : "") + "' required>");
            out.println("<input type='month' name='month' value='" + month + "'>");
            out.println("<button type='submit'>View Bill</button>");
            out.println("</form>");

            if (customerIdParam != null && !customerIdParam.isEmpty()) {
                int customerId = Integer.parseInt(customerIdParam);
                Customer c = new CustomerDAO().findById(customerId);
                if (c != null) {
                    MilkCollectionDAO mcDao = new MilkCollectionDAO();
                    List<MilkCollection> entries = mcDao.findByCustomerAndMonth(customerId, month);
                    double total = mcDao.sumAmountByCustomerAndMonth(customerId, month);
                    out.println("<h2>" + HtmlPage.escape(c.getName()) + " - " + month + "</h2>");
                    out.println("<table class='data-table'><tr><th>Date</th><th>Shift</th><th>Qty (L)</th><th>Fat %</th><th>Rate</th><th>Amount</th></tr>");
                    for (MilkCollection mc : entries) {
                        out.println("<tr><td>" + mc.getEntryDate() + "</td><td>" + mc.getShift() + "</td><td>" +
                                mc.getMilkQty() + "</td><td>" + mc.getFat() + "</td><td>" + mc.getRate() + "</td><td>" +
                                mc.getAmount() + "</td></tr>");
                    }
                    out.println("</table>");
                    out.println("<div class='card'><strong>Total Payable: " + total + "</strong></div>");
                } else {
                    out.println("<p>Customer not found.</p>");
                }
            }
            out.println(HtmlPage.footer());
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }
}
