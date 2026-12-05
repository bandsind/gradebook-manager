package org.example;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

// Runs the SQL for grades and the two reports. Nothing here prints, and
// nothing here calculates: every number comes straight from MySQL.
public class GradeData {

    // Returns one row per assignment (or an empty row for a category with no
    // assignments), along with category subtotals and the student's overall grades.
    private static final String STUDENT_GRADES_SQL = """
            WITH
                params AS (
                    SELECT ? AS class_id, ? AS student_id
                ),
                assignment_rows AS (
                    SELECT
                        c.name AS category_name,
                        c.weight AS category_weight,
                        a.name AS assignment_name,
                        a.point_value,
                        g.points_earned AS points
                    FROM params AS p
                    JOIN CATEGORY AS c
                        ON c.class_id = p.class_id
                    LEFT JOIN ASSIGNMENT AS a
                        ON a.class_id = c.class_id
                       AND a.category_name = c.name
                    LEFT JOIN GRADES AS g
                        ON g.assignment_id = a.assignment_id
                       AND g.class_id = a.class_id
                       AND g.student_id = p.student_id
                ),
                category_totals AS (
                    SELECT
                        category_name,
                        category_weight,
                        COALESCE(SUM(points), 0) AS category_earned,
                        COALESCE(
                            SUM(CASE WHEN points IS NOT NULL THEN point_value ELSE 0 END),
                            0
                        ) AS category_attempted,
                        COALESCE(SUM(point_value), 0) AS category_possible
                    FROM assignment_rows
                    GROUP BY category_name, category_weight
                ),
                overall AS (
                    SELECT
                        SUM(
                            CASE
                                WHEN category_possible > 0
                                THEN (category_earned / category_possible) * category_weight
                                ELSE 0
                            END
                        ) * 100 / NULLIF(
                            SUM(CASE WHEN category_possible > 0 THEN category_weight ELSE 0 END),
                            0
                        ) AS total_grade,
                        SUM(
                            CASE
                                WHEN category_attempted > 0
                                THEN (category_earned / category_attempted) * category_weight
                                ELSE 0
                            END
                        ) * 100 / NULLIF(
                            SUM(CASE WHEN category_attempted > 0 THEN category_weight ELSE 0 END),
                            0
                        ) AS attempted_grade
                    FROM category_totals
                )
            SELECT
                ar.category_name,
                ar.category_weight,
                ar.assignment_name,
                ar.point_value,
                ar.points,
                ct.category_earned,
                ct.category_attempted,
                ct.category_possible,
                o.total_grade,
                o.attempted_grade
            FROM assignment_rows AS ar
            JOIN category_totals AS ct
                ON ct.category_name = ar.category_name
            CROSS JOIN overall AS o
            ORDER BY ar.category_name, ar.assignment_name
            """;

    // Returns every enrolled student in the class, ordered by last name,
    // with their total and attempted grades rescaled to 100.
    private static final String GRADEBOOK_SQL = """
            WITH
                enrolled AS (
                    SELECT
                        e.class_id,
                        s.student_id,
                        s.username,
                        s.name
                    FROM ENROLLMENT AS e
                    JOIN STUDENT AS s
                        ON s.student_id = e.student_id
                    WHERE e.class_id = ?
                ),
                category_totals AS (
                    SELECT
                        en.student_id,
                        c.name AS category_name,
                        c.weight AS category_weight,
                        COALESCE(SUM(g.points_earned), 0) AS category_earned,
                        COALESCE(
                            SUM(CASE WHEN g.points_earned IS NOT NULL THEN a.point_value ELSE 0 END),
                            0
                        ) AS category_attempted,
                        COALESCE(SUM(a.point_value), 0) AS category_possible
                    FROM enrolled AS en
                    LEFT JOIN CATEGORY AS c
                        ON c.class_id = en.class_id
                    LEFT JOIN ASSIGNMENT AS a
                        ON a.class_id = c.class_id
                       AND a.category_name = c.name
                    LEFT JOIN GRADES AS g
                        ON g.assignment_id = a.assignment_id
                       AND g.class_id = a.class_id
                       AND g.student_id = en.student_id
                    GROUP BY en.student_id, c.name, c.weight
                )
            SELECT
                en.username,
                en.student_id,
                en.name,
                SUM(
                    CASE
                        WHEN ct.category_possible > 0
                        THEN (ct.category_earned / ct.category_possible) * ct.category_weight
                        ELSE 0
                    END
                ) * 100 / NULLIF(
                    SUM(CASE WHEN ct.category_possible > 0 THEN ct.category_weight ELSE 0 END),
                    0
                ) AS total_grade,
                SUM(
                    CASE
                        WHEN ct.category_attempted > 0
                        THEN (ct.category_earned / ct.category_attempted) * ct.category_weight
                        ELSE 0
                    END
                ) * 100 / NULLIF(
                    SUM(CASE WHEN ct.category_attempted > 0 THEN ct.category_weight ELSE 0 END),
                    0
                ) AS attempted_grade
            FROM enrolled AS en
            LEFT JOIN category_totals AS ct
                ON ct.student_id = en.student_id
            GROUP BY en.student_id, en.username, en.name
            ORDER BY en.name, en.username
            """;

