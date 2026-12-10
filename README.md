# CS 510 Gradebook Manager

A Java command-shell application developed in IntelliJ IDEA with Maven. It manages classes, assignments, students, and grades in MySQL.

## Build and run

Requirements: JDK 21, Maven, and MySQL 8.0.18 or newer. The performance experiment used MySQL 8.0.46. Run these commands from the project folder containing `pom.xml`.

Open the project in IntelliJ IDEA or enter its folder from the terminal:

```bash
cd gradebook-manager/
```

On a fresh MySQL instance, create the database and restore the sample data:

```bash
mysql -h 127.0.0.1 -u root -p < schema.sql
mysql -h 127.0.0.1 -u root -p gradebook < dump.sql
cp config.properties.example config.properties
```

A full dump can replace existing tables. Use a fresh instance for the restore check. Replace `root` if you use another MySQL account.

Edit the local `config.properties` file:

```properties
db.url=jdbc:mysql://127.0.0.1:3306/gradebook
db.user=YOUR_MYSQL_USER
db.password=YOUR_MYSQL_PASSWORD
```

Build once, then start the application using Maven:

```bash
mvn clean compile
mvn -q exec:java
```

For later runs, use `mvn -q exec:java`. If Maven asks for the main class, run `mvn -q exec:java -Dexec.mainClass=org.example.Main`. The working directory must contain `pom.xml` and `config.properties`.

At the `gradebook>` prompt, use `help` to list commands, `list-classes` to find a class, and `select-class <course> <term> <section>` to select it. Use `gradebook` for the class report or `student-grades <username>` for one student. Enter `quit` to exit. Put arguments containing spaces inside double quotes.

## Files

| File | Purpose |
| --- | --- |
| `model.pdf` | ER/EER diagram, relational schema diagram, and design notes |
| `schema.sql` | Database DDL, constraints, and indexes |
| `dump.sql` | Database dump with sample data |
| `src/` and `pom.xml` | Java source and Maven build configuration |
| `config.properties.example` | Configuration template without real credentials |

Keep the real `config.properties`, compiled classes, `target/`, and IDE folders out of the submission.

## Demonstration recording

I recorded the live demonstration using Kazam. My computer has a microphone problem, so the recording may have missing or unclear audio. The on-screen demonstration was completed, but the audio may not capture the spoken explanation.

## Challenges and lessons learned

- I started with only a few sample classes, which made it harder to test different situations and debug problems, even with AI explanations.
- Matching SQL placeholders to Java parameters caused errors early on. I learned to check the query and its parameter bindings together.
- Ungraded work, recorded zeroes, and empty categories needed separate tests because they affect the two grade figures differently.
- Index timings varied on the small dataset. I learned to inspect access paths and distinguish rows processed from disk pages read.

Next time, I would prepare varied sample data earlier, test one command at a time, and keep a short list of expected results. I would also check the microphone with a short recording before recording the full demonstration.

## Performance and indexing analysis

### Setup and measurements

I tested the application's `gradebook` query with `EXPLAIN ANALYZE` in MySQL 8.0.46. In Workbench, I replaced the JDBC parameter with `class_id = 5`. The selected class had two students, four assignments, and four categories, including one empty category. The database contained six enrollment rows and five assignments overall.

I created a fresh copy named `gradebook_index_rerun` with `CREATE TABLE ... LIKE` and copied the rows with `INSERT INTO ... SELECT`. This retained columns and indexes but omitted foreign-key definitions [2]. All index changes were confined to this copy. For the removal test, I dropped every stored secondary index, including unique indexes, and kept the primary keys. I verified that the secondary-index inventory returned no rows.

The query and sample rows stayed the same. I refreshed table statistics with `ANALYZE TABLE` after changing the indexes. The table below uses the original indexed observation and the final three unindexed runs. The earlier preliminary unindexed run is excluded.

| Configuration | Top operator's completion time |
| --- | ---: |
| Original indexes, one recorded run | 1.000 ms |
| Without secondary indexes, run 1 | 0.760 ms |
| Without secondary indexes, run 2 | 1.190 ms |
| Without secondary indexes, run 3 | 0.736 ms |
| Median of the three unindexed runs | **0.760 ms** |

