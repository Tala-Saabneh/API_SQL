package com.tala.miniapi.repository;

import com.tala.miniapi.config.DatabaseConfig;
import com.tala.miniapi.model.Course;
import com.tala.miniapi.model.CoursePage;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CourseRepository {

    //CREATE
    public Course create(Course course) throws SQLException {
        String sql = """
                INSERT INTO courses (title, description, capacity)
                VALUES (?, ?, ?)
                """;

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, course.getTitle());
            statement.setString(2, course.getDescription());
            statement.setInt(3, course.getCapacity());

            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    course.setId(keys.getLong(1));
                }
            }

            return course;
        }
    }

    // READ ONE
    public Course findById(long id) throws SQLException {

        String sql = """
                SELECT id, title, description, capacity
                FROM courses
                WHERE id = ?
                """;

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, id);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {
                    return mapCourse(result);
                }

                return null;
            }
        }
    }

    // READ ALL WITH PAGINATION
    public CoursePage findAll(int page, int size) throws SQLException {

        List<Course> courses = new ArrayList<>();

        String sql = """
                SELECT id, title, description, capacity
                FROM courses
                ORDER BY id
                OFFSET ? ROWS
                FETCH NEXT ? ROWS ONLY
                """;

        long offset = (long) (page - 1) * size;

        try (Connection connection = DatabaseConfig.getConnection()) {

            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setLong(1, offset);
                statement.setInt(2, size);

                try (ResultSet result = statement.executeQuery()) {

                    while (result.next()) {
                        courses.add(mapCourse(result));
                    }
                }
            }

            long totalItems = countCourses();

            long totalPages = (long) Math.ceil(
                    (double) totalItems / size
            );

            return new CoursePage(
                    courses, page, size, totalItems, totalPages
            );
        }
    }

    // COUNT
    private long countCourses() throws SQLException {

        String sql = "SELECT COUNT(*) FROM courses";

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            result.next();
            return result.getLong(1);
        }
    }

    // UPDATE
    public Course update(long id, Course course) throws SQLException {

        String sql = """
                UPDATE courses
                SET title = ?, description = ?, capacity = ?
                WHERE id = ?
                """;

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, course.getTitle());
            statement.setString(2, course.getDescription());
            statement.setInt(3, course.getCapacity());
            statement.setLong(4, id);

            int rowsAffected = statement.executeUpdate();

            if (rowsAffected == 0) {
                return null;
            }

            course.setId(id);
            return course;
        }
    }

    // DELETE
    public boolean delete(long id) throws SQLException {

        String sql = "DELETE FROM courses WHERE id = ?";

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, id);

            int rowsAffected = statement.executeUpdate();

            return rowsAffected > 0;
        }
    }

    // RESULT SET MAPPING
    private Course mapCourse(ResultSet result) throws SQLException {

        return new Course(
                result.getLong("id"),
                result.getString("title"),
                result.getString("description"),
                result.getInt("capacity")
        );
    }
}
