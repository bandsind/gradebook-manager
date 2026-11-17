# Gradebook Manager

A Java command-line gradebook manager backed by MySQL. Java reads commands, sends prepared SQL statements, and displays the results. MySQL stores the records and enforces database constraints.

## Setup and running

1. Install Java 21 or later, MySQL, and IntelliJ IDEA with Maven support.
2. Open `pom.xml` as a Maven project and let Maven download its dependencies.
3. On a fresh database setup, import the schema from the project directory:

   ```bash
   mysql -u root -p < schema.sql
   ```

   The script creates and selects `gradebook`. It is intended for an initial setup, not for resetting existing tables.

4. Copy `config.properties.example` to `config.properties`.
5. Enter your local database username and password in `config.properties`.
6. Run `org.example.Main` with the project directory as the working directory.

The real `config.properties` is ignored by Git. Do not commit passwords.

## Milestone 2 commands

```text
new-class <course> <term> <section> "<description>"
list-classes
select-class <course> [term] [section]
show-class
add-category <name> <weight>
add-assignment <name> <category> <points> "<description>"
add-student <username> <student-id> <last> <first>
add-student <username>
help
quit
exit
```

Use double quotation marks around arguments containing spaces.

Select a class before adding categories, assignments, or students. Creating a class does not automatically select it.

Course-only selection finds the newest term and selects a class only when that term has one section. Multiple matching sections are listed for the user to choose.

## Design choices

Automatic term ordering uses `SpYY`, `SuYY`, and `FaYY` for Spring, Summer, and Fall in 2000–2099. It compares the year before the season. Other term formats require explicit selection.

Student names are stored as `Last, First` in the existing `name` column. A student record is shared across classes.

Student creation or name updates and enrollment run in one transaction. Failed commands roll back their changes. All database queries and updates use `PreparedStatement`.

The selected class ID is temporary session state. Stored records remain in MySQL after the program exits.

## Current limitations

Grade entry, student reports, weighted grade calculations, and the remaining display commands are not implemented yet.

Creating a class currently allows it to have no categories until `add-category` is used. The requirement that every class have at least one category still needs to be reconciled with this setup workflow.

Testing so far used MySQL 8.0.46. Verification on the assignment’s supported MySQL 8.4 or 9.7 environment remains outstanding.

## AI assistance

I used ChatGPT for installation troubleshooting, concept explanations, code drafting and debugging, and documentation. I ran the command tests locally and reviewed the reported results.