package org.example;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

// Runs the SQL for classes and categories. Nothing here prints;
// each method hands back what MySQL returned.
public class ClassData {

    // One class as list-classes and show-class display it.
    public record ClassSummary(
            String courseNumber, String term, int sectionNumber,
            String description, long studentCount) {
    }

    // One class that matched a select-class request.
    public record ClassMatch(
            int classId, String courseNumber, String term, int sectionNumber) {
    }

    // A course's most recent term, and how many of its terms we cannot order.
    public record LatestTerm(String term, long invalidTerms) {
    }

    // One category with its weight and the percentage it is worth.
    public record CategoryRow(
            String name, BigDecimal weight, BigDecimal rescaledPercent) {
    }

    // Returns every class with its enrollment count, oldest term first.
    public static List<ClassSummary> listClasses(Connection connection)
            throws SQLException {

        // Let MySQL count the students. Terms sort by year, then Spring,
        // Summer, and Fall, the same order findLatestTerm uses.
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
                ORDER BY
                    CAST(RIGHT(c.term, 2) AS UNSIGNED),
                    CASE LOWER(LEFT(c.term, 2))
                        WHEN 'sp' THEN 1
                        WHEN 'su' THEN 2
                        WHEN 'fa' THEN 3
                        ELSE 0
                    END,
                    c.term,
                    c.course_number,
                    c.section_number
                """;

        List<ClassSummary> classes = new ArrayList<>();

        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet results = statement.executeQuery()) {

            while (results.next()) {
                classes.add(readSummary(results));
            }
        }

        return classes;
    }

    // Saves a new class. MySQL generates its ID.
    public static void insertClass(
            Connection connection, String course, String term,
            int section, String description) throws SQLException {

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
        }
    }

    // Returns the classes with this course and term. A section of zero
    // means any section.
    public static List<ClassMatch> findClasses(
            Connection connection, String course, String term, int section)
            throws SQLException {

        String sql = """
                SELECT
                    class_id,
                    course_number,
                    term,
                    section_number
                FROM CLASS
                WHERE course_number = ?
                  AND term = ?
                  AND (? = 0 OR section_number = ?)
                ORDER BY section_number
                """;

        List<ClassMatch> matches = new ArrayList<>();

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, course);
            statement.setString(2, term);
            statement.setInt(3, section);
            statement.setInt(4, section);

            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    matches.add(new ClassMatch(
                            results.getInt("class_id"),
                            results.getString("course_number"),
                            results.getString("term"),
                            results.getInt("section_number")));
                }
            }
        }

        return matches;
    }

    // Returns the most recent term in which this course has a class,
    // or null if the course has no classes.
    public static LatestTerm findLatestTerm(
            Connection connection, String course) throws SQLException {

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
                    return null;
                }

                return new LatestTerm(
                        results.getString("term"),
                        results.getLong("invalid_terms"));
            }
        }
    }

    // Returns one class with its enrollment count, or null if it no longer exists.
    public static ClassSummary findClass(Connection connection, int classId)
            throws SQLException {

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
                    return null;
                }

                return readSummary(results);
            }
        }
    }

    // Saves a new category in the class.
    public static void insertCategory(
            Connection connection, int classId, String name, BigDecimal weight)
            throws SQLException {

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
        }
    }

    // Returns the class's categories with their weights and rescaled percentages.
    public static List<CategoryRow> listCategories(
            Connection connection, int classId) throws SQLException {

        // Let MySQL rescale each weight against the class's total weight.
        String sql = """
                SELECT
                    name,
                    weight,
                    weight * 100 / SUM(weight) OVER () AS rescaled_percent
                FROM CATEGORY
                WHERE class_id = ?
                ORDER BY name
                """;

        List<CategoryRow> categories = new ArrayList<>();

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, classId);

            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    categories.add(new CategoryRow(
                            results.getString("name"),
                            results.getBigDecimal("weight"),
                            results.getBigDecimal("rescaled_percent")));
                }
            }
        }

        return categories;
    }

    // Reads one class summary from the current row.
    private static ClassSummary readSummary(ResultSet results)
            throws SQLException {

        return new ClassSummary(
                results.getString("course_number"),
                results.getString("term"),
                results.getInt("section_number"),
                results.getString("description"),
                results.getLong("student_count"));
    }
}
