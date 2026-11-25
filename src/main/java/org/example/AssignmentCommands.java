package org.example;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public class AssignmentCommands {

    // Adds an assignment to one of the selected class's categories.
    public static void addAssignment(
            Connection connection, Integer classId, List<String> parts) {

        // Assignments belong to the selected class.
        if (classId == null) {
            Output.error("Select a class first.");
            return;
        }

        if (parts.size() != 5) {
            Output.error(
                    "Use add-assignment <name> <category> <points> \"<description>\"");
            return;
        }

        String name = parts.get(1);
        String category = parts.get(2);
        String description = parts.get(4);
        BigDecimal points;

        if (name.isBlank() || category.isBlank() || description.isBlank()) {
            Output.error("Name, category, and description cannot be blank.");
            return;
        }

        // Read the maximum points as an exact decimal value.
        try {
            points = new BigDecimal(parts.get(3));
        } catch (NumberFormatException e) {
            Output.error("Points must be a number.");
            return;
        }

        if (points.compareTo(BigDecimal.ZERO) <= 0) {
            Output.error("Points must be greater than zero.");
            return;
        }

        // Match the DECIMAL(6,2) column without silently rounding.
        if (points.stripTrailingZeros().scale() > 2
                || points.compareTo(new BigDecimal("9999.99")) > 0) {
            Output.error(
                    "Points must fit within 9999.99 with at most two decimal places.");
            return;
        }

        try {
            // Save the assignment under the selected class and category.
            AssignmentData.insertAssignment(
                    connection, classId, category, name, description, points);

            Output.info(String.format(
                    "Added assignment: %s in %s, worth %s points.",
                    name, category, points.toPlainString()));

        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                Output.error("That assignment name already exists in this class.");
            } else if (e.getErrorCode() == 1452) {
                // The database requires a category in this same class.
                Output.error("That category does not exist in the selected class.");
            } else {
                Output.error(e.getMessage());
            }
        }
    }

    // Lists the selected class's assignments grouped by category, with each
    // assignment's point value and each category's total possible points.
    public static void showAssignments(
            Connection connection, Integer classId, List<String> parts) {

        // Assignments belong to the selected class.
        if (classId == null) {
            Output.error("Select a class first.");
            return;
        }

        if (parts.size() != 1) {
            Output.error("Use show-assignments");
            return;
        }

        try {
            List<AssignmentData.AssignmentRow> rows =
                    AssignmentData.listAssignments(connection, classId);

            if (rows.isEmpty()) {
                Output.info("No categories in this class yet.");
                return;
            }

            Output.printAssignments(rows);

        } catch (SQLException e) {
            Output.error(e.getMessage());
        }
    }
}
