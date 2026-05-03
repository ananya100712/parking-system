import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

/**
 * ViewSlotsServlet
 * Generates a color-coded grid of all parking slots.
 * Green=Available, Red=Occupied, Yellow=Reserved.
 */
public class ViewSlotsServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("username") == null) {
            response.sendRedirect("login.html");
            return;
        }

        response.setContentType("text/html");
        PrintWriter out = response.getWriter();

        out.println("<!DOCTYPE html><html><head><meta charset='UTF-8'>"
                + "<title>View Slots - ParkSys</title>"
                + "<link rel='stylesheet' href='css/style.css'></head><body>");

        DashboardServlet.renderNavbar(out);

        out.println("<div class='container'>");
        out.println("<h1>Parking Slots (Live)</h1>");

        out.println("<div class='legend'>"
                + "<div class='legend-item'><div class='legend-box' style='background:#22c55e'></div>Available</div>"
                + "<div class='legend-item'><div class='legend-box' style='background:#ef4444'></div>Occupied</div>"
                + "<div class='legend-item'><div class='legend-box' style='background:#eab308'></div>Reserved</div>"
                + "</div>");

        out.println("<div class='slots-grid'>");

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                 "SELECT slot_number, status FROM parking_slots ORDER BY slot_id");
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                String num    = rs.getString("slot_number");
                String status = rs.getString("status");
                String cls    = status.toLowerCase();   // available/occupied/reserved
                out.println("<div class='slot " + cls + "'>"
                        + "<div class='num'>" + num + "</div>"
                        + "<div class='status'>" + status + "</div>"
                        + "</div>");
            }
        } catch (Exception e) {
            out.println("<p class='alert alert-error'>Error: " + e.getMessage() + "</p>");
        }

        out.println("</div>");   // end slots-grid
        out.println("<a href='DashboardServlet' class='back-link'>&larr; Back to Dashboard</a>");
        out.println("</div></body></html>");
    }
}
