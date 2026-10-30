package org.example;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class ClassCommands {

    public static void listClasses(Connection connection) {
        // Get the classes and let MySQL count their students.
        String sql = """
                SELECT
                    c.course_number,
                    c.term,
                    c.section_number,
                    c.description,
                    COUNT(e.student_id) AS student_count
                FROM CLASS AS c
                LEFT JOIN ENROLLMENT AS e
                    ON c.class_id = e.class_id
                GROUP BY
                    c.class_id,
                    c.course_number,
                    c.term,
                    c.section_number,
                    c.description
                ORDER BY c.term, c.course_number, c.section_number
                """;

        // Run the query and close its resources when finished.
        try (PreparedStatement statement =
                     connection.prepareStatement(sql);
             ResultSet results = statement.executeQuery()) {

            // Show a message if there are no classes yet.
            if (!results.next()) {
                System.out.println("No classes found.");
                return;
            }

            // Print the column headings.
            System.out.printf(
                    "%-12s %-10s %-8s %-10s %s%n",
                    "Course", "Term", "Section", "Students", "Description");

            // Print the current row, then move to the next one.
            do {
                System.out.printf(
                        "%-12s %-10s %-8d %-10d %s%n",
                        results.getString("course_number"),
                        results.getString("term"),
                        results.getInt("section_number"),
                        results.getLong("student_count"),
                        results.getString("description"));
            } while (results.next());

        } catch (SQLException e) {
            // Report the problem and let the command loop continue.
            System.out.println("error: " + e.getMessage());
        }
    }
}