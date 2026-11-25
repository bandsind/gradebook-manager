package org.example;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public class ReportCommands {

    // Prints one student's grades in the selected class: every assignment by
    // category, a subtotal for each category, and the total and attempted grades.
    public static void studentGrades(
            Connection connection, Integer classId, List<String> parts) {

        // Reports are for the selected class.
        if (classId == null) {
            Output.error("Select a class first.");
            return;
        }

        if (parts.size() != 2) {
            Output.error("Use student-grades <username>");
            return;
        }

        String username = parts.get(1);

        try {
            // The student must exist and be enrolled in this class.
            StudentData.StudentInClass student =
                    StudentCommands.findEnrolledStudent(connection, classId, username);

            if (student == null) {
                return;
            }

            // One query produces every number in the report.
            List<GradeData.StudentGradeRow> rows =
                    GradeData.studentGrades(connection, classId, student.studentId());

            if (rows.isEmpty()) {
                Output.info(
                        "This class has no categories yet, so there are no grades to show.");
                return;
            }

            Output.printStudentGrades(username, student, rows);

        } catch (SQLException e) {
            Output.error(e.getMessage());
        }
    }

    // Prints every student in the selected class, ordered by last name,
    // with their total and attempted grades.
    public static void gradebook(
            Connection connection, Integer classId, List<String> parts) {

        // Reports are for the selected class.
        if (classId == null) {
            Output.error("Select a class first.");
            return;
        }

        if (parts.size() != 1) {
            Output.error("Use gradebook");
            return;
        }

        try {
            // One query produces every number in the report.
            List<GradeData.GradebookRow> rows =
                    GradeData.gradebook(connection, classId);

            if (rows.isEmpty()) {
                Output.info("No students are enrolled in this class.");
                return;
            }

            Output.printGradebook(rows);

        } catch (SQLException e) {
            Output.error(e.getMessage());
        }
    }
}
