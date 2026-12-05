package org.example;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

// Runs the SQL for assignments. Nothing here prints;
// each method hands back what MySQL returned.
public class AssignmentData {

    // One assignment, or an empty category, as show-assignments displays it.
    // assignmentName is null for a category with no assignments.
    public record AssignmentRow(
            String categoryName, String assignmentName, BigDecimal pointValue,
            String description, BigDecimal categoryPossible) {
    }

    // The ID and maximum points of one assignment, as the grade command needs them.
    public record AssignmentInfo(int assignmentId, BigDecimal pointValue) {
    }

    // Saves a new assignment under a category of the class.
    public static void insertAssignment(
            Connection connection, int classId, String category, String name,
            String description, BigDecimal points) throws SQLException {

        String sql = """
                INSERT INTO ASSIGNMENT
                    (class_id, category_name, name, description, point_value)
                VALUES (?, ?, ?, ?, ?)
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            // Save the assignment under the selected class and category.
            statement.setInt(1, classId);
            statement.setString(2, category);
            statement.setString(3, name);
            statement.setString(4, description);
            statement.setBigDecimal(5, points);

            statement.executeUpdate();
        }
    }

    // Returns the class's assignments sorted by category, with each
    // category's total possible points on every row of that category.
    public static List<AssignmentRow> listAssignments(
            Connection connection, int classId) throws SQLException {

        // Keep categories with no assignments so they still appear.
        // MySQL adds up each category's possible points.
        String sql = """
                SELECT
                    c.name AS category_name,
                    a.name AS assignment_name,
                    a.point_value,
                    a.description,
                    COALESCE(
                        SUM(a.point_value) OVER (PARTITION BY c.name),
                        0) AS category_possible
                FROM CATEGORY AS c
                LEFT JOIN ASSIGNMENT AS a
                    ON a.class_id = c.class_id
                   AND a.category_name = c.name
                WHERE c.class_id = ?
                ORDER BY c.name, a.name
                """;

        List<AssignmentRow> rows = new ArrayList<>();

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, classId);

            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    rows.add(new AssignmentRow(
                            results.getString("category_name"),
                            results.getString("assignment_name"),
                            results.getBigDecimal("point_value"),
                            results.getString("description"),
                            results.getBigDecimal("category_possible")));
                }
            }
        }

        return rows;
    }

    // Returns the ID and maximum points of an assignment in the class,
    // or null if the class has no assignment with that name.
    public static AssignmentInfo findAssignment(
            Connection connection, int classId, String assignment)
            throws SQLException {

        // Assignment names are unique within a class (uq_assignment_name),
        // so this finds at most one row.
        String sql = """
                SELECT assignment_id, point_value
                FROM ASSIGNMENT
                WHERE class_id = ? AND name = ?
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, classId);
            statement.setString(2, assignment);

            try (ResultSet results = statement.executeQuery()) {
                if (!results.next()) {
                    return null;
                }

                return new AssignmentInfo(
                        results.getInt("assignment_id"),
                        results.getBigDecimal("point_value"));
            }
        }
    }
}
