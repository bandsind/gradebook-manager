package org.example;

import java.math.BigDecimal;
import java.util.List;

// Prints everything the user sees. Commands decide what to show;
// this class decides how it looks. It never talks to the database.
public class Output {

    // Prints the prompt that waits for the next command.
    public static void prompt() {
        System.out.print("gradebook> ");
    }

    // Prints a plain message, such as a confirmation that something was saved.
    public static void info(String message) {
        System.out.println(message);
    }

    // Prints a one-line error that starts with "error:".
    public static void error(String message) {
        System.out.println("error: " + oneLine(message));
    }

    // Prints a one-line warning that starts with "warning:".
    public static void warning(String message) {
        System.out.println("warning: " + oneLine(message));
    }

    // Prints classes with their enrollment counts, one per line.
    public static void printClasses(List<ClassData.ClassSummary> classes) {
        // Print the headings, followed by each class.
        System.out.printf(
                "%-12s %-10s %-8s %-10s %s%n",
                "Course", "Term", "Section", "Students", "Description");

        for (ClassData.ClassSummary summary : classes) {
            System.out.printf(
                    "%-12s %-10s %-8d %-10d %s%n",
                    summary.courseNumber(),
                    summary.term(),
                    summary.sectionNumber(),
                    summary.studentCount(),
                    summary.description());
        }
    }

    // Prints the sections that matched when select-class could not pick one.
    public static void printClassMatches(List<ClassData.ClassMatch> matches) {
        System.out.printf("%-12s %-10s %-8s%n", "Course", "Term", "Section");

        for (ClassData.ClassMatch match : matches) {
            System.out.printf(
                    "%-12s %-10s %-8d%n",
                    match.courseNumber(),
                    match.term(),
                    match.sectionNumber());
        }
    }

    // Prints categories with their weights and rescaled percentages.
    public static void printCategories(List<ClassData.CategoryRow> categories) {
        // Print the headings, followed by each category.
        System.out.printf("%-20s %10s %10s%n", "Category", "Weight", "Percent");

        for (ClassData.CategoryRow category : categories) {
            // Round the percentage only when it is printed.
            System.out.printf(
                    "%-20s %10s %9.2f%%%n",
                    category.name(),
                    category.weight().toPlainString(),
                    category.rescaledPercent());
        }
    }

    // Prints assignments grouped by category, starting a new group
    // whenever the category changes.
    public static void printAssignments(List<AssignmentData.AssignmentRow> rows) {
        System.out.printf(
                "    %-24s %10s  %s%n", "Assignment", "Points", "Description");

        String currentCategory = null;

        for (AssignmentData.AssignmentRow row : rows) {
            // Start a new group each time the category changes.
            if (!row.categoryName().equals(currentCategory)) {
                System.out.printf(
                        "%s (total possible: %s)%n",
                        row.categoryName(),
                        row.categoryPossible().toPlainString());
                currentCategory = row.categoryName();
            }

            // The query gives an empty row for an empty category.
            if (row.assignmentName() == null) {
                System.out.println("    (no assignments)");
            } else {
                System.out.printf(
                        "    %-24s %10s  %s%n",
                        row.assignmentName(),
                        row.pointValue().toPlainString(),
                        row.description());
            }
        }
    }

    // Prints students with their usernames and IDs.
    public static void printStudents(List<StudentData.StudentRow> students) {
        // Print the headings, followed by each student.
        System.out.printf("%-16s %-12s %s%n", "Username", "Student ID", "Name");

        for (StudentData.StudentRow student : students) {
            System.out.printf(
                    "%-16s %-12s %s%n",
                    student.username(),
                    student.studentId(),
                    student.name());
        }
    }

    // Prints one student's grades: every assignment by category, a subtotal
    // for each category, and the total and attempted grades.
    public static void printStudentGrades(
            String username, StudentData.StudentInClass student,
            List<GradeData.StudentGradeRow> rows) {

        System.out.printf(
                "Grades for %s (%s), student ID %s%n",
                username, student.name(), student.studentId());

        GradeData.StudentGradeRow previous = null;

        for (GradeData.StudentGradeRow row : rows) {
            if (previous == null
                    || !row.categoryName().equals(previous.categoryName())) {

                // Close the previous group before starting the next one.
                if (previous != null) {
                    printSubtotal(previous);
                }

                System.out.printf(
                        "%n%s (weight %s)%n",
                        row.categoryName(),
                        formatAmount(row.categoryWeight()));
            }

            // The query gives an empty row for a category with no assignments.
            if (row.assignmentName() == null) {
                System.out.println("    (no assignments)");
            } else {
                // An ungraded assignment is shown as such, never as zero.
                System.out.printf(
                        "    %-24s %10s / %s%n",
                        row.assignmentName(),
                        row.points() == null ? "ungraded" : formatAmount(row.points()),
                        formatAmount(row.pointValue()));
            }

            previous = row;
        }

        // Close the last group, then show both figures together.
        // They are the same on every row, so the last row has them.
        printSubtotal(previous);

        System.out.println();
        System.out.printf(
                "%-17s %s%n", "Total grade:", formatGrade(previous.totalGrade()));
        System.out.printf(
                "%-17s %s%n", "Attempted grade:",
                formatGrade(previous.attemptedGrade()));
    }

    // Prints every student's total and attempted grades.
    public static void printGradebook(List<GradeData.GradebookRow> rows) {
        // Print the headings, followed by each student.
        System.out.printf(
                "%-16s %-12s %-28s %8s %10s%n",
                "Username", "Student ID", "Name", "Total", "Attempted");

        for (GradeData.GradebookRow row : rows) {
            System.out.printf(
                    "%-16s %-12s %-28s %8s %10s%n",
                    row.username(),
                    row.studentId(),
                    row.name(),
                    formatGrade(row.totalGrade()),
                    formatGrade(row.attemptedGrade()));
        }
    }

    // Prints the short list of commands for help with no argument.
    public static void printHelpList(List<HelpCommands.CommandHelp> commands) {
        System.out.println("Commands (type help <command> for details):");

        for (HelpCommands.CommandHelp command : commands) {
            System.out.printf("  %-18s %s%n", command.name(), command.summary());
        }
    }

    // Prints how to use one command and what it does.
    public static void printHelpDetails(HelpCommands.CommandHelp command) {
        System.out.println("Usage: " + command.usage());
        System.out.print(command.details());
    }

    // Prints one category's subtotal line exactly as MySQL calculated it.
    private static void printSubtotal(GradeData.StudentGradeRow row) {
        System.out.printf(
                "    Subtotal: %s earned of %s attempted, %s possible%n",
                formatAmount(row.categoryEarned()),
                formatAmount(row.categoryAttempted()),
                formatAmount(row.categoryPossible()));
    }

    // Shows a grade to two decimal places, or n/a when it is undefined.
    // This is the only place a grade is rounded.
    private static String formatGrade(BigDecimal grade) {
        return grade == null ? "n/a" : String.format("%.2f", grade);
    }

    // Shows a point value or weight to two decimal places, or a dash if missing.
    private static String formatAmount(BigDecimal amount) {
        return amount == null ? "-" : String.format("%.2f", amount);
    }

    // Keeps a message on one line, since database messages can contain line breaks.
    private static String oneLine(String message) {
        if (message == null) {
            return "Something went wrong.";
        }

        return message.replaceAll("[\\r\\n]+", " ").trim();
    }
}