All runs returned two student rows. The unindexed median was below the single indexed observation, but one unindexed run was slower. This small sample and uneven number of observations do not establish that removing indexes improves performance. Cache state was not controlled. I use the plans to explain the access-path changes rather than treating elapsed time as a count of disk reads.

### Access paths with indexes

MySQL used `fk_enrollment_class` to find the two enrollments for class 5. The lookup was covering: the index supplied the enrollment columns needed by that step. MySQL then used the STUDENT primary key to retrieve each student. These enrollment and student operations appeared in both the outer query and the category calculation.

For CATEGORY, the plan scanned five rows, filtered them to the four categories in the selected class, and used a hash join. ASSIGNMENT used `fk_assignment_category` to match both class and category. It returned an average of one assignment row per loop over eight loops. This was an index lookup, but the plan did not label it covering.

GRADES used its primary key, `(student_id, assignment_id)`, followed by a check that `class_id` matched. It performed ten lookup loops and returned an average of 0.3 rows per loop. The joins included eight student-assignment pairs and two placeholder rows for the empty category. Three grade rows matched, including a recorded zero. A zero still represents an attempted assignment.

MySQL materialized `category_totals`, storing an intermediate result of eight rows. It created `<auto_key0>` to look up those rows by student ID. The outer aggregation produced two student rows and sorted them by name and username. A temporary-table operation alone does not show whether that table was written to disk.

### Access paths without secondary indexes

ENROLLMENT changed to a full scan of its primary index, followed by the class filter. Each occurrence scanned six entries and retained two. Across the two occurrences, twelve entries were examined before filtering, compared with four matching entries returned across the two indexed lookups.

ASSIGNMENT changed to one scan of all five rows, feeding a hash join on class and category. It did not scan the assignment table again for every student-assignment pair. CATEGORY used its primary key to retrieve the four categories for class 5. STUDENT and GRADES also retained primary-key lookups.

The grade step still performed ten lookup loops, and `category_totals` still contained eight rows. The temporary `<auto_key0>` remained because MySQL created it during execution. Removing stored secondary indexes does not prevent temporary indexes from being used.

### Unit 7 I/O cost

The Unit 7 model separates B+tree descent, movement between leaf pages, and fetching a full row. Moving within a leaf page already read does not require another page read [1]. Therefore, scanning six entries does not mean reading six disk pages.

Let `B_E` be the number of pages needed to scan ENROLLMENT. A full scan visits roughly `B_E` pages. A class-index lookup instead pays for the tree descent and the leaf pages containing matching enrollments. Because that lookup is covering, it avoids separate row fetches. When one class represents a small fraction of the database, this can avoid reading many unrelated enrollment pages.

For assignments, a noncovering secondary-index lookup can require fetching the full row to obtain its point value. A covering index avoids that extra fetch. The alternative observed here scans the assignment pages once and builds a hash structure. This can be competitive for a small table, because repeated tree traversals and row fetches also cost work.

These are model-based costs. The plans report rows, loops, and timings, not physical page-read counts. Repeated lookups can reuse pages in the buffer pool. The two enrollment scans may also reuse cached pages. I cannot convert their row counts directly into physical I/O or infer cold-cache behavior from these timings.

### At 500 students and 40 assignments

The following argument extrapolates from the sample plans. A class with 500 students and 40 assignments has 20,000 student-assignment pairs before category aggregation. If the grade join retained its nested-loop strategy, it would perform about 20,000 grade lookup attempts, plus any placeholder work for empty categories. That does not imply 20,000 disk reads. Materialization, aggregation, and sorting would also handle more data.

The overall database size matters. Finding 500 enrollments among 50,000 is more selective than finding 500 among 500. As other classes grow, the class index can avoid more unrelated pages. Depending on the estimates, data distribution, and memory available, MySQL could retain indexed nested loops or choose scans and hash joins. The sample plan does not guarantee the same plan at scale.

