package org.example;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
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

        // Connect using the address, username, and password from the file.
        // The connection closes automatically when this block ends.
        try (Connection connection = DriverManager.getConnection(
                config.getProperty("db.url"),
                config.getProperty("db.user"),
                config.getProperty("db.password"))) {

            // Show which database we connected to.
            System.out.println(
                    "SUCCESS: Java connected to " + connection.getCatalog());
            // Read commands typed into the console.
            try (Scanner input = new Scanner(System.in)) {
                while (true) {
                    System.out.print("gradebook> ");

                    // Stop if the input has ended.
                    if (!input.hasNextLine()) {
                        break;
                    }

                    // Remove extra spaces from the beginning and end.
                    String command = input.nextLine().trim();

                    // Ignore an empty line.
                    if (command.isEmpty()) {
                        continue;
                    }

                    // Leave the loop when the user wants to exit.
                    if (command.equals("quit") || command.equals("exit")) {
                        System.out.println("Goodbye.");
                        break;
                    }
                    if (command.equals("help")) {
                        System.out.println(
                                "Available commands: help, list-classes, quit, exit");
                    } else if (command.equals("list-classes")) {
                        // Use the database connection that is already open.
                        ClassCommands.listClasses(connection);
                    } else {
                        System.out.println("error: Unknown command. Type help.");
                    }


                }
            }

        } catch (SQLException e) {
            // Show what went wrong if the connection fails.
            System.out.println("error: " + e.getMessage());
        }
    }
}