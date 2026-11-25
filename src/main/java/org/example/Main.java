package org.example;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.List;
import java.util.Properties;
import java.util.Scanner;

public class Main {

    // Connects to MySQL, then reads and runs commands until the user quits.
    public static void main(String[] args) {
        // Hold the database connection settings.
        Properties config = new Properties();

        // Read the settings from the file beside pom.xml.
        try (Reader reader =
                     Files.newBufferedReader(Path.of("config.properties"))) {
            config.load(reader);
        } catch (IOException e) {
            // Stop here if the settings file cannot be read.
            Output.error("Could not read config.properties.");
            return;
        }

        // Open the database connection and close it when finished.
        try (Connection connection = DriverManager.getConnection(
                config.getProperty("db.url"),
                config.getProperty("db.user"),
                config.getProperty("db.password"))) {

            Output.info("SUCCESS: Java connected to " + connection.getCatalog());

            // No class is selected when the program starts.
            Integer selectedClassId = null;

            // Read commands typed into the console.
            try (Scanner input = new Scanner(System.in)) {
                while (true) {
                    Output.prompt();

                    // Stop if the input has ended.
                    if (!input.hasNextLine()) {
                        break;
                    }

                    // Separate the command into its name and arguments.
                    List<String> parts;

                    try {
                        parts = CommandParser.parse(input.nextLine());
                    } catch (IllegalArgumentException e) {
                        // Report the problem and ask for another command.
                        Output.error(e.getMessage());
                        continue;
                    }

                    // Ignore an empty line.
                    if (parts.isEmpty()) {
                        continue;
                    }

                    // Leave the loop when the user wants to exit.
                    String command = parts.get(0);

                    if (command.equals("quit") || command.equals("exit")) {
                        Output.info("Goodbye.");
                        break;
                    }

                    // A problem in one command should cost that command,
                    // not the whole session.
                    try {
                        selectedClassId = runCommand(
                                connection, parts, selectedClassId);
                    } catch (RuntimeException e) {
                        Output.error("Unexpected problem: " + e);
                    }

                    // A command closes the connection only when it can no longer
                    // be trusted, so stop cleanly instead of failing every command.
                    if (connection.isClosed()) {
                        Output.error("Lost the database connection. "
                                + "Please restart the program.");
                        break;
                    }
                }
            }

        } catch (SQLException e) {
            // Show what went wrong if the database connection fails.
            Output.error(e.getMessage());
        }
    }

    // Runs one command and returns the class that is selected afterwards.
    private static Integer runCommand(
            Connection connection, List<String> parts, Integer selectedClassId) {

        // The first piece tells us which command to run.
        String command = parts.get(0);

        if (command.equals("help")) {
            // List the commands, or explain one of them.
            HelpCommands.help(parts);

        } else if (command.equals("new-class")) {
            // Pass the class details to the class handler.
            ClassCommands.newClass(connection, parts);

        } else if (command.equals("select-class")) {
            Integer foundClassId = ClassCommands.selectClass(connection, parts);

            // Keep the previous selection if the requested class was not found.
            if (foundClassId != null) {
                return foundClassId;
            }

        } else if (command.equals("show-class")) {
            ClassCommands.showClass(connection, selectedClassId, parts);

        } else if (command.equals("add-category")) {
            ClassCommands.addCategory(connection, selectedClassId, parts);

        } else if (command.equals("add-assignment")) {
            AssignmentCommands.addAssignment(connection, selectedClassId, parts);

        } else if (command.equals("add-student")) {
            StudentCommands.addStudent(connection, selectedClassId, parts);

        } else if (command.equals("list-classes")) {
            // Use the database connection that is already open.
            ClassCommands.listClasses(connection);

        } else if (command.equals("show-categories")) {
            ClassCommands.showCategories(connection, selectedClassId, parts);

        } else if (command.equals("show-assignments")) {
            AssignmentCommands.showAssignments(connection, selectedClassId, parts);

        } else if (command.equals("show-students")) {
            StudentCommands.showStudents(connection, selectedClassId, parts);

        } else if (command.equals("grade")) {
            GradeCommands.grade(connection, selectedClassId, parts);

        } else if (command.equals("student-grades")) {
            // Both reports get their numbers from one query each.
            ReportCommands.studentGrades(connection, selectedClassId, parts);

        } else if (command.equals("gradebook")) {
            ReportCommands.gradebook(connection, selectedClassId, parts);

        } else {
            Output.error("Unknown command. Type help.");
        }

        return selectedClassId;
    }
}
