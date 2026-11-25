package org.example;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public class ClassCommands {

    // Lists every class with its course, term, section, description,
    // and the number of students enrolled.
    public static void listClasses(Connection connection) {
        try {
            // Get every class and let MySQL count its students.
            List<ClassData.ClassSummary> classes = ClassData.listClasses(connection);

            if (classes.isEmpty()) {
                Output.info("No classes found.");
                return;
            }

            Output.printClasses(classes);

        } catch (SQLException e) {
            Output.error(e.getMessage());
        }
    }

    // Creates a class from a course, term, section, and quoted description.
    public static void newClass(Connection connection, List<String> parts) {
        // Expect the command followed by four arguments.
        if (parts.size() != 5) {
            Output.error("Use new-class <course> <term> <section> \"<description>\"");
            return;
        }

        String course = parts.get(1);
        String term = parts.get(2);
        String description = parts.get(4);
        int section;

        if (course.isBlank() || term.isBlank() || description.isBlank()) {
            Output.error("Course, term, and description cannot be blank.");
            return;
        }

        // Make sure the section is a positive whole number.
        try {
            section = Integer.parseInt(parts.get(3));

            if (section <= 0) {
                Output.error("Section must be greater than zero.");
                return;
            }
        } catch (NumberFormatException e) {
            Output.error("Section must be a whole number.");
            return;
        }

        try {
            // Let MySQL generate the class ID.
            ClassData.insertClass(connection, course, term, section, description);

            Output.info(String.format(
                    "Created class: %s %s section %d.", course, term, section));

        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                Output.error("That course, term, and section already exist.");
            } else {
                Output.error(e.getMessage());
            }
        }
    }

    // Finds the requested class and returns its ID so Main can keep it selected.
    // Returns null, after printing an error, when no single class matches.
    public static Integer selectClass(
            Connection connection, List<String> parts) {

        // Accept a course, an optional term, and an optional section.
        if (parts.size() < 2 || parts.size() > 4) {
            Output.error("Use select-class <course> [term] [section]");
            return null;
        }

        String course = parts.get(1);
        String term;

        // Zero means no section was supplied.
        int section = 0;

        if (course.isBlank()) {
            Output.error("Course cannot be blank.");
            return null;
        }

        try {
            // With only a course, find its most recent term.
            if (parts.size() == 2) {
                ClassData.LatestTerm latest =
                        ClassData.findLatestTerm(connection, course);

                if (latest == null) {
                    Output.error("Class not found.");
                    return null;
                }

                // Ask for an explicit term if its format is unfamiliar.
                if (latest.invalidTerms() > 0) {
                    Output.error(
                            "Cannot order this course's terms automatically. "
                                    + "Use an explicit term, or use SpYY, SuYY, and FaYY.");
                    return null;
                }

                term = latest.term();
            } else {
                term = parts.get(2);

                if (term.isBlank()) {
                    Output.error("Term cannot be blank.");
                    return null;
                }
            }

            // Check the section when the user supplies one.
            if (parts.size() == 4) {
                try {
                    section = Integer.parseInt(parts.get(3));

                    if (section <= 0) {
                        Output.error("Section must be greater than zero.");
                        return null;
                    }
                } catch (NumberFormatException e) {
                    Output.error("Section must be a whole number.");
                    return null;
                }
            }

            List<ClassData.ClassMatch> matches =
                    ClassData.findClasses(connection, course, term, section);

            if (matches.isEmpty()) {
                Output.error("Class not found.");
                return null;
            }

            // Do not guess when more than one section matches.
            if (matches.size() > 1) {
                Output.error("More than one section matches. Specify a section.");
                Output.printClassMatches(matches);
                return null;
            }

            ClassData.ClassMatch match = matches.get(0);

            Output.info(String.format(
                    "Selected class: %s %s section %d.",
                    match.courseNumber(), match.term(), match.sectionNumber()));

            // Main uses this ID for commands on the selected class.
            return match.classId();

        } catch (SQLException e) {
            Output.error(e.getMessage());
            return null;
        }
    }

    // Shows the selected class and how many students are enrolled in it.
    public static void showClass(
            Connection connection, Integer classId, List<String> parts) {

        // This command does not take any arguments.
        if (parts.size() != 1) {
            Output.error("Use show-class");
            return;
        }

        // A class must be selected before showing its details.
        if (classId == null) {
            Output.error("Select a class first.");
            return;
        }

        try {
            ClassData.ClassSummary summary = ClassData.findClass(connection, classId);

            if (summary == null) {
                Output.error("The selected class no longer exists.");
                return;
            }

            // Display the details returned by MySQL.
            Output.printClasses(List.of(summary));

        } catch (SQLException e) {
            Output.error(e.getMessage());
        }
    }

    // Adds a grading category with a weight to the selected class.
    public static void addCategory(
            Connection connection, Integer classId, List<String> parts) {

        // Categories belong to the selected class.
        if (classId == null) {
            Output.error("Select a class first.");
            return;
        }

        if (parts.size() != 3) {
            Output.error("Use add-category <name> <weight>");
            return;
        }

        String name = parts.get(1);
        BigDecimal weight;

        if (name.isBlank()) {
            Output.error("Category name cannot be blank.");
            return;
        }

        // Read the weight as an exact decimal value.
        try {
            weight = new BigDecimal(parts.get(2));
        } catch (NumberFormatException e) {
            Output.error("Weight must be a number.");
            return;
        }

        if (weight.compareTo(BigDecimal.ZERO) <= 0) {
            Output.error("Weight must be greater than zero.");
            return;
        }

        // Match DECIMAL(6,2) without silently rounding the weight.
        if (weight.stripTrailingZeros().scale() > 2
                || weight.compareTo(new BigDecimal("9999.99")) > 0) {
            Output.error(
                    "Weight must fit within 9999.99 with at most two decimal places.");
            return;
        }

        try {
            ClassData.insertCategory(connection, classId, name, weight);

            Output.info(String.format(
                    "Added category: %s with weight %s.",
                    name, weight.toPlainString()));

        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                Output.error("That category already exists in this class.");
            } else {
                Output.error(e.getMessage());
            }
        }
    }

    // Lists the selected class's categories with their weights and the
    // percentage each one is worth once the weights are rescaled to 100.
    public static void showCategories(
            Connection connection, Integer classId, List<String> parts) {

        // Categories belong to the selected class.
        if (classId == null) {
            Output.error("Select a class first.");
            return;
        }

        if (parts.size() != 1) {
            Output.error("Use show-categories");
            return;
        }

        try {
            List<ClassData.CategoryRow> categories =
                    ClassData.listCategories(connection, classId);

            if (categories.isEmpty()) {
                Output.info("No categories in this class yet.");
                return;
            }

            Output.printCategories(categories);

        } catch (SQLException e) {
            Output.error(e.getMessage());
        }
    }
}
