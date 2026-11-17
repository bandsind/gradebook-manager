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
    public static void main(String[] args) {
        // Hold the database connection settings.
        Properties config = new Properties();

        // Read the settings from the file beside pom.xml.
        try (Reader reader =
                     Files.newBufferedReader(Path.of("config.properties"))) {
            config.load(reader);
        } catch (IOException e) {
            // Stop here if the settings file cannot be read.
            System.out.println("error: Could not read config.properties.");
            return;
        }

        // Open the database connection and close it when finished.
        try (Connection connection = DriverManager.getConnection(
                config.getProperty("db.url"),
                config.getProperty("db.user"),
                config.getProperty("db.password"))) {

            System.out.println(
                    "SUCCESS: Java connected to " + connection.getCatalog());

            // No class is selected when the program starts.
            Integer selectedClassId = null;

            // Read commands typed into the console.
            try (Scanner input = new Scanner(System.in)) {
                while (true) {
                    System.out.print("gradebook> ");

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
                        System.out.println("error: " + e.getMessage());
                        continue;
                    }

                    // Ignore an empty line.
                    if (parts.isEmpty()) {
                        continue;
                    }

                    // The first piece tells us which command to run.
                    String command = parts.get(0);

                    // Leave the loop when the user wants to exit.
                    if (command.equals("quit") || command.equals("exit")) {
                        System.out.println("Goodbye.");
                        break;
                    }

                    // Run the matching command.
                    if (command.equals("help")) {
                        System.out.println(
                                "Available commands: help, new-class, "
                                        + "list-classes, quit, exit");

                    } else if (command.equals("new-class")) {
                        // Pass the class details to the class handler.
                        ClassCommands.newClass(connection, parts);

                    } else if (command.equals("select-class")) {
                        Integer foundClassId = ClassCommands.selectClass(connection, parts);

                        // Keep the previous selection if the requested class was not found.
                        if (foundClassId != null) {
                            selectedClassId = foundClassId;
                        }
                    } else if (command.equals("show-class")) {
                        // This command does not take any arguments.
                        if (parts.size() != 1) {
                            System.out.println("error: Use show-class");
                        } else {
                            ClassCommands.showClass(connection, selectedClassId);
                        }

                    } else if (command.equals("add-category")) {
                        ClassCommands.addCategory(connection, selectedClassId, parts);

                    } else if (command.equals("add-assignment")) {
                        AssignmentCommands.addAssignment(connection, selectedClassId, parts);

                    } else if (command.equals("add-student")) {
                        StudentCommands.addStudent(connection, selectedClassId, parts);

                    } else if (command.equals("list-classes")) {
                        // Use the database connection that is already open.
                        ClassCommands.listClasses(connection);

                    } else {
                        System.out.println(
                                "error: Unknown command. Type help.");
                    }
                }
            }

        } catch (SQLException e) {
            // Show what went wrong if the database connection fails.
            System.out.println("error: " + e.getMessage());
        }
    }
}