With the existing key-supporting indexes in place, the first additional index I would choose is ASSIGNMENT `(class_id, category_name, point_value)`. It matches the class/category join and supplies point values directly. InnoDB secondary indexes also carry the primary-key value, supplying the assignment ID needed for the grade join [3]. This makes it a covering candidate for this query. It would add storage and maintenance work when assignments change. Its benefit should be measured at representative scale; it does not remove the cost of grade lookups, aggregation, or sorting.

### Execution-plan output

The following full plans were transcribed from the rerun screenshots. The unindexed plan is the 0.760 ms run, which is the median of the three selected runs.

<details>
<summary>Original indexes: 1.000 ms</summary>

```text
-> Sort: en.`name`, en.username  (actual time=1..1 rows=2 loops=1)
    -> Table scan on <temporary>  (actual time=0.946..0.947 rows=2 loops=1)
        -> Aggregate using temporary table  (actual time=0.943..0.943 rows=2 loops=1)
            -> Nested loop left join  (cost=2.15 rows=0) (actual time=0.758..0.797 rows=8 loops=1)
                -> Nested loop inner join  (cost=1.15 rows=2) (actual time=0.0662..0.0862 rows=2 loops=1)
                    -> Covering index lookup on e using fk_enrollment_class (class_id=5)  (cost=0.453 rows=2) (actual time=0.0388..0.0443 rows=2 loops=1)
                    -> Single-row index lookup on s using PRIMARY (student_id=e.student_id)  (cost=0.3 rows=1) (actual time=0.0188..0.019 rows=1 loops=2)
                -> Index lookup on ct using <auto_key0> (student_id=e.student_id)  (cost=0.3..0.6 rows=2) (actual time=0.344..0.349 rows=4 loops=2)
                    -> Materialize CTE category_totals  (cost=0..0 rows=0) (actual time=0.679..0.679 rows=8 loops=1)
                        -> Table scan on <temporary>  (actual time=0.61..0.616 rows=8 loops=1)
                            -> Aggregate using temporary table  (actual time=0.606..0.606 rows=8 loops=1)
                                -> Nested loop left join  (cost=10.4 rows=12.5) (actual time=0.191..0.426 rows=10 loops=1)
                                    -> Nested loop left join  (cost=6 rows=12.5) (actual time=0.175..0.331 rows=10 loops=1)
                                        -> Left hash join (no condition)  (cost=1.63 rows=10) (actual time=0.145..0.17 rows=8 loops=1)
                                            -> Nested loop inner join  (cost=1.15 rows=2) (actual time=0.0314..0.0469 rows=2 loops=1)
                                                -> Covering index lookup on e using fk_enrollment_class (class_id=5)  (cost=0.453 rows=2) (actual time=0.0175..0.0219 rows=2 loops=1)
                                                -> Single-row covering index lookup on s using PRIMARY (student_id=e.student_id)  (cost=0.3 rows=1) (actual time=0.0107..0.0108 rows=1 loops=2)
                                            -> Hash
                                                -> Filter: (c.class_id = 5)  (cost=0.375 rows=5) (actual time=0.0412..0.0503 rows=4 loops=1)
                                                    -> Table scan on c  (cost=0.375 rows=5) (actual time=0.034..0.0445 rows=5 loops=1)
                                        -> Index lookup on a using fk_assignment_category (class_id=c.class_id, category_name=c.`name`)  (cost=0.325 rows=1.25) (actual time=0.0166..0.0191 rows=1 loops=8)
                                    -> Filter: (g.class_id = a.class_id)  (cost=0.258 rows=1) (actual time=0.00836..0.00851 rows=0.3 loops=10)
                                        -> Single-row index lookup on g using PRIMARY (student_id=e.student_id, assignment_id=a.assignment_id)  (cost=0.258 rows=1) (actual time=0.00765..0.00771 rows=0.3 loops=10)
```

</details>

<details>
<summary>Without secondary indexes: 0.760 ms</summary>

