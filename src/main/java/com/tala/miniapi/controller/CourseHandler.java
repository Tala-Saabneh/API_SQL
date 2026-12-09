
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

    // Service layer used to perform course operations
    private final CourseService service;

    // ObjectMapper converts Java objects to JSON and JSON to Java objects
    private final ObjectMapper mapper;
    public CourseHandler() {
        this.service = new CourseService();
        this.mapper = new ObjectMapper();
    }

    // Handle every HTTP request received for the courses endpoint
    @Override
    public void handle(HttpExchange exchange) throws IOException {

        try {
            //HTTP method and requested URL path
            String method = exchange.getRequestMethod();
            String path = exchange.getRequestURI().getPath();

            // handle requests sent to /api/v1/courses
            if (path.equals("/api/v1/courses")) {

                // GET: Retrieve all courses
                if (method.equals("GET")) {
                    listCourses(exchange);
                    return;
                }

                // POST: Create a new course
                if (method.equals("POST")) {
                    if (!authorize(exchange, "ADMIN"))
                         return;//aDMIN only
                    createCourse(exchange);
                    return;
                }

                // Return an error if the HTTP method is not supported
                sendError(exchange, 405, "METHOD_NOT_ALLOWED","Method not allowed");
                return;
            }

            // Handle requests containing a course ID
            if (path.matches("/api/v1/courses/[^/]+")) {

                // Extract the course ID
                String idPart = path.substring("/api/v1/courses/".length());
                long id;

                // Convert the ID from String to long
                try {
                    id = Long.parseLong(idPart);
                } catch (NumberFormatException e) {
                    sendError(exchange, 400, "INVALID_ID","Course ID must be a valid number");
                    return;
                }
                // GET: Retrieve one course
                if (method.equals("GET")) {
                    if (!authorize(exchange, "USER")) return;//USER only
                    getCourse(exchange, id);
                    return;
                }

                // PUT: Update a course (TEACHER only)
                if (method.equals("PUT")) {
                    if (!authorize(exchange, "TEACHER")) return;
                    updateCourse(exchange, id);
                    return;
                }

                // DELETE: Delete a course
                if (method.equals("DELETE")) {
                    if (!authorize(exchange, "ADMIN")) return;//ADMIN only
                    deleteCourse(exchange, id);
                    return;
                }

                // Return an error if the HTTP method is not supported
                sendError(exchange, 405, "METHOD_NOT_ALLOWED", "Method not allowed");
                return;
            }

            // Return 404 if the requested endpoint does not exist
            sendError(exchange, 404, "NOT_FOUND",  "Endpoint not found");

        // Handle invalid input and validation errors
        } catch (IllegalArgumentException e) {

            sendError(exchange, 400, "VALIDATION_ERROR", e.getMessage());

        // Handle database-related errors
        } catch (SQLException e) {

            System.err.println("===== DATABASE ERROR =====");
            e.printStackTrace();

            // Return a generic message without exposing database details
            sendError(exchange, 500, "INTERNAL_SERVER_ERROR",
            "A database error occurred");

        // Handle any other unexpected errors
        } catch (Exception e) {

            sendError(exchange, 500, "INTERNAL_SERVER_ERROR",
                    "An unexpected error occurred");
        }
    }

    // AUTHORIZATION

    // Check if the request contains the required role
    private boolean authorize(HttpExchange exchange, String requiredRole)
            throws IOException {

        // Read the ROLE header from the incoming request
        String role = exchange.getRequestHeaders().getFirst("ROLE");

        // Return 401 if the ROLE header is missing or empty
        if (role == null || role.isBlank()) {
            sendError(exchange, 401, "UNAUTHORIZED",   "ROLE header is required");
            return false;
        }

        // Return 403 if the provided role does not match the required role
        if (!role.equals(requiredRole)) {
            sendError(exchange, 403, "FORBIDDEN","You are not authorized to perform this operation");
            return false;
        }

        return true;
    }

    // GET ALL

    // Retrieve all courses using pagination
    private void listCourses(HttpExchange exchange)
            throws IOException, SQLException {

        // Extract query parameters from the request URL
        Map<String, String> params = getQueryParams(exchange.getRequestURI() );

        // Read the page number using 1 as the default value
        int page = parsePaginationValue(params, "page", 1);

        // Read the page size   using 10 as the default value
        int size = parsePaginationValue(params, "size", 10);
        CoursePage result = service.getAllCourses(page, size);
        // Send the result with HTTP status 200
        sendJson(exchange, 200, result);
    }

    // GET ONE

    // Retrieve a single course using its ID
    private void getCourse(HttpExchange exchange, long id)
            throws IOException, SQLException {

        // Find the course through the service layer
        Course course = service.getCourseById(id);

        // Return 404 if the course does not exist
        if (course == null) {
            sendError(exchange, 404, "NOT_FOUND",
                    "Course not found");
            return;
        }

        // Return the course with HTTP status 200
        sendJson(exchange, 200, course);
    }

    // CREATE

    // Create a new course from the JSON request body
    private void createCourse(HttpExchange exchange)
            throws IOException, SQLException {

        // Convert the incoming JSON body into a Course object
        Course course = mapper.readValue(exchange.getRequestBody(), Course.class);

        Course created = service.createCourse(course);

        // Set the Location header to the URL of the newly created course
        exchange.getResponseHeaders().set("Location", "/api/v1/courses/" + created.getId() );

        // Return the created course with HTTP status 201
        sendJson(exchange, 201, created);
    }

    // UPDATE

    // Update an existing course using its ID and the JSON request body
    private void updateCourse(HttpExchange exchange, long id)
            throws IOException, SQLException {

        // Convert the incoming JSON body into a Course object
        Course course = mapper.readValue(exchange.getRequestBody(), Course.class);

        // Update the course through the service layer
        Course updated = service.updateCourse(id, course);

        // Return 404 if the course does not exist
        if (updated == null) {
            sendError(exchange, 404, "NOT_FOUND",
                    "Course not found");
            return;
        }
        // Return the updated course with HTTP status 200
        sendJson(exchange, 200, updated);
    }

    // DELETE
    // Delete a course using its ID
    private void deleteCourse(HttpExchange exchange, long id)
            throws IOException, SQLException {

        // Ask the service layer to delete the course
        boolean deleted = service.deleteCourse(id);

        // Return 404 if the course does not exist
        if (!deleted) {
            sendError(exchange, 404, "NOT_FOUND","Course not found");
            return;
        }

        // Send 204 No Content because the response has no body
        exchange.sendResponseHeaders(204, -1);

        // Close the HTTP exchange
        exchange.close();
    }

    // QUERY PARAMETERS

    // Extract query parameters from the request URI into a Map
    private Map<String, String> getQueryParams(URI uri) {

        // Create a map to store query parameter names and values
        Map<String, String> params = new HashMap<>();

        String query = uri.getRawQuery();

        if (query == null || query.isBlank()) {
            return params;
        }

        for (String pair : query.split("&")) {

            // Split each pair into a key and a value
            String[] parts = pair.split("=", 2);


            String key = URLDecoder.decode( parts[0], StandardCharsets.UTF_8);
            // Decode the parameter value, or use an empty string if missing
            String value = parts.length > 1
                    ? URLDecoder.decode(
                            parts[1], StandardCharsets.UTF_8
                    )
                    : "";

            // Reject duplicate query parameter names
            if (params.putIfAbsent(key, value) != null) {
                throw new IllegalArgumentException(
                        "Duplicate query parameter: " + key
                );
            }
        }

        return params;
    }

    // Convert a pagination parameter into an integer
    private int parsePaginationValue(
            Map<String, String> params,
            String name,
            int defaultValue) {

        // Use the default value if the parameter was not provided
        if (!params.containsKey(name)) {
            return defaultValue;
        }

        // Parse the parameter value as an integer
        try {
            return Integer.parseInt(params.get(name));
        } catch (NumberFormatException e) {
            // Reject values that cannot be converted into integers
            throw new IllegalArgumentException( name + " must be a valid integer");
        }
    }

    // JSON RESPONSE

    // Convert an object to JSON and send it as an HTTP response
    private void sendJson(
            HttpExchange exchange,
            int status,
            Object data) throws IOException {

        // Serialize the response object into JSON bytes
        byte[] response = mapper.writeValueAsBytes(data);

        exchange.getResponseHeaders().set(
                "Content-Type", "application/json; charset=UTF-8"
        );

        exchange.sendResponseHeaders(status, response.length);

        // Write the JSON response body and close the output stream
        try (var output = exchange.getResponseBody()) {
            output.write(response);
        }
    }

    // ERROR RESPONSE

    // Build and send a consistent JSON error response
    private void sendError(
            HttpExchange exchange,
            int status,
            String error,
            String message) throws IOException {
        Map<String, Object> response = new HashMap<>();

        // Add the HTTP status code, error type, and error message
        response.put("status", status);
        response.put("error", error);
        response.put("message", message);
        sendJson(exchange, status, response);
    }
}
