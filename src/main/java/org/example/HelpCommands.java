package org.example;

import java.util.List;

public class HelpCommands {

    // Describes one command: its name, how to type it, a one-line summary,
    // and a longer explanation for help <command>. Output prints these.
    record CommandHelp(
            String name, String usage, String summary, String details) {
    }

    // Every command the shell understands, in the order help lists them.
    private static final List<CommandHelp> COMMANDS = List.of(
            new CommandHelp(
                    "new-class",
                    "new-class <course> <term> <section> \"<description>\"",
                    "Create a class.",
                    """
                    Creates a class. Example: new-class CS410 Fa26 1 "Databases"
                    Fails if that course, term, and section already exist.
                    """),
            new CommandHelp(
                    "list-classes",
                    "list-classes",
                    "List every class.",
                    """
                    Lists every class with its course, term, section, description,
                    and the number of students enrolled.
                    """),
            new CommandHelp(
                    "select-class",
                    "select-class <course> [<term>] [<section>]",
                    "Make a class active.",
                    """
                    With only a course, selects that course's one section in its
                    most recent term. With a course and term, selects the one section
                    in that term. With all three, selects exactly that section.
                    If more than one section matches, lists them so you can choose.
                    Finding the most recent term needs terms written as SpYY, SuYY,
                    or FaYY, for example Fa26.
                    """),
            new CommandHelp(
                    "show-class",
                    "show-class",
                    "Show the active class.",
                    """
                    Shows the active class and how many students are enrolled in it.
                    """),
            new CommandHelp(
                    "show-categories",
                    "show-categories",
                    "List the active class's categories.",
                    """
                    Lists each category's weight as entered and the percentage it is
                    worth once the weights are rescaled to add up to 100.
                    """),
            new CommandHelp(
                    "add-category",
                    "add-category <name> <weight>",
                    "Add a grading category.",
                    """
                    Adds a category to the active class. Fails if the name is already
                    used in this class or the weight is not a positive number.
                    Put a name with spaces in double quotes.
                    """),
            new CommandHelp(
                    "show-assignments",
                    "show-assignments",
                    "List the active class's assignments.",
                    """
                    Lists assignments grouped by category, with their point values
                    and each category's total possible points.
                    """),
            new CommandHelp(
                    "add-assignment",
                    "add-assignment <name> <category> <points> \"<description>\"",
                    "Add an assignment.",
                    """
                    Adds an assignment to a category in the active class. Fails if the
                    name is already used in this class, the category does not exist
                    in this class, or the points are not positive.
                    """),
            new CommandHelp(
                    "add-student",
                    "add-student <username> [<student-id> <last> <first>]",
                    "Enroll a student.",
                    """
                    add-student <username> <student-id> <last> <first>
                        Creates the student if needed, then enrolls them in the active
                        class. If the student exists under a different name, updates
                        the name and shows the old and new values.
                    add-student <username>
                        Enrolls a student who already exists.
                    Either form fails if the student is already enrolled.
                    """),
            new CommandHelp(
                    "show-students",
                    "show-students [<string>]",
                    "List the active class's students.",
                    """
                    With no argument, lists every student in the active class.
                    With a string, lists those whose username or name contains it,
                    ignoring upper and lower case.
                    """),
            new CommandHelp(
                    "grade",
                    "grade <assignment> <username> <points>",
                    "Record a grade.",
                    """
                    Records the student's points for an assignment in the active
                    class, replacing any earlier grade. Fails if the assignment is not
                    in this class, the student is not enrolled, or the points are
                    negative. Points above the assignment's maximum are recorded
                    with a warning.
                    """),
            new CommandHelp(
                    "student-grades",
                    "student-grades <username>",
                    "Show one student's grades.",
                    """
                    Shows every assignment in the active class grouped by category,
                    with the student's grade or "ungraded", a subtotal for each
                    category, and the student's total and attempted grades.
                    """),
            new CommandHelp(
                    "gradebook",
                    "gradebook",
                    "Show grades for the whole class.",
                    """
                    Lists every student in the active class, ordered by last name,
                    with their total and attempted grades. The total grade counts
                    ungraded work as zero. The attempted grade counts only graded
                    work and shows n/a until something has been graded.
                    """),
            new CommandHelp(
                    "help",
                    "help [<command>]",
                    "List the commands, or explain one.",
                    """
                    With no argument, lists every command.
                    With a command name, explains that command.
                    """),
            new CommandHelp(
                    "quit",
                    "quit  or  exit",
                    "Close the connection and leave.",
                    """
                    Closes the database connection and exits.
                    Ctrl-D at the prompt does the same.
                    """));

    // Lists every command, or explains one command when its name is given.
    public static void help(List<String> parts) {
        if (parts.size() > 2) {
            Output.error("Use help [<command>]");
            return;
        }

        // With no argument, show a short line for every command.
        if (parts.size() == 1) {
            Output.printHelpList(COMMANDS);
            return;
        }

        // exit is another name for quit.
        String wanted = parts.get(1).equals("exit") ? "quit" : parts.get(1);

        for (CommandHelp command : COMMANDS) {
            if (command.name().equals(wanted)) {
                Output.printHelpDetails(command);
                return;
            }
        }

        Output.error("Unknown command. Type help.");
    }
}
