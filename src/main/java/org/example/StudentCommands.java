package org.example;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public class StudentCommands {

    // Enrolls a student in the selected class, creating the student first if needed.
    // When the full form gives a different name, updates it and prints a warning.
    public static void addStudent(
            Connection connection, Integer classId, List<String> parts) {

        // Students are enrolled in the selected class.
        if (classId == null) {
            Output.error("Select a class first.");
            return;
        }

        boolean fullDetails = parts.size() == 5;

        if (parts.size() != 2 && !fullDetails) {
            Output.error("Use add-student <username> [<student-id> <last> <first>]");
            return;
        }

        String username = parts.get(1);
        String suppliedId = fullDetails ? parts.get(2) : null;
        String suppliedName = fullDetails
                ? parts.get(3) + ", " + parts.get(4)
                : null;

        // Do not accept empty arguments.
        for (int i = 1; i < parts.size(); i++) {
            if (parts.get(i).isBlank()) {
                Output.error("Student details cannot be blank.");
                return;
            }
        }

        StudentData.EnrollResult result;

        try {
            // Every change is saved together, or none of them is.
            result = StudentData.enroll(
                    connection, classId, username, suppliedId, suppliedName);

        } catch (IllegalArgumentException e) {
            // A rule stopped the enrollment; nothing was saved.
            Output.error(e.getMessage());
            return;

        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                Output.error("Student ID, username, or enrollment already exists.");
            } else {
                Output.error(e.getMessage());
            }
            return;
        }

        // Only report success after the transaction has been saved.
        if (result.created()) {
            Output.info("Created student: " + username + ".");
        }

        if (result.nameChanged()) {
            Output.warning(String.format(
                    "Updated name from \"%s\" to \"%s\".",
                    result.oldName(), suppliedName));
        }

        Output.info("Enrolled student: " + username + " in the selected class.");
    }

    // Lists the students in the selected class. With a search string, lists only
    // those whose username or name contains it, ignoring upper and lower case.
    public static void showStudents(
            Connection connection, Integer classId, List<String> parts) {

        // Students are listed for the selected class.
        if (classId == null) {
            Output.error("Select a class first.");
            return;
        }

        if (parts.size() > 2) {
            Output.error("Use show-students [<string>]");
            return;
        }

        // An empty search string matches every student.
        String search = parts.size() == 2 ? parts.get(1) : "";

        try {
            List<StudentData.StudentRow> students =
                    StudentData.listStudents(connection, classId, search);

            if (students.isEmpty()) {
                if (search.isEmpty()) {
                    Output.info("No students are enrolled in this class.");
                } else {
                    Output.info(String.format(
                            "No students in this class match \"%s\".", search));
                }
                return;
            }

            Output.printStudents(students);

        } catch (SQLException e) {
            Output.error(e.getMessage());
        }
    }

    // Finds a student by username and checks that they are enrolled in the class.
    // Returns null, after printing an error, if either check fails.
    static StudentData.StudentInClass findEnrolledStudent(
            Connection connection, int classId, String username)
            throws SQLException {

        StudentData.StudentInClass student =
                StudentData.findStudent(connection, classId, username);

        if (student == null) {
            Output.error("No student has that username.");
            return null;
        }

        if (!student.enrolled()) {
            Output.error("That student is not enrolled in the selected class.");
            return null;
        }

        return student;
    }
}
