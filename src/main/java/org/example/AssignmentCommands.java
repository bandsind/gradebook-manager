package org.example;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;

public class AssignmentCommands {

    public static void addAssignment(
            Connection connection, Integer classId, List<String> parts) {

        // Assignments belong to the selected class.
        if (classId == null) {
            System.out.println("error: Select a class first.");
            return;
        }

        if (parts.size() != 5) {
            System.out.println(
                    "error: Use add-assignment <name> <category> <points> \"<description>\"");
            return;
        }

        String name = parts.get(1);
        String category = parts.get(2);
        String description = parts.get(4);
        BigDecimal points;

        if (name.isBlank() || category.isBlank() || description.isBlank()) {
            System.out.println(
                    "error: Name, category, and description cannot be blank.");
            return;
        }

        // Read the maximum points as an exact decimal value.
        try {
            points = new BigDecimal(parts.get(3));
        } catch (NumberFormatException e) {
            System.out.println("error: Points must be a number.");
            return;
        }

        if (points.compareTo(BigDecimal.ZERO) <= 0) {
            System.out.println("error: Points must be greater than zero.");
            return;
        }

        // Match the DECIMAL(6,2) column without silently rounding.
        if (points.stripTrailingZeros().scale() > 2
                || points.compareTo(new BigDecimal("9999.99")) > 0) {
            System.out.println(
                    "error: Points must fit within 9999.99 "
                            + "with at most two decimal places.");
            return;
        }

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

            System.out.printf(
                    "Added assignment: %s in %s, worth %s points.%n",
                    name, category, points.toPlainString());

        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                System.out.println(
                        "error: That assignment name already exists in this class.");
            } else if (e.getErrorCode() == 1452) {
                // The database requires a category in this same class.
                System.out.println(
                        "error: That category does not exist in the selected class.");
            } else {
                System.out.println("error: " + e.getMessage());
            }
        }
    }
}