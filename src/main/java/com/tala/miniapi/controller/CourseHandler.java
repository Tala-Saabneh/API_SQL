package com.tala.miniapi.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.tala.miniapi.model.Course;
import com.tala.miniapi.model.CoursePage;
import com.tala.miniapi.service.CourseService;
import java.io.IOException;
import java.sql.SQLException;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class CourseHandler implements HttpHandler {

    private final CourseService service;
    private final ObjectMapper mapper;

    public CourseHandler() {
        this.service = new CourseService();
        this.mapper = new ObjectMapper();
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {

        try {
            String method = exchange.getRequestMethod();
            String path = exchange.getRequestURI().getPath();

            if (path.equals("/api/v1/courses")) {

                if (method.equals("GET")) {
                    listCourses(exchange);
                    return;
                }

                if (method.equals("POST")) {
                    if (!authorize(exchange, "ADMIN")) return;
                    createCourse(exchange);
                    return;
                }

                sendError(exchange, 405, "METHOD_NOT_ALLOWED",
                        "Method not allowed");
                return;
            }

            if (path.matches("/api/v1/courses/[^/]+")) {

                String idPart = path.substring("/api/v1/courses/".length());
                long id;
                try {
                    id = Long.parseLong(idPart);
                } catch (NumberFormatException e) {
                    sendError(exchange, 400, "INVALID_ID",
                            "Course ID must be a valid number");
                    return;
                }

                if (method.equals("GET")) {
                    if (!authorize(exchange, "USER")) return;
                    getCourse(exchange, id);
                    return;
                }

                if (method.equals("PUT")) {
                    if (!authorize(exchange, "TEACHER")) return;
                    updateCourse(exchange, id);
                    return;
                }

                if (method.equals("DELETE")) {
                    if (!authorize(exchange, "ADMIN")) return;
                    deleteCourse(exchange, id);
                    return;
                }

                sendError(exchange, 405, "METHOD_NOT_ALLOWED",
                        "Method not allowed");
                return;
            }

            sendError(exchange, 404, "NOT_FOUND",
                    "Endpoint not found");

        } catch (IllegalArgumentException e) {

            sendError(exchange, 400, "VALIDATION_ERROR", e.getMessage());

        } catch (SQLException e) {

            System.err.println("===== DATABASE ERROR =====");
            e.printStackTrace();

            sendError(exchange, 500, "INTERNAL_SERVER_ERROR",
            "A database error occurred");

        } catch (Exception e) {

            sendError(exchange, 500, "INTERNAL_SERVER_ERROR",
                    "An unexpected error occurred");
        }
    }

    // AUTHORIZATION
    private boolean authorize(HttpExchange exchange, String requiredRole)
            throws IOException {

        String role = exchange.getRequestHeaders().getFirst("ROLE");

        if (role == null || role.isBlank()) {
            sendError(exchange, 401, "UNAUTHORIZED",
                    "ROLE header is required");
            return false;
        }

        if (!role.equals(requiredRole)) {
            sendError(exchange, 403, "FORBIDDEN",
                    "You are not authorized to perform this operation");
            return false;
        }

        return true;
    }

    // GET ALL
    private void listCourses(HttpExchange exchange)
            throws IOException, SQLException {

        Map<String, String> params = getQueryParams(
                exchange.getRequestURI()
        );

        int page = parsePaginationValue(params, "page", 1);
        int size = parsePaginationValue(params, "size", 10);

        CoursePage result = service.getAllCourses(page, size);

        sendJson(exchange, 200, result);
    }

    // GET ONE
    private void getCourse(HttpExchange exchange, long id)
            throws IOException, SQLException {

        Course course = service.getCourseById(id);

        if (course == null) {
            sendError(exchange, 404, "NOT_FOUND",
                    "Course not found");
            return;
        }

        sendJson(exchange, 200, course);
    }

    // CREATE
    private void createCourse(HttpExchange exchange)
            throws IOException, SQLException {

        Course course = mapper.readValue(
                exchange.getRequestBody(), Course.class
        );

        Course created = service.createCourse(course);

        exchange.getResponseHeaders().set(
                "Location", "/api/v1/courses/" + created.getId()
        );

        sendJson(exchange, 201, created);
    }

    // UPDATE
    private void updateCourse(HttpExchange exchange, long id)
            throws IOException, SQLException {

        Course course = mapper.readValue(
                exchange.getRequestBody(), Course.class
        );

        Course updated = service.updateCourse(id, course);

        if (updated == null) {
            sendError(exchange, 404, "NOT_FOUND",
                    "Course not found");
            return;
        }

        sendJson(exchange, 200, updated);
    }

    // DELETE
    private void deleteCourse(HttpExchange exchange, long id)
            throws IOException, SQLException {

        boolean deleted = service.deleteCourse(id);

        if (!deleted) {
            sendError(exchange, 404, "NOT_FOUND",
                    "Course not found");
            return;
        }

        exchange.sendResponseHeaders(204, -1);
        exchange.close();
    }

    // QUERY PARAMETERS
    private Map<String, String> getQueryParams(URI uri) {

        Map<String, String> params = new HashMap<>();

        String query = uri.getRawQuery();

        if (query == null || query.isBlank()) {
            return params;
        }

        for (String pair : query.split("&")) {

            String[] parts = pair.split("=", 2);

            String key = URLDecoder.decode(
                    parts[0], StandardCharsets.UTF_8
            );

            String value = parts.length > 1
                    ? URLDecoder.decode(
                            parts[1], StandardCharsets.UTF_8
                    )
                    : "";

            if (params.putIfAbsent(key, value) != null) {
                throw new IllegalArgumentException(
                        "Duplicate query parameter: " + key
                );
            }
        }

        return params;
    }

    private int parsePaginationValue(
            Map<String, String> params,
            String name,
            int defaultValue) {

        if (!params.containsKey(name)) {
            return defaultValue;
        }

        try {
            return Integer.parseInt(params.get(name));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    name + " must be a valid integer"
            );
        }
    }

    // JSON RESPONSE
    private void sendJson(
            HttpExchange exchange,
            int status,
            Object data) throws IOException {

        byte[] response = mapper.writeValueAsBytes(data);

        exchange.getResponseHeaders().set(
                "Content-Type", "application/json; charset=UTF-8"
        );

        exchange.sendResponseHeaders(status, response.length);

        try (var output = exchange.getResponseBody()) {
            output.write(response);
        }
    }

    // ERROR RESPONSE
    private void sendError(
            HttpExchange exchange,
            int status,
            String error,
            String message) throws IOException {

        Map<String, Object> response = new HashMap<>();

        response.put("status", status);
        response.put("error", error);
        response.put("message", message);

        sendJson(exchange, status, response);
    }
}
