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
 * DashboardServlet
 * Renders live stats: total vehicles, total revenue, slot summary.
 * Requires an active session.
 */
public class DashboardServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        // Session guard
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("username") == null) {
            response.sendRedirect("login.html");
            return;
        }

        String username = (String) session.getAttribute("username");
        String role     = (String) session.getAttribute("role");

        response.setContentType("text/html");
        PrintWriter out = response.getWriter();

        int totalVehicles = 0;
        double totalRevenue = 0.0;
        int available = 0, occupied = 0, reserved = 0;

        try (Connection con = DBConnection.getConnection()) {

            // Total vehicles ever recorded
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT COUNT(*) FROM vehicles");
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) totalVehicles = rs.getInt(1);
            }

            // Total revenue from completed records
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT IFNULL(SUM(fee),0) FROM parking_records WHERE exit_time IS NOT NULL");
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) totalRevenue = rs.getDouble(1);
            }

            // Slot status counts
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT status, COUNT(*) FROM parking_slots GROUP BY status");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String st = rs.getString(1);
                    int cnt  = rs.getInt(2);
                    if ("Available".equalsIgnoreCase(st)) available = cnt;
                    else if ("Occupied".equalsIgnoreCase(st)) occupied = cnt;
                    else if ("Reserved".equalsIgnoreCase(st)) reserved = cnt;
                }
            }

        } catch (Exception e) {
            out.println("<h2>Database error: " + e.getMessage() + "</h2>");
            return;
        }

        // ---------- Render HTML ----------
        out.println("<!DOCTYPE html><html><head><meta charset='UTF-8'>"
                + "<title>Dashboard - ParkSys</title>"
                + "<link rel='stylesheet' href='css/style.css'></head><body>");

        renderNavbar(out);

        out.println("<div class='container'>");
        out.println("<h1>Welcome, " + escape(username)
                + " <small style='font-size:1rem;color:#64748b;'>("
                + escape(role) + ")</small></h1>");

        out.println("<div class='dashboard-grid'>");
        out.println(statCard("Total Vehicles", String.valueOf(totalVehicles)));
        out.println(statCard("Total Revenue", "&#8377; " + String.format("%.2f", totalRevenue)));
        out.println(statCard("Available", String.valueOf(available)));
        out.println(statCard("Occupied", String.valueOf(occupied)));
        out.println(statCard("Reserved", String.valueOf(reserved)));
        out.println("</div>");

        out.println("<h2>Quick Actions</h2>");
        out.println("<div class='action-grid'>"
                + "<a href='park.html'     class='action-card'>&#128665; Park Vehicle</a>"
                + "<a href='exit.html'     class='action-card'>&#128666; Exit Vehicle</a>"
                + "<a href='ViewSlotsServlet' class='action-card'>&#127359; View Slots</a>"
                + "<a href='search.html'   class='action-card'>&#128269; Search</a>"
                + "<a href='booking.html'  class='action-card'>&#128197; Reserve</a>"
                + "</div>");

        out.println("</div></body></html>");
    }

    private String statCard(String title, String value) {
        return "<div class='stat-card'><h3>" + title + "</h3>"
                + "<div class='value'>" + value + "</div></div>";
    }

    static void renderNavbar(PrintWriter out) {
        out.println("<nav class='navbar'>"
                + "<h2>&#127359; ParkSys</h2>"
                + "<ul>"
                + "<li><a href='DashboardServlet'>Dashboard</a></li>"
                + "<li><a href='park.html'>Park</a></li>"
                + "<li><a href='exit.html'>Exit</a></li>"
                + "<li><a href='ViewSlotsServlet'>Slots</a></li>"
                + "<li><a href='search.html'>Search</a></li>"
                + "<li><a href='booking.html'>Book</a></li>"
                + "<li><a href='LogoutServlet' class='logout'>Logout</a></li>"
                + "</ul></nav>");
    }

    static String escape(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
