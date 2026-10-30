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
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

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
            out.println("<h1>Milk Collection Entry</h1>");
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
                int customerId = Integer.parseInt(customerIdParam);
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
                    out.println(entryForm(customerId, "MORNING", morningQty, morningFat));
                    out.println(entryForm(customerId, "EVENING", eveningQty, eveningFat));
                }
            }
            out.println(HtmlPage.footer());
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }

    private String entryForm(int customerId, String shift, double qty, double fat) {
        StringBuilder sb = new StringBuilder();
        sb.append("<form method='post' class='card inline-form'>");
        sb.append("<input type='hidden' name='customerId' value='").append(customerId).append("'>");
        sb.append("<input type='hidden' name='shift' value='").append(shift).append("'>");
        sb.append("<label>").append(shift).append("</label>");
        sb.append("<input type='number' step='0.01' name='milkQty' placeholder='Milk Qty (L)' value='").append(qty == 0 ? "" : qty).append("' required>");
        sb.append("<input type='number' step='0.1' name='fat' placeholder='Fat %' value='").append(fat == 0 ? "" : fat).append("' required>");
        sb.append("<button type='submit'>Save ").append(shift).append("</button>");
        sb.append("</form>");
        return sb.toString();
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            int customerId = Integer.parseInt(req.getParameter("customerId"));
            String shift = req.getParameter("shift");
            double milkQty = Double.parseDouble(req.getParameter("milkQty"));
            double fat = Double.parseDouble(req.getParameter("fat"));

            Double rate = new FatRateDAO().findRateByFat(fat);
            if (rate == null) {
                rate = 0.0;
            }
            double amount = milkQty * rate;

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
            throw new ServletException(e);
        }
    }
}
