CREATE DATABASE MiniCourseDB;
GO

USE MiniCourseDB;
GO

CREATE TABLE courses (
    id BIGINT IDENTITY(1,1) PRIMARY KEY,
    title NVARCHAR(15) NOT NULL,
    description NVARCHAR(50) NULL,
    capacity INT NOT NULL,
    CONSTRAINT CK_courses_capacity CHECK (capacity > 0)
);
GO