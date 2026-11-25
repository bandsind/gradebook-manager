package org.example;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public class GradeCommands {

    // Records a student's points for an assignment in the selected class,
    // replacing any grade they already had for that assignment.
    public static void grade(
            Connection connection, Integer classId, List<String> parts) {

        // Grades belong to assignments in the selected class.
        if (classId == null) {
            Output.error("Select a class first.");
            return;
        }

        if (parts.size() != 4) {
            Output.error("Use grade <assignment> <username> <points>");
            return;
        }

        String assignment = parts.get(1);
        String username = parts.get(2);
        BigDecimal points;

        if (assignment.isBlank() || username.isBlank()) {
            Output.error("Assignment and username cannot be blank.");
            return;
        }

        // Read the points as an exact decimal value.
        try {
            points = new BigDecimal(parts.get(3));
        } catch (NumberFormatException e) {
            Output.error("Points must be a number.");
            return;
        }

        // Zero is a real grade, but a negative one is not.
        if (points.signum() < 0) {
            Output.error("Points cannot be negative.");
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
            // The assignment must belong to the selected class.
            AssignmentData.AssignmentInfo selectedAssignment =
                    AssignmentData.findAssignment(connection, classId, assignment);

            if (selectedAssignment == null) {
                Output.error("No assignment with that name in the selected class.");
                return;
            }

            BigDecimal maximum = selectedAssignment.pointValue();

            // The student must exist and be enrolled in this class.
            StudentData.StudentInClass student =
                    StudentCommands.findEnrolledStudent(connection, classId, username);

            if (student == null) {
                return;
            }

            GradeData.saveGrade(
                    connection, student.studentId(), classId,
                    selectedAssignment.assignmentId(), points);

            Output.info(String.format(
                    "Recorded grade: %s points for %s on %s.",
                    points.toPlainString(), username, assignment));

            // Save a grade above the maximum, but point it out.
            if (points.compareTo(maximum) > 0) {
                Output.warning(String.format(
                        "%s is worth at most %s points; recorded %s anyway.",
                        assignment,
                        maximum.toPlainString(),
                        points.toPlainString()));
            }

        } catch (SQLException e) {
            if (e.getErrorCode() == 1452) {
                // The enrollment or assignment may have changed since our checks.
                Output.error("The enrollment or assignment is no longer valid "
                        + "for the selected class.");
            } else {
                Output.error(e.getMessage());
            }
        }
    }
}
