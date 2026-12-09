
package com.tala.miniapi.service;

import com.tala.miniapi.model.Course;
import com.tala.miniapi.model.CoursePage;
import com.tala.miniapi.repository.CourseRepository;

import java.sql.SQLException;

public class CourseService {

    private final CourseRepository repository;

    public CourseService() {
        this.repository = new CourseRepository();
    }

    // CREATE
    public Course createCourse(Course course) throws SQLException {
        validateCourse(course);
        return repository.create(course);
    }


    // READ ONE
    public Course getCourseById(long id) throws SQLException {
        validateId(id);
        return repository.findById(id);
    }

    // READ ALL
    public CoursePage getAllCourses(int page, int size)
            throws SQLException {

        if (page < 1) {
            throw new IllegalArgumentException(
                    "Page must be at least 1"
            );
        }

        if (size < 1 || size > 100) {
            throw new IllegalArgumentException(
                    "Size must be between 1 and 100"
            );
        }

        return repository.findAll(page, size);
    }

    // UPDATE
    public Course updateCourse(long id, Course course)
            throws SQLException {

        validateId(id);
        validateCourse(course);

        return repository.update(id, course);
    }

    // DELETE
    public boolean deleteCourse(long id) throws SQLException {
        validateId(id);
        return repository.delete(id);
    }

    // COURSE VALIDATION
    private void validateCourse(Course course) {

        if (course == null) {
            throw new IllegalArgumentException(
                    "Course data is required"
            );
        }

        if (course.getTitle() == null ||
                course.getTitle().isBlank()) {

            throw new IllegalArgumentException(
                    "Title must not be blank"
            );
        }

        if (course.getTitle().length() > 15) {
            throw new IllegalArgumentException(
                    "Title must not exceed 15 characters"
            );
        }

        if (course.getDescription() != null &&
                course.getDescription().length() > 50) {

            throw new IllegalArgumentException(
                    "Description must not exceed 50 characters"
            );
        }

        if (course.getCapacity() == null ||
                course.getCapacity() <= 0) {

            throw new IllegalArgumentException(
                    "Capacity must be greater than zero"
            );
        }
    }

    // ID VALIDATION
    private void validateId(long id) {
        if (id <= 0) {
            throw new IllegalArgumentException("ID must be greater than zero");
        }
    }
}
