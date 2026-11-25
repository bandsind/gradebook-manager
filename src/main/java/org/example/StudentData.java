package org.example;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

// Runs the SQL for students and enrollment. Nothing here prints;
// each method hands back what MySQL returned.
public class StudentData {

    // One student as show-students displays them.
    public record StudentRow(String username, String studentId, String name) {
    }

    // A student found by username, and whether they are in the class asked about.
    public record StudentInClass(String studentId, String name, boolean enrolled) {
    }

    // What enroll changed, so the command can report it.
    public record EnrollResult(boolean created, boolean nameChanged, String oldName) {
    }

    // Enrolls a student in the class as one transaction, creating the student
    // first when full details are given and updating a changed name.
    // suppliedId and suppliedName are null for the short form of add-student.
    // Throws IllegalArgumentException when a rule stops the enrollment.
    public static EnrollResult enroll(
            Connection connection, int classId, String username,
            String suppliedId, String suppliedName) throws SQLException {

        boolean fullDetails = suppliedId != null;

        String studentId = null;
        String oldName = null;
        boolean created = false;
        boolean nameChanged = false;

        try {
            // Save every change together instead of saving each one immediately.
            connection.setAutoCommit(false);

            // Lock an existing student while we check and update the record.
            String findSql = """
                    SELECT student_id, name
                    FROM STUDENT
                    WHERE username = ?
                    FOR UPDATE
                    """;

            try (PreparedStatement statement =
                         connection.prepareStatement(findSql)) {
                statement.setString(1, username);

                try (ResultSet results = statement.executeQuery()) {
                    if (results.next()) {
                        studentId = results.getString("student_id");
                        oldName = results.getString("name");
                    }
                }
            }

            if (studentId == null) {
                // The short form cannot create a student.
                if (!fullDetails) {
                    throw new IllegalArgumentException(
                            "Student not found. Supply their ID, last name, and first name.");
                }

                String insertSql = """
                        INSERT INTO STUDENT (student_id, username, name)
                        VALUES (?, ?, ?)
                        """;

                try (PreparedStatement statement =
                             connection.prepareStatement(insertSql)) {
                    statement.setString(1, suppliedId);
                    statement.setString(2, username);
                    statement.setString(3, suppliedName);
                    statement.executeUpdate();
                }

                studentId = suppliedId;
                created = true;

            } else if (fullDetails && !studentId.equals(suppliedId)) {
                // Do not change a student's identity to match a command.
                throw new IllegalArgumentException(
                        "That username already belongs to a different student ID.");
            }

            // Check enrollment before changing an existing student's name.
            String checkSql = """
                    SELECT 1
                    FROM ENROLLMENT
                    WHERE student_id = ? AND class_id = ?
                    """;

            try (PreparedStatement statement =
                         connection.prepareStatement(checkSql)) {
                statement.setString(1, studentId);
                statement.setInt(2, classId);

                try (ResultSet results = statement.executeQuery()) {
                    if (results.next()) {
                        throw new IllegalArgumentException(
                                "Student is already enrolled in this class.");
                    }
                }
            }

            // Update the name when full details provide a different name.
            if (!created && fullDetails && !suppliedName.equals(oldName)) {
                String updateSql = """
                        UPDATE STUDENT
                        SET name = ?
                        WHERE student_id = ?
                        """;

                try (PreparedStatement statement =
                             connection.prepareStatement(updateSql)) {
                    statement.setString(1, suppliedName);
                    statement.setString(2, studentId);
                    statement.executeUpdate();
                }

                nameChanged = true;
            }

            String enrollSql = """
                    INSERT INTO ENROLLMENT (student_id, class_id)
                    VALUES (?, ?)
                    """;

            try (PreparedStatement statement =
                         connection.prepareStatement(enrollSql)) {
                statement.setString(1, studentId);
                statement.setInt(2, classId);
                statement.executeUpdate();
            }

            // Save the student changes and enrollment together.
            connection.commit();

        } catch (SQLException | IllegalArgumentException e) {
            // Undo this command if any step fails, then report the first problem.
            try {
                connection.rollback();
            } catch (SQLException rollbackError) {
                // Stop using a connection whose transaction could not be undone.
                // Main sees the closed connection and ends the session cleanly.
                closeQuietly(connection);
            }

            throw e;

        } finally {
            // Restore normal saving for commands that use one statement.
            restoreAutoCommit(connection);
        }

        return new EnrollResult(created, nameChanged, oldName);
    }

    // Returns the students in the class whose username or name contains the
    // search text, ignoring case. An empty search matches every student.
    public static List<StudentRow> listStudents(
            Connection connection, int classId, String search)
            throws SQLException {

        // INSTR finds the text anywhere in the value, with no wildcards to escape.
        String sql = """
                SELECT
                    s.username,
                    s.student_id,
                    s.name
                FROM STUDENT AS s
                JOIN ENROLLMENT AS e
                    ON e.student_id = s.student_id
                WHERE e.class_id = ?
                  AND (INSTR(LOWER(s.username), LOWER(?)) > 0
                       OR INSTR(LOWER(s.name), LOWER(?)) > 0)
                ORDER BY s.name, s.username
                """;

        List<StudentRow> students = new ArrayList<>();

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, classId);
            statement.setString(2, search);
            statement.setString(3, search);

            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    students.add(new StudentRow(
                            results.getString("username"),
                            results.getString("student_id"),
                            results.getString("name")));
                }
            }
        }

        return students;
    }

    // Finds a student by username and says whether they are enrolled in the
    // class. Returns null if no student has that username.
    public static StudentInClass findStudent(
            Connection connection, int classId, String username)
            throws SQLException {

        // The LEFT JOIN keeps the student even when they are not enrolled here.
        String sql = """
                SELECT
                    s.student_id,
                    s.name,
                    e.class_id AS enrolled_class_id
                FROM STUDENT AS s
                LEFT JOIN ENROLLMENT AS e
                    ON e.student_id = s.student_id
                   AND e.class_id = ?
                WHERE s.username = ?
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, classId);
            statement.setString(2, username);

            try (ResultSet results = statement.executeQuery()) {
                if (!results.next()) {
                    return null;
                }

                // An empty class ID means the student is not in this class.
                return new StudentInClass(
                        results.getString("student_id"),
                        results.getString("name"),
                        results.getObject("enrolled_class_id") != null);
            }
        }
    }

    // Puts the connection back to saving each statement on its own. If that
    // fails, closes it rather than risk later changes never being saved.
    private static void restoreAutoCommit(Connection connection) {
        try {
            if (!connection.isClosed()) {
                connection.setAutoCommit(true);
            }
        } catch (SQLException e) {
            closeQuietly(connection);
        }
    }

    // Closes a connection that can no longer be trusted, ignoring any error.
    private static void closeQuietly(Connection connection) {
        try {
            connection.close();
        } catch (SQLException ignored) {
            // Nothing more can be done with this connection.
        }
    }
}