```text
-> Sort: en.`name`, en.username  (actual time=0.759..0.76 rows=2 loops=1)
    -> Table scan on <temporary>  (actual time=0.728..0.729 rows=2 loops=1)
        -> Aggregate using temporary table  (actual time=0.726..0.726 rows=2 loops=1)
            -> Nested loop left join  (cost=1.7 rows=0) (actual time=0.569..0.608 rows=8 loops=1)
                -> Nested loop inner join  (cost=1.2 rows=1) (actual time=0.0888..0.11 rows=2 loops=1)
                    -> Filter: (e.class_id = 5)  (cost=0.85 rows=1) (actual time=0.0575..0.0656 rows=2 loops=1)
                        -> Covering index scan on e using PRIMARY  (cost=0.85 rows=6) (actual time=0.0497..0.059 rows=6 loops=1)
                    -> Single-row index lookup on s using PRIMARY (student_id=e.student_id)  (cost=0.35 rows=1) (actual time=0.02..0.0201 rows=1 loops=2)
                -> Index lookup on ct using <auto_key0> (student_id=e.student_id)  (cost=0.35..0.7 rows=2) (actual time=0.238..0.243 rows=4 loops=2)
                    -> Materialize CTE category_totals  (cost=0..0 rows=0) (actual time=0.467..0.467 rows=8 loops=1)
                        -> Table scan on <temporary>  (actual time=0.407..0.413 rows=8 loops=1)
                            -> Aggregate using temporary table  (actual time=0.404..0.404 rows=8 loops=1)
                                -> Nested loop left join  (cost=4.3 rows=12.5) (actual time=0.15..0.292 rows=10 loops=1)
                                    -> Left hash join (a.category_name = c.`name`), (a.class_id = c.class_id)  (cost=1.8 rows=12.5) (actual time=0.142..0.206 rows=10 loops=1)
                                        -> Nested loop left join  (cost=1.95 rows=2.5) (actual time=0.0471..0.0894 rows=8 loops=1)
                                            -> Nested loop inner join  (cost=1.2 rows=1) (actual time=0.0284..0.0462 rows=2 loops=1)
                                                -> Filter: (e.class_id = 5)  (cost=0.85 rows=1) (actual time=0.0151..0.0221 rows=2 loops=1)
                                                    -> Covering index scan on e using PRIMARY  (cost=0.85 rows=6) (actual time=0.0122..0.0182 rows=6 loops=1)
                                                -> Single-row covering index lookup on s using PRIMARY (student_id=e.student_id)  (cost=0.35 rows=1) (actual time=0.0103..0.0105 rows=1 loops=2)
                                            -> Index lookup on c using PRIMARY (class_id=5)  (cost=0.75 rows=2.5) (actual time=0.0129..0.0192 rows=4 loops=2)
                                        -> Hash
                                            -> Table scan on a  (cost=0.3 rows=5) (actual time=0.0214..0.0322 rows=5 loops=1)
                                    -> Filter: (g.class_id = a.class_id)  (cost=0.108 rows=1) (actual time=0.0077..0.00783 rows=0.3 loops=10)
                                        -> Single-row index lookup on g using PRIMARY (student_id=e.student_id, assignment_id=a.assignment_id)  (cost=0.108 rows=1) (actual time=0.00715..0.00721 rows=0.3 loops=10)
```

</details>

### References

1. Cutchin, S. (n.d.). *From SELECT to B+tree steps: How a query becomes a plan* [Unit 7 lecture slides]. https://stevencutchin.github.io/courses/cs410/lectures/select-to-bplus-tree.html
2. Oracle. (n.d.). *CREATE TABLE ... LIKE statement*. MySQL 8.0 Reference Manual. https://dev.mysql.com/doc/refman/8.0/en/create-table-like.html
3. Oracle. (n.d.). *Clustered and secondary indexes*. MySQL 8.0 Reference Manual. https://dev.mysql.com/doc/refman/8.0/en/innodb-index-types.html

## AI-use statement

I used OpenAI ChatGPT throughout the project to explain concepts and help debug problems. I shared the class AI policy this way it does not doe the work for me and asked for guided explanations and questions to support my understanding. 
