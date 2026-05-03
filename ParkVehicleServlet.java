import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Timestamp;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

/**
 * ParkVehicleServlet
 * 1) Inserts vehicle
 * 2) Finds the first Available slot
 * 3) Creates a parking_records row with entry_time = NOW
 * 4) Marks the slot as Occupied
 * All steps run in a single transaction.
 */
public class ParkVehicleServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        // Session guard
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("username") == null) {
            response.sendRedirect("login.html");
            return;
        }

        String vehicleNumber = request.getParameter("vehicleNumber");
        String vehicleType   = request.getParameter("vehicleType");

        response.setContentType("text/html");
        PrintWriter out = response.getWriter();

        if (vehicleNumber == null || vehicleNumber.trim().isEmpty()
                || vehicleType == null || vehicleType.trim().isEmpty()) {
            renderResult(out, "error", "All fields are required.", null);
            return;
        }

        Connection con = null;
        try {
            con = DBConnection.getConnection();
            con.setAutoCommit(false);   // transaction start

            // Step 1: Find first available slot
            int slotId = -1;
            String slotNumber = null;
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT slot_id, slot_number FROM parking_slots "
                  + "WHERE status='Available' ORDER BY slot_id LIMIT 1")) {
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        slotId     = rs.getInt("slot_id");
                        slotNumber = rs.getString("slot_number");
                    }
                }
            }

            if (slotId == -1) {
                con.rollback();
                renderResult(out, "error", "Sorry, no slots are available right now.", null);
                return;
            }

            // Step 2: Insert vehicle and capture generated ID
            int vehicleId;
            try (PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO vehicles (vehicle_number, vehicle_type) VALUES (?, ?)",
                    Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, vehicleNumber.trim().toUpperCase());
                ps.setString(2, vehicleType);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (!keys.next()) throw new Exception("Failed to create vehicle row");
                    vehicleId = keys.getInt(1);
                }
            }

            // Step 3: Create parking_records row
            Timestamp now = new Timestamp(System.currentTimeMillis());
            try (PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO parking_records (vehicle_id, slot_id, entry_time) "
                  + "VALUES (?, ?, ?)")) {
                ps.setInt(1, vehicleId);
                ps.setInt(2, slotId);
                ps.setTimestamp(3, now);
                ps.executeUpdate();
            }

            // Step 4: Mark slot as Occupied
            try (PreparedStatement ps = con.prepareStatement(
                    "UPDATE parking_slots SET status='Occupied' WHERE slot_id=?")) {
                ps.setInt(1, slotId);
                ps.executeUpdate();
            }

            con.commit();

            String msg = "Vehicle <strong>" + DashboardServlet.escape(vehicleNumber.toUpperCase())
                    + "</strong> parked at slot <strong>" + slotNumber
                    + "</strong> at " + now.toString().substring(0, 19);

            renderResult(out, "success", msg, null);

        } catch (Exception e) {
            if (con != null) {
                try { con.rollback(); } catch (Exception ignored) {}
            }
            renderResult(out, "error", "Error: " + e.getMessage(), null);
        } finally {
            if (con != null) {
                try { con.setAutoCommit(true); con.close(); } catch (Exception ignored) {}
            }
        }
    }

    private void renderResult(PrintWriter out, String type, String msg, String extra) {
        out.println("<!DOCTYPE html><html><head><meta charset='UTF-8'>"
                + "<title>Park Result</title>"
                + "<link rel='stylesheet' href='css/style.css'></head><body>");
        DashboardServlet.renderNavbar(out);
        out.println("<div class='container' style='max-width:600px;'>");
        out.println("<h1>Park Vehicle</h1>");
        out.println("<div class='alert alert-" + type + "'>" + msg + "</div>");
        if (extra != null) out.println(extra);
        out.println("<a href='DashboardServlet' class='back-link'>&larr; Back to Dashboard</a>");
        out.println("</div></body></html>");
    }
}
