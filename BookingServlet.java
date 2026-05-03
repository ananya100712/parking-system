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
 * BookingServlet
 * Reserves a slot (must currently be Available).
 * Marks it as 'Reserved'.
 */
public class BookingServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("username") == null) {
            response.sendRedirect("login.html");
            return;
        }

        String slotNumber = request.getParameter("slotNumber");
        response.setContentType("text/html");
        PrintWriter out = response.getWriter();

        if (slotNumber == null || slotNumber.trim().isEmpty()) {
            render(out, "error", "Slot number required.");
            return;
        }
        slotNumber = slotNumber.trim().toUpperCase();

        try (Connection con = DBConnection.getConnection()) {

            // Check current status
            String status = null;
            int slotId = -1;
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT slot_id, status FROM parking_slots WHERE slot_number=?")) {
                ps.setString(1, slotNumber);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        slotId = rs.getInt("slot_id");
                        status = rs.getString("status");
                    }
                }
            }

            if (slotId == -1) {
                render(out, "error", "Slot " + slotNumber + " does not exist.");
                return;
            }

            if (!"Available".equalsIgnoreCase(status)) {
                render(out, "error",
                    "Slot " + slotNumber + " cannot be reserved (current status: " + status + ")");
                return;
            }

            // Reserve it
            try (PreparedStatement ps = con.prepareStatement(
                    "UPDATE parking_slots SET status='Reserved' WHERE slot_id=?")) {
                ps.setInt(1, slotId);
                ps.executeUpdate();
            }

            render(out, "success",
                "Slot <strong>" + slotNumber + "</strong> successfully reserved.");

        } catch (Exception e) {
            render(out, "error", "Error: " + e.getMessage());
        }
    }

    private void render(PrintWriter out, String type, String msg) {
        out.println("<!DOCTYPE html><html><head><meta charset='UTF-8'>"
                + "<title>Booking - ParkSys</title>"
                + "<link rel='stylesheet' href='css/style.css'></head><body>");
        DashboardServlet.renderNavbar(out);
        out.println("<div class='container' style='max-width:600px;'>");
        out.println("<h1>Slot Reservation</h1>");
        out.println("<div class='alert alert-" + type + "'>" + msg + "</div>");
        out.println("<a href='ViewSlotsServlet' class='back-link'>View Slots</a> &nbsp; ");
        out.println("<a href='DashboardServlet' class='back-link'>Dashboard</a>");
        out.println("</div></body></html>");
    }
}