    // One row of the student-grades report, exactly as the query returns it.
    public record StudentGradeRow(
            String categoryName, BigDecimal categoryWeight,
            String assignmentName, BigDecimal pointValue, BigDecimal points,
            BigDecimal categoryEarned, BigDecimal categoryAttempted,
            BigDecimal categoryPossible,
            BigDecimal totalGrade, BigDecimal attemptedGrade) {
    }

    // One row of the gradebook report, exactly as the query returns it.
    public record GradebookRow(
            String username, String studentId, String name,
            BigDecimal totalGrade, BigDecimal attemptedGrade) {
    }

    // Saves a grade, replacing the student's earlier grade for the assignment.
    public static void saveGrade(
            Connection connection, String studentId, int classId,
            int assignmentId, BigDecimal points) throws SQLException {

        // Insert the grade, or replace the one already there. Foreign keys
        // reject a student who is not enrolled or an assignment from another class.
        String sql = """
                INSERT INTO GRADES
                    (student_id, class_id, assignment_id, points_earned)
                VALUES (?, ?, ?, ?) AS new_grade
                ON DUPLICATE KEY UPDATE points_earned = new_grade.points_earned
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, studentId);
            statement.setInt(2, classId);
            statement.setInt(3, assignmentId);
            statement.setBigDecimal(4, points);

            statement.executeUpdate();
        }
    }

    // Runs the student-grades query for one student in the class.
    public static List<StudentGradeRow> studentGrades(
            Connection connection, int classId, String studentId)
            throws SQLException {

        List<StudentGradeRow> rows = new ArrayList<>();

        try (PreparedStatement statement =
                     connection.prepareStatement(STUDENT_GRADES_SQL)) {
            statement.setInt(1, classId);
            statement.setString(2, studentId);

            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    rows.add(new StudentGradeRow(
                            results.getString("category_name"),
                            results.getBigDecimal("category_weight"),
                            results.getString("assignment_name"),
                            results.getBigDecimal("point_value"),
                            results.getBigDecimal("points"),
                            results.getBigDecimal("category_earned"),
                            results.getBigDecimal("category_attempted"),
                            results.getBigDecimal("category_possible"),
                            results.getBigDecimal("total_grade"),
                            results.getBigDecimal("attempted_grade")));
                }
            }
        }

        return rows;
    }

    // Runs the gradebook query for the class.
    public static List<GradebookRow> gradebook(
            Connection connection, int classId) throws SQLException {

        List<GradebookRow> rows = new ArrayList<>();

        try (PreparedStatement statement =
                     connection.prepareStatement(GRADEBOOK_SQL)) {
            statement.setInt(1, classId);

            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    rows.add(new GradebookRow(
                            results.getString("username"),
                            results.getString("student_id"),
                            results.getString("name"),
                            results.getBigDecimal("total_grade"),
                            results.getBigDecimal("attempted_grade")));
                }
            }
        }

        return rows;
    }
}