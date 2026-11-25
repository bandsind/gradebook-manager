package org.example;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

// Runs the SQL for grades and the two reports. Nothing here prints, and
// nothing here calculates: every number comes straight from MySQL.
public class GradeData {

    // TODO: our student-grades query (Part 4: one query; a view or CTE chain counts).
    // Java only runs it and prints the rows, so every number must come from MySQL.
    //
    // Parameters, in this order: 1. class_id, 2. student_id
    //
    // One row per assignment, sorted by category and then assignment, with columns:
    //   category_name, category_weight
    //   assignment_name     (NULL for a category with no assignments)
    //   point_value
    //   points              (NULL when the student is ungraded)
    //   category_earned, category_attempted, category_possible
    //                       (the same on every row of a category)
    //   total_grade, attempted_grade
    //                       (the same on every row; attempted_grade is NULL when undefined)
    private static final String STUDENT_GRADES_SQL = """
            -- TODO: write the student-grades query here.
            """;

    // TODO: our gradebook query (Part 4: one query).
    //
    // Parameter: 1. class_id
    //
    // One row per enrolled student, ordered by last name, with columns:
    //   username, student_id, name, total_grade,
    //   attempted_grade (NULL when undefined)
    private static final String GRADEBOOK_SQL = """
            -- TODO: write the gradebook query here.
            """;

    // One row of the student-grades report, exactly as the query returns it.
    public record StudentGradeRow(
            String categoryName, BigDecimal categoryWeight,
            String assignmentName, BigDecimal pointValue, BigDecimal points,
            BigDecimal categoryEarned, BigDecimal categoryAttempted,
            BigDecimal categoryPossible,
            BigDecimal totalGrade, BigDecimal attemptedGrade) {
    }

    // One row of the gradebook report, exactly as the query returns it.
    public record GradebookRow(
            String username, String studentId, String name,
            BigDecimal totalGrade, BigDecimal attemptedGrade) {
    }

    // Saves a grade, replacing the student's earlier grade for the assignment.
    public static void saveGrade(
            Connection connection, String studentId, int classId,
            int assignmentId, BigDecimal points) throws SQLException {

        // Insert the grade, or replace the one already there.
        // Store the assignment ID used by our GRADES table.
        String sql = """
                INSERT INTO GRADES
                    (student_id, class_id, assignment_id, points_earned)
                VALUES (?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE points_earned = ?
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, studentId);
            statement.setInt(2, classId);
            statement.setInt(3, assignmentId);
            statement.setBigDecimal(4, points);
            statement.setBigDecimal(5, points);

            statement.executeUpdate();
        }
    }

    // Runs the student-grades query for one student in the class.
    public static List<StudentGradeRow> studentGrades(
            Connection connection, int classId, String studentId)
            throws SQLException {

        List<StudentGradeRow> rows = new ArrayList<>();

        try (PreparedStatement statement =
                     connection.prepareStatement(STUDENT_GRADES_SQL)) {
            statement.setInt(1, classId);
            statement.setString(2, studentId);

            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    rows.add(new StudentGradeRow(
                            results.getString("category_name"),
                            results.getBigDecimal("category_weight"),
                            results.getString("assignment_name"),
                            results.getBigDecimal("point_value"),
                            results.getBigDecimal("points"),
                            results.getBigDecimal("category_earned"),
                            results.getBigDecimal("category_attempted"),
                            results.getBigDecimal("category_possible"),
                            results.getBigDecimal("total_grade"),
                            results.getBigDecimal("attempted_grade")));
                }
            }
        }

        return rows;
    }

    // Runs the gradebook query for the class.
    public static List<GradebookRow> gradebook(
            Connection connection, int classId) throws SQLException {

        List<GradebookRow> rows = new ArrayList<>();

        try (PreparedStatement statement =
                     connection.prepareStatement(GRADEBOOK_SQL)) {
            statement.setInt(1, classId);

            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    rows.add(new GradebookRow(
                            results.getString("username"),
                            results.getString("student_id"),
                            results.getString("name"),
                            results.getBigDecimal("total_grade"),
                            results.getBigDecimal("attempted_grade")));
                }
            }
        }

        return rows;
    }
}
