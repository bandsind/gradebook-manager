package org.example;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

public class StudentCommands {

    public static void addStudent(
            Connection connection, Integer classId, List<String> parts)
            throws SQLException {

        // Students are enrolled in the selected class.
        if (classId == null) {
            System.out.println("error: Select a class first.");
            return;
        }

        boolean fullDetails = parts.size() == 5;

        if (parts.size() != 2 && !fullDetails) {
            System.out.println(
                    "error: Use add-student <username> "
                            + "[<student-id> <last> <first>]");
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
                System.out.println("error: Student details cannot be blank.");
                return;
            }
        }

        String studentId = null;
        String oldName = null;
        boolean created = false;
        boolean nameChanged = false;

        // Save both changes together instead of saving each one immediately.
        connection.setAutoCommit(false);

        try {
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
            // Undo this command if any step fails.
            try {
                connection.rollback();
            } catch (SQLException rollbackError) {
                // Stop using a connection whose transaction could not be undone.
                connection.close();
                throw rollbackError;
            }

            if (e instanceof SQLException sqlError
                    && sqlError.getErrorCode() == 1062) {
                System.out.println(
                        "error: Student ID, username, or enrollment already exists.");
            } else {
                System.out.println(
                        "error: " + e.getMessage().replaceAll("[\\r\\n]+", " "));
            }

            return;

        } finally {
            // Restore normal saving for commands that use one statement.
            if (!connection.isClosed()) {
                connection.setAutoCommit(true);
            }
        }

        // Only report success after the transaction has been saved.
        if (created) {
            System.out.println("Created student: " + username + ".");
        }

        if (nameChanged) {
            System.out.printf(
                    "warning: Updated name from \"%s\" to \"%s\".%n",
                    oldName, suppliedName);
        }

        System.out.println(
                "Enrolled student: " + username + " in the selected class.");
    }
}