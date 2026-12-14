package com.vit.booking.api;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.vit.booking.exception.BookingValidationException;
import com.vit.booking.model.Booking;
import com.vit.booking.model.BookingStatus;
import com.vit.booking.repository.OracleConnectionConfig;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class BookingApiServer {
    private static final int PORT = 8080;

    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);

        server.createContext("/api/health", exchange -> {
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendOptions(exchange);
                return;
            }
            sendJson(exchange, 200, "{\"status\":\"ok\",\"db\":\"FREEPDB1\"}");
        });

        server.createContext("/api/resources", BookingApiServer::handleResources);
        server.createContext("/api/bookings", BookingApiServer::handleBookings);
        server.createContext("/api/bookings/cancel", BookingApiServer::handleCancelBooking);

        server.start();
        System.out.println("Booking API server running on http://localhost:" + PORT);
    }

    private static void handleResources(HttpExchange exchange) throws IOException {
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendOptions(exchange);
            return;
        }
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, 405, "{\"error\":\"Method not allowed\"}");
            return;
        }

        String sql = "SELECT resource_id, resource_code, resource_name, resource_type, capacity, is_active " +
                     "FROM resources ORDER BY resource_id";
        List<String> items = new ArrayList<>();
        try (Connection conn = OracleConnectionConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                items.add(String.format(
                        "{\"id\":%d,\"code\":\"%s\",\"name\":\"%s\",\"type\":\"%s\",\"capacity\":%d,\"active\":%d}",
                        rs.getLong("resource_id"),
                        escapeJson(rs.getString("resource_code")),
                        escapeJson(rs.getString("resource_name")),
                        escapeJson(rs.getString("resource_type")),
                        rs.getInt("capacity"),
                        rs.getInt("is_active")
                ));
            }
            sendJson(exchange, 200, "[" + String.join(",", items) + "]");
        } catch (Exception e) {
            sendJson(exchange, 500, "{\"error\":\"" + escapeJson(e.getMessage()) + "\"}");
        }
    }

    private static void handleBookings(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        if (!"/api/bookings".equals(path)) {
            return;
        }
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendOptions(exchange);
            return;
        }

        if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            String query = exchange.getRequestURI().getRawQuery();
            Long filterResourceId = parseLongQueryParam(query, "resourceId");

            String sql = filterResourceId != null
                    ? "SELECT booking_id, resource_id, booked_by, purpose, start_time, end_time, status " +
                      "FROM bookings WHERE resource_id = ? ORDER BY start_time DESC"
                    : "SELECT booking_id, resource_id, booked_by, purpose, start_time, end_time, status " +
                      "FROM bookings ORDER BY start_time DESC";

            List<String> items = new ArrayList<>();
            try (Connection conn = OracleConnectionConfig.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                if (filterResourceId != null) {
                    ps.setLong(1, filterResourceId);
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        items.add(String.format(
                                "{\"id\":%d,\"resourceId\":%d,\"bookedBy\":\"%s\",\"purpose\":\"%s\",\"startTime\":\"%s\",\"endTime\":\"%s\",\"status\":\"%s\"}",
                                rs.getLong("booking_id"),
                                rs.getLong("resource_id"),
                                escapeJson(rs.getString("booked_by")),
                                escapeJson(rs.getString("purpose")),
                                rs.getTimestamp("start_time").toLocalDateTime().toString(),
                                rs.getTimestamp("end_time").toLocalDateTime().toString(),
                                escapeJson(rs.getString("status"))
                        ));
                    }
                }
                sendJson(exchange, 200, "[" + String.join(",", items) + "]");
            } catch (Exception e) {
                sendJson(exchange, 500, "{\"error\":\"" + escapeJson(e.getMessage()) + "\"}");
            }
            return;
        }

        if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            String body = readBody(exchange.getRequestBody());
            try {
                long resourceId = requireLong(body, "resourceId");
                String bookedBy = requireString(body, "bookedBy");
                String purpose = requireString(body, "purpose");
                LocalDateTime start = LocalDateTime.parse(requireString(body, "startTime"));
                LocalDateTime end = LocalDateTime.parse(requireString(body, "endTime"));

                if (!end.isAfter(start)) {
                    sendJson(exchange, 400, "{\"error\":\"End time must be after start time.\"}");
                    return;
                }

                Booking created = createBookingInOracle(resourceId, bookedBy, purpose, start, end);
                sendJson(exchange, 201, String.format(
                        "{\"id\":%d,\"resourceId\":%d,\"bookedBy\":\"%s\",\"purpose\":\"%s\",\"startTime\":\"%s\",\"endTime\":\"%s\",\"status\":\"%s\"}",
                        created.getBookingId(),
                        created.getResourceId(),
                        escapeJson(created.getBookedBy()),
                        escapeJson(created.getPurpose()),
                        created.getStartTime().toString(),
                        created.getEndTime().toString(),
                        created.getStatus().name()
                ));
            } catch (BookingValidationException ex) {
                sendJson(exchange, 409, "{\"error\":\"" + escapeJson(ex.getMessage()) + "\"}");
            } catch (IllegalArgumentException ex) {
                sendJson(exchange, 400, "{\"error\":\"" + escapeJson(ex.getMessage()) + "\"}");
            } catch (Exception ex) {
                sendJson(exchange, 500, "{\"error\":\"" + escapeJson(ex.getMessage()) + "\"}");
            }
            return;
        }

        sendJson(exchange, 405, "{\"error\":\"Method not allowed\"}");
    }

    private static void handleCancelBooking(HttpExchange exchange) throws IOException {
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendOptions(exchange);
            return;
        }
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, 405, "{\"error\":\"Method not allowed\"}");
            return;
        }

        String body = readBody(exchange.getRequestBody());
        try {
            long bookingId = requireLong(body, "bookingId");
            String sql = "UPDATE bookings SET status = 'CANCELLED' WHERE booking_id = ? AND status = 'CONFIRMED'";
            try (Connection conn = OracleConnectionConfig.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, bookingId);
                int updated = ps.executeUpdate();
                if (updated == 0) {
                    sendJson(exchange, 404, "{\"error\":\"Confirmed booking not found or already cancelled.\"}");
                } else {
                    sendJson(exchange, 200, "{\"cancelledId\":" + bookingId + ",\"status\":\"CANCELLED\"}");
                }
            }
        } catch (IllegalArgumentException ex) {
            sendJson(exchange, 400, "{\"error\":\"" + escapeJson(ex.getMessage()) + "\"}");
        } catch (Exception ex) {
            sendJson(exchange, 500, "{\"error\":\"" + escapeJson(ex.getMessage()) + "\"}");
        }
    }

    private static Booking createBookingInOracle(
            long resourceId, String bookedBy, String purpose, LocalDateTime start, LocalDateTime end
    ) throws Exception {
        String overlapSql =
                "SELECT booking_id, start_time, end_time FROM bookings " +
                "WHERE resource_id = ? AND status = 'CONFIRMED' AND start_time < ? AND end_time > ?";
        String insertSql =
                "INSERT INTO bookings (resource_id, booked_by, purpose, start_time, end_time, status) " +
                "VALUES (?, ?, ?, ?, ?, 'CONFIRMED')";

        try (Connection conn = OracleConnectionConfig.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement checkPs = conn.prepareStatement(overlapSql)) {
                    checkPs.setLong(1, resourceId);
                    checkPs.setTimestamp(2, Timestamp.valueOf(end));
                    checkPs.setTimestamp(3, Timestamp.valueOf(start));
                    try (ResultSet rs = checkPs.executeQuery()) {
                        if (rs.next()) {
                            long conflictId = rs.getLong("booking_id");
                            conn.rollback();
                            throw new BookingValidationException(
                                    "Time slot conflict with existing booking id=" + conflictId
                            );
                        }
                    }
                }

                long generatedId = 0L;
                try (PreparedStatement insPs = conn.prepareStatement(insertSql, new String[]{"BOOKING_ID"})) {
                    insPs.setLong(1, resourceId);
                    insPs.setString(2, bookedBy);
                    insPs.setString(3, purpose);
                    insPs.setTimestamp(4, Timestamp.valueOf(start));
                    insPs.setTimestamp(5, Timestamp.valueOf(end));
                    insPs.executeUpdate();
                    try (ResultSet keys = insPs.getGeneratedKeys()) {
                        if (keys.next()) {
                            generatedId = keys.getLong(1);
                        }
                    }
                }

                conn.commit();
                return new Booking(generatedId, resourceId, bookedBy, purpose, start, end, BookingStatus.CONFIRMED);
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    private static Long parseLongQueryParam(String query, String key) {
        if (query == null || query.isBlank()) return null;
        for (String pair : query.split("&")) {
            String[] parts = pair.split("=", 2);
            if (parts.length == 2 && parts[0].equals(key)) {
                try {
                    return Long.parseLong(parts[1]);
                } catch (NumberFormatException ignored) {
                    return null;
                }
            }
        }
        return null;
    }

    private static long requireLong(String json, String key) {
        Matcher m = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*(\\d+)").matcher(json);
        if (!m.find()) {
            throw new IllegalArgumentException("Missing or invalid numeric field: " + key);
        }
        return Long.parseLong(m.group(1));
    }

    private static String requireString(String json, String key) {
        Matcher m = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*\"([^\"]*)\"").matcher(json);
        if (!m.find() || m.group(1).isBlank()) {
            throw new IllegalArgumentException("Missing or blank string field: " + key);
        }
        return m.group(1).trim();
    }

    private static String readBody(InputStream is) throws IOException {
        return new String(is.readAllBytes(), StandardCharsets.UTF_8);
    }

    private static String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "");
    }

    private static void sendOptions(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange.getResponseHeaders());
        exchange.sendResponseHeaders(204, -1);
        exchange.close();
    }

    private static void sendJson(HttpExchange exchange, int status, String json) throws IOException {
        addCorsHeaders(exchange.getResponseHeaders());
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static void addCorsHeaders(Headers headers) {
        headers.set("Access-Control-Allow-Origin", "*");
        headers.set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        headers.set("Access-Control-Allow-Headers", "Content-Type");
    }
}