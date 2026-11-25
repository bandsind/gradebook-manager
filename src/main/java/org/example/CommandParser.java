package org.example;

import java.util.ArrayList;
import java.util.List;

public class CommandParser {

    // Splits one command line into the command name and its arguments.
    // Text inside double quotes stays together as one argument.
    public static List<String> parse(String line) {
        // Hold the command and its arguments.
        List<String> parts = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        boolean insideQuotes = false;
        boolean started = false;

        // Read the command one character at a time.
        for (int i = 0; i < line.length(); i++) {
            char character = line.charAt(i);

            if (character == '"') {
                // Keep spaces inside quotes as part of the same argument.
                insideQuotes = !insideQuotes;
                started = true;

            } else if (Character.isWhitespace(character) && !insideQuotes) {
                // A space outside quotes ends the current argument.
                if (started) {
                    parts.add(current.toString());
                    current.setLength(0);
                    started = false;
                }

            } else {
                current.append(character);
                started = true;
            }
        }

        // Do not accept a command with an unfinished quote.
        if (insideQuotes) {
            throw new IllegalArgumentException(
                    "Missing closing quotation mark.");
        }

        // Save the last argument, including an empty quoted argument.
        if (started) {
            parts.add(current.toString());
        }

        return parts;
    }
}