package org.example;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

public class ClassCommands {

    public static void listClasses(Connection connection) {
        // Get every class and let MySQL count its students.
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

        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet results = statement.executeQuery()) {

            if (!results.next()) {
                System.out.println("No classes found.");
                return;
            }

            // Print the headings, followed by each class.
            System.out.printf(
                    "%-12s %-10s %-8s %-10s %s%n",
                    "Course", "Term", "Section", "Students", "Description");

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
            System.out.println("error: " + e.getMessage());
        }
    }

    public static void newClass(Connection connection, List<String> parts) {
        // Expect the command followed by four arguments.
        if (parts.size() != 5) {
            System.out.println(
                    "error: Use new-class <course> <term> <section> \"<description>\"");
            return;
        }

        String course = parts.get(1);
        String term = parts.get(2);
        String description = parts.get(4);
        int section;

        if (course.isBlank() || term.isBlank() || description.isBlank()) {
            System.out.println(
                    "error: Course, term, and description cannot be blank.");
            return;
        }

        // Make sure the section is a positive whole number.
        try {
            section = Integer.parseInt(parts.get(3));

            if (section <= 0) {
                System.out.println("error: Section must be greater than zero.");
                return;
            }
        } catch (NumberFormatException e) {
            System.out.println("error: Section must be a whole number.");
            return;
        }

        // Let MySQL generate the class ID.
        String sql = """
                INSERT INTO CLASS
                    (course_number, term, section_number, description)
                VALUES (?, ?, ?, ?)
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            // Supply the values separately from the SQL command.
            statement.setString(1, course);
            statement.setString(2, term);
            statement.setInt(3, section);
            statement.setString(4, description);

            statement.executeUpdate();

            System.out.printf(
                    "Created class: %s %s section %d.%n",
                    course, term, section);

        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                System.out.println(
                        "error: That course, term, and section already exist.");
            } else {
                System.out.println("error: " + e.getMessage());
            }
        }
    }

    public static Integer selectClass(
            Connection connection, List<String> parts) {

        // Accept a course, an optional term, and an optional section.
        if (parts.size() < 2 || parts.size() > 4) {
            System.out.println(
                    "error: Use select-class <course> [term] [section]");
            return null;
        }

        String course = parts.get(1);
        String term;

        // Zero means no section was supplied.
        int section = 0;

        if (course.isBlank()) {
            System.out.println("error: Course cannot be blank.");
            return null;
        }

        // With only a course, find its most recent term.
        if (parts.size() == 2) {
            term = findLatestTerm(connection, course);

            if (term == null) {
                return null;
            }
        } else {
            term = parts.get(2);

            if (term.isBlank()) {
                System.out.println("error: Term cannot be blank.");
                return null;
            }
        }

        // Check the section when the user supplies one.
        if (parts.size() == 4) {
            try {
                section = Integer.parseInt(parts.get(3));

                if (section <= 0) {
                    System.out.println(
                            "error: Section must be greater than zero.");
                    return null;
                }
            } catch (NumberFormatException e) {
                System.out.println("error: Section must be a whole number.");
                return null;
            }
        }

        String sql = """
                SELECT
                    class_id,
                    course_number,
                    term,
                    section_number,
                    COUNT(*) OVER () AS match_count
                FROM CLASS
                WHERE course_number = ?
                  AND term = ?
                  AND (? = 0 OR section_number = ?)
                ORDER BY section_number
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, course);
            statement.setString(2, term);
            statement.setInt(3, section);
            statement.setInt(4, section);

            try (ResultSet results = statement.executeQuery()) {
                if (!results.next()) {
                    System.out.println("error: Class not found.");
                    return null;
                }

                // Do not guess when more than one section matches.
                if (results.getLong("match_count") > 1) {
                    System.out.println(
                            "error: More than one section matches. "
                                    + "Specify a section.");

                    System.out.printf(
                            "%-12s %-10s %-8s%n",
                            "Course", "Term", "Section");

                    do {
                        System.out.printf(
                                "%-12s %-10s %-8d%n",
                                results.getString("course_number"),
                                results.getString("term"),
                                results.getInt("section_number"));
                    } while (results.next());

                    return null;
                }

                System.out.printf(
                        "Selected class: %s %s section %d.%n",
                        results.getString("course_number"),
                        results.getString("term"),
                        results.getInt("section_number"));

                // Main uses this ID for commands on the selected class.
                return results.getInt("class_id");
            }

        } catch (SQLException e) {
            System.out.println("error: " + e.getMessage());
            return null;
        }
    }

    private static String findLatestTerm(
            Connection connection, String course) {

        // Our convention is SpYY, SuYY, and FaYY for years 2000–2099.
        // Compare the year first, then Spring, Summer, and Fall.
        String sql = """
                SELECT
                    term,
                    SUM(
                        CASE
                            WHEN LOWER(term) REGEXP '^(sp|su|fa)[0-9]{2}$'
                            THEN 0
                            ELSE 1
                        END
                    ) OVER () AS invalid_terms
                FROM CLASS
                WHERE course_number = ?
                ORDER BY
                    CAST(RIGHT(term, 2) AS UNSIGNED) DESC,
                    CASE LOWER(LEFT(term, 2))
                        WHEN 'sp' THEN 1
                        WHEN 'su' THEN 2
                        WHEN 'fa' THEN 3
                        ELSE 0
                    END DESC
                LIMIT 1
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, course);

            try (ResultSet results = statement.executeQuery()) {
                if (!results.next()) {
                    System.out.println("error: Class not found.");
                    return null;
                }

                // Ask for an explicit term if its format is unfamiliar.
                if (results.getLong("invalid_terms") > 0) {
                    System.out.println(
                            "error: Cannot order this course's terms automatically. "
                                    + "Use an explicit term, or use SpYY, SuYY, and FaYY.");
                    return null;
                }

                return results.getString("term");
            }

        } catch (SQLException e) {
            System.out.println("error: " + e.getMessage());
            return null;
        }
    }

    public static void showClass(Connection connection, Integer classId) {
        // A class must be selected before showing its details.
        if (classId == null) {
            System.out.println("error: Select a class first.");
            return;
        }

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
                WHERE c.class_id = ?
                GROUP BY
                    c.class_id,
                    c.course_number,
                    c.term,
                    c.section_number,
                    c.description
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            // Use the ID saved when the class was selected.
            statement.setInt(1, classId);

            try (ResultSet results = statement.executeQuery()) {
                if (!results.next()) {
                    System.out.println(
                            "error: The selected class no longer exists.");
                    return;
                }

                // Display the details returned by MySQL.
                System.out.printf(
                        "%-12s %-10s %-8s %-10s %s%n",
                        "Course", "Term", "Section", "Students", "Description");

                System.out.printf(
                        "%-12s %-10s %-8d %-10d %s%n",
                        results.getString("course_number"),
                        results.getString("term"),
                        results.getInt("section_number"),
                        results.getLong("student_count"),
                        results.getString("description"));
            }

        } catch (SQLException e) {
            System.out.println("error: " + e.getMessage());
        }
    }

    public static void addCategory(
            Connection connection, Integer classId, List<String> parts) {

        // Categories belong to the selected class.
        if (classId == null) {
            System.out.println("error: Select a class first.");
            return;
        }

        if (parts.size() != 3) {
            System.out.println("error: Use add-category <name> <weight>");
            return;
        }

        String name = parts.get(1);
        BigDecimal weight;

        if (name.isBlank()) {
            System.out.println("error: Category name cannot be blank.");
            return;
        }

        // Read the weight as an exact decimal value.
        try {
            weight = new BigDecimal(parts.get(2));
        } catch (NumberFormatException e) {
            System.out.println("error: Weight must be a number.");
            return;
        }

        if (weight.compareTo(BigDecimal.ZERO) <= 0) {
            System.out.println("error: Weight must be greater than zero.");
            return;
        }

        // Match DECIMAL(6,2) without silently rounding the weight.
        if (weight.stripTrailingZeros().scale() > 2
                || weight.compareTo(new BigDecimal("9999.99")) > 0) {
            System.out.println(
                    "error: Weight must fit within 9999.99 "
                            + "with at most two decimal places.");
            return;
        }

        String sql = """
                INSERT INTO CATEGORY (class_id, name, weight)
                VALUES (?, ?, ?)
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            // Link the category to the selected class.
            statement.setInt(1, classId);
            statement.setString(2, name);
            statement.setBigDecimal(3, weight);

            statement.executeUpdate();

            System.out.printf(
                    "Added category: %s with weight %s.%n",
                    name, weight.toPlainString());

        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                System.out.println(
                        "error: That category already exists in this class.");
            } else {
                System.out.println("error: " + e.getMessage());
            }
        }
    }
}