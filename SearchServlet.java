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
 * SearchServlet
 * Shows full parking history of a vehicle (by vehicle number).
 */
public class SearchServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("username") == null) {
            response.sendRedirect("login.html");
            return;
        }

        String vehicleNumber = request.getParameter("vehicleNumber");
        response.setContentType("text/html");
        PrintWriter out = response.getWriter();

        out.println("<!DOCTYPE html><html><head><meta charset='UTF-8'>"
                + "<title>Search - ParkSys</title>"
                + "<link rel='stylesheet' href='css/style.css'></head><body>");
        DashboardServlet.renderNavbar(out);
        out.println("<div class='container'>");
        out.println("<h1>Search Result</h1>");

        if (vehicleNumber == null || vehicleNumber.trim().isEmpty()) {
            out.println("<div class='alert alert-error'>Please enter a vehicle number.</div>");
            out.println("<a href='search.html' class='back-link'>&larr; Back</a>");
            out.println("</div></body></html>");
            return;
        }
        vehicleNumber = vehicleNumber.trim().toUpperCase();
        out.println("<p>Showing history for <strong>" + DashboardServlet.escape(vehicleNumber) + "</strong></p>");

        String sql =
              "SELECT pr.record_id, v.vehicle_number, v.vehicle_type, ps.slot_number, "
            + "       pr.entry_time, pr.exit_time, pr.fee "
            + "FROM parking_records pr "
            + "JOIN vehicles v  ON pr.vehicle_id = v.vehicle_id "
            + "JOIN parking_slots ps ON pr.slot_id = ps.slot_id "
            + "WHERE v.vehicle_number = ? "
            + "ORDER BY pr.record_id DESC";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, vehicleNumber);

            try (ResultSet rs = ps.executeQuery()) {
                boolean any = false;
                out.println("<table>");
                out.println("<tr><th>Record ID</th><th>Vehicle</th><th>Type</th>"
                        + "<th>Slot</th><th>Entry</th><th>Exit</th><th>Fee (&#8377;)</th></tr>");

                while (rs.next()) {
                    any = true;
                    String exit = rs.getTimestamp("exit_time") == null
                            ? "<em>still parked</em>"
                            : rs.getTimestamp("exit_time").toString().substring(0, 19);

                    out.println("<tr>"
                            + "<td>" + rs.getInt("record_id") + "</td>"
                            + "<td>" + rs.getString("vehicle_number") + "</td>"
                            + "<td>" + rs.getString("vehicle_type") + "</td>"
                            + "<td>" + rs.getString("slot_number") + "</td>"
                            + "<td>" + rs.getTimestamp("entry_time").toString().substring(0, 19) + "</td>"
                            + "<td>" + exit + "</td>"
                            + "<td>" + String.format("%.2f", rs.getDouble("fee")) + "</td>"
                            + "</tr>");
                }
                out.println("</table>");

                if (!any) {
                    out.println("<div class='alert alert-error'>"
                            + "No records found for " + DashboardServlet.escape(vehicleNumber)
                            + "</div>");
                }
            }

        } catch (Exception e) {
            out.println("<div class='alert alert-error'>Error: " + e.getMessage() + "</div>");
        }

        out.println("<a href='search.html' class='back-link'>&larr; New Search</a> &nbsp; ");
        out.println("<a href='DashboardServlet' class='back-link'>Dashboard</a>");
        out.println("</div></body></html>");
    }

    // Allow form submission via GET/POST
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        doGet(request, response);
    }
}
