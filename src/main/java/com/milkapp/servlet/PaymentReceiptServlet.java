package com.milkapp.servlet;

import com.milkapp.dao.PaymentDAO;
import com.milkapp.util.HtmlPage;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.SQLException;

@WebServlet("/admin/payment-receipt")
public class PaymentReceiptServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        long id;
        try { id = Long.parseLong(req.getParameter("id")); }
        catch (RuntimeException ex) { resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid receipt number"); return; }
        if (id <= 0) { resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid receipt number"); return; }
        resp.setContentType("text/html;charset=UTF-8");
        try {
            String[] p = new PaymentDAO().findById(id);
            if (p == null) { resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Receipt not found"); return; }
            PrintWriter out = resp.getWriter();
            out.println(HtmlPage.header("Payment Receipt", "Payments", "ADMIN"));
            out.println("<div class='card'><h1>Payment Receipt</h1><p><strong>Receipt #:</strong> " + p[0] + "</p><p><strong>Customer:</strong> " + HtmlPage.escape(p[1]) + "</p><p><strong>Phone:</strong> " + HtmlPage.escape(p[2]) + "</p><p><strong>Date:</strong> " + p[3] + "</p><p><strong>Amount received:</strong> " + p[4] + "</p><p><strong>Payment method:</strong> " + p[5] + "</p><p><strong>Reference:</strong> " + HtmlPage.escape(p[6]) + "</p><button onclick='window.print()'>Print receipt</button></div>");
            out.println(HtmlPage.footer());
        } catch (SQLException e) { throw new ServletException("Unable to load payment receipt", e); }
    }
}
