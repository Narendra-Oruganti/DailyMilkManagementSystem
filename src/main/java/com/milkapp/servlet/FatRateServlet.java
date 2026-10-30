package com.milkapp.servlet;

import com.milkapp.dao.FatRateDAO;
import com.milkapp.model.FatRate;
import com.milkapp.util.HtmlPage;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.SQLException;
import java.util.List;

@WebServlet("/admin/fatrates")
public class FatRateServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("text/html;charset=UTF-8");
        try {
            List<FatRate> rates = new FatRateDAO().findAll();
            PrintWriter out = resp.getWriter();
            out.println(HtmlPage.header("Fat Rates", "Fat Rates", "ADMIN"));
            out.println("<h1>Fat Rate Chart</h1>");
            out.println("<form method='post' class='inline-form'>");
            out.println("<input type='hidden' name='action' value='save'>");
            out.println("<input type='number' step='0.1' name='fat' placeholder='Fat %' required>");
            out.println("<input type='number' step='0.01' name='rate' placeholder='Rate per Litre' required>");
            out.println("<button type='submit'>Save</button>");
            out.println("</form>");
            out.println("<table class='data-table'><tr><th>Fat %</th><th>Rate</th><th>Action</th></tr>");
            for (FatRate r : rates) {
                out.println("<tr><td>" + r.getFat() + "</td><td>" + r.getRate() + "</td><td>");
                out.println("<form method='post' class='inline-form'>");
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

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String action = req.getParameter("action");
        try {
            double fat = Double.parseDouble(req.getParameter("fat"));
            FatRateDAO dao = new FatRateDAO();
            if ("save".equals(action)) {
                double rate = Double.parseDouble(req.getParameter("rate"));
                dao.upsert(fat, rate);
            } else if ("delete".equals(action)) {
                dao.delete(fat);
            }
            resp.sendRedirect(req.getContextPath() + "/admin/fatrates");
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }
}
