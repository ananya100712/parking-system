import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

/**
 * ExitVehicleServlet
 * 1) Finds the open parking record for the given vehicle number
 * 2) Computes fee = ceil(hours parked) * RATE_PER_HOUR (min 1 hour)
 * 3) Updates exit_time + fee
 * 4) Marks slot as Available
 */
public class ExitVehicleServlet extends HttpServlet {

    private static final double RATE_PER_HOUR = 30.0;   // ₹30/hr

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("username") == null) {
            response.sendRedirect("login.html");
            return;
        }

        String vehicleNumber = request.getParameter("vehicleNumber");
        response.setContentType("text/html");
        PrintWriter out = response.getWriter();

        if (vehicleNumber == null || vehicleNumber.trim().isEmpty()) {
            render(out, "error", "Vehicle number required.");
            return;
        }
        vehicleNumber = vehicleNumber.trim().toUpperCase();

        Connection con = null;
        try {
            con = DBConnection.getConnection();
            con.setAutoCommit(false);

            // Find active record (exit_time IS NULL) for this vehicle number.
            // Join vehicles and parking_records.
            int recordId = -1, slotId = -1;
            Timestamp entryTime = null;
            String slotNumber = null;

            String sel =
                "SELECT pr.record_id, pr.slot_id, pr.entry_time, ps.slot_number "
              + "FROM parking_records pr "
              + "JOIN vehicles v  ON pr.vehicle_id = v.vehicle_id "
              + "JOIN parking_slots ps ON pr.slot_id = ps.slot_id "
              + "WHERE v.vehicle_number = ? AND pr.exit_time IS NULL "
              + "ORDER BY pr.record_id DESC LIMIT 1";

            try (PreparedStatement ps = con.prepareStatement(sel)) {
                ps.setString(1, vehicleNumber);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        recordId   = rs.getInt("record_id");
                        slotId     = rs.getInt("slot_id");
                        entryTime  = rs.getTimestamp("entry_time");
                        slotNumber = rs.getString("slot_number");
                    }
                }
            }

            if (recordId == -1) {
                con.rollback();
                render(out, "error",
                    "No active parking record found for vehicle " + vehicleNumber);
                return;
            }

            // Calculate fee
            Timestamp exitTime = new Timestamp(System.currentTimeMillis());
            long diffMillis = exitTime.getTime() - entryTime.getTime();
            double hours = diffMillis / (1000.0 * 60 * 60);
            long billedHours = Math.max(1L, (long) Math.ceil(hours));
            double fee = billedHours * RATE_PER_HOUR;

            // Update parking_records
            try (PreparedStatement ps = con.prepareStatement(
                    "UPDATE parking_records SET exit_time=?, fee=? WHERE record_id=?")) {
                ps.setTimestamp(1, exitTime);
                ps.setDouble(2, fee);
                ps.setInt(3, recordId);
                ps.executeUpdate();
            }

            // Free the slot
            try (PreparedStatement ps = con.prepareStatement(
                    "UPDATE parking_slots SET status='Available' WHERE slot_id=?")) {
                ps.setInt(1, slotId);
                ps.executeUpdate();
            }

            con.commit();

            String msg = "Exit recorded for <strong>" + vehicleNumber + "</strong><br>"
                    + "Slot: <strong>" + slotNumber + "</strong><br>"
                    + "Duration: " + billedHours + " hour(s) (billed)<br>"
                    + "Fee: <strong>&#8377; " + String.format("%.2f", fee) + "</strong>";

            render(out, "success", msg);

        } catch (Exception e) {
            if (con != null) {
                try { con.rollback(); } catch (Exception ignored) {}
            }
            render(out, "error", "Error: " + e.getMessage());
        } finally {
            if (con != null) {
                try { con.setAutoCommit(true); con.close(); } catch (Exception ignored) {}
            }
        }
    }

    private void render(PrintWriter out, String type, String msg) {
        out.println("<!DOCTYPE html><html><head><meta charset='UTF-8'>"
                + "<title>Exit Result</title>"
                + "<link rel='stylesheet' href='css/style.css'></head><body>");
        DashboardServlet.renderNavbar(out);
        out.println("<div class='container' style='max-width:600px;'>");
        out.println("<h1>Exit Vehicle</h1>");
        out.println("<div class='alert alert-" + type + "'>" + msg + "</div>");
        out.println("<a href='DashboardServlet' class='back-link'>&larr; Back to Dashboard</a>");
        out.println("</div></body></html>");
    }
}
