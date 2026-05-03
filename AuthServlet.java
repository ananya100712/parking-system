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
 * AuthServlet
 * Handles both LOGIN and REGISTER based on the hidden 'action' form field.
 * Uses PreparedStatement to prevent SQL injection.
 */
public class AuthServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String action = request.getParameter("action");

        if ("register".equalsIgnoreCase(action)) {
            handleRegister(request, response);
        } else {
            handleLogin(request, response);
        }
    }

    // ---------- LOGIN ----------
    private void handleLogin(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        String username = request.getParameter("username");
        String password = request.getParameter("password");
        response.setContentType("text/html");
        PrintWriter out = response.getWriter();

        String sql = "SELECT user_id, role FROM users WHERE username=? AND password=?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, username);
            ps.setString(2, password);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    // Credentials OK - create a session
                    HttpSession session = request.getSession();
                    session.setAttribute("username", username);
                    session.setAttribute("role", rs.getString("role"));
                    session.setAttribute("userId", rs.getInt("user_id"));

                    response.sendRedirect("DashboardServlet");
                } else {
                    sendAlertPage(out, "error",
                            "Invalid username or password",
                            "login.html", "Try Again");
                }
            }
        } catch (Exception e) {
            sendAlertPage(out, "error",
                    "Database error: " + e.getMessage(),
                    "login.html", "Back");
        }
    }

    // ---------- REGISTER ----------
    private void handleRegister(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        String username = request.getParameter("username");
        String password = request.getParameter("password");
        String role     = request.getParameter("role");
        response.setContentType("text/html");
        PrintWriter out = response.getWriter();

        // Server-side validation
        if (username == null || username.trim().length() < 3
                || password == null || password.trim().length() < 4) {
            sendAlertPage(out, "error",
                    "Username must be 3+ chars and password 4+ chars",
                    "login.html", "Back");
            return;
        }
        if (role == null || (!role.equals("admin") && !role.equals("user"))) {
            role = "user";
        }

        String checkSql  = "SELECT user_id FROM users WHERE username=?";
        String insertSql = "INSERT INTO users (username, password, role) VALUES (?, ?, ?)";

        try (Connection con = DBConnection.getConnection()) {

            // 1) Check if username already exists
            try (PreparedStatement check = con.prepareStatement(checkSql)) {
                check.setString(1, username);
                try (ResultSet rs = check.executeQuery()) {
                    if (rs.next()) {
                        sendAlertPage(out, "error",
                                "Username already exists. Choose another.",
                                "login.html", "Back");
                        return;
                    }
                }
            }

            // 2) Insert new user
            try (PreparedStatement ins = con.prepareStatement(insertSql)) {
                ins.setString(1, username);
                ins.setString(2, password);
                ins.setString(3, role);
                ins.executeUpdate();
            }

            sendAlertPage(out, "success",
                    "Registration successful! You can now log in.",
                    "login.html", "Go to Login");

        } catch (Exception e) {
            sendAlertPage(out, "error",
                    "Database error: " + e.getMessage(),
                    "login.html", "Back");
        }
    }

    /**
     * Renders a small styled result page using PrintWriter (no JSP).
     */
    private void sendAlertPage(PrintWriter out, String type, String message,
                               String backUrl, String backLabel) {
        out.println("<!DOCTYPE html><html><head>"
                + "<meta charset='UTF-8'><title>ParkSys</title>"
                + "<link rel='stylesheet' href='css/style.css'></head>"
                + "<body><div class='container' style='max-width:500px;text-align:center;'>"
                + "<div class='alert alert-" + type + "'>" + message + "</div>"
                + "<a href='" + backUrl + "' class='btn-primary' "
                + "style='display:inline-block;width:auto;padding:10px 20px;"
                + "text-decoration:none;'>" + backLabel + "</a>"
                + "</div></body></html>");
    }
}
