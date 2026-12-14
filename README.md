# Reading Compass

A Java console application for managing a small library and helping readers choose their next book. Built with core Java and no external dependencies, the project combines catalog management, borrowing and returns, persistent storage, and recommendations based on a reader's available time.

The application starts with a hard-coded sample catalog when no saved data file exists. Books added and loan changes made through the console are saved locally, so the catalog can grow beyond the starter data.

## Features

- **Browse and search:** list every book or search by title, author, or genre using case-insensitive substring matching.
- **Add books:** record a title, author, genre, and positive page count with an automatically assigned ID.
- **Borrow and return:** track each copy's borrower and due date, with a 14-day loan period and a maximum of three active loans per member.
- **Review loans:** list a member's loans and identify overdue books, ordered by due date.
- **Reading Compass:** suggest up to three available books that fit a preferred genre and reading-time budget.
- **Dashboard:** display catalog size, available copies, active loans, overdue loans, and lifetime checkout count.
- **Persistent storage:** save catalog details, current loans, and checkout counts in a UTF-8 Java properties file.
- **Validation:** reject blank fields, invalid numbers, unavailable copies, and returns by a different member.

## Requirements

- Java Development Kit (JDK) 8 or newer, with both `java` and `javac` on your PATH.
- A terminal such as PowerShell, Command Prompt, Bash, or your IDE's terminal.
- Git if you want to clone the repository.

No Maven, Gradle, database server, or third-party libraries are required.

## Getting started

```sh
git clone https://github.com/SNEHANGSHU2510/reading-compass.git
cd reading-compass
mkdir out
javac -d out Book.java Library.java LibraryManagementSystem.java LibraryTest.java
java -cp out LibraryManagementSystem
```

Create `out` only if it does not already exist. Run these commands from the project root. To confirm Java is configured, run `java -version` and `javac -version`.

The application opens with a dashboard and the available commands:

```text
=== READING COMPASS | Your next chapter starts here ===
Catalog: 5 | Available: 5 | On loan: 0 | Overdue: 0 | Lifetime checkouts: 0
catalog | search | add | borrow | return | loans | overdue | compass | dashboard | help | exit

compass>
```

## Console commands

Type a command and press Enter, then answer each prompt on its own line. Command names are case-insensitive.

| Command | Prompts | Behavior |
| --- | --- | --- |
| `catalog` | None | Show all catalog copies and their availability. |
| `search` | Title, author, or genre | Find books containing the search text. |
| `add` | Title, author, genre, pages | Add a copy and save the catalog. |
| `borrow` | Book ID, member name | Check out an available copy and save the loan. |
| `return` | Book ID, member name | Return a copy borrowed by that member and save. |
| `loans` | Member name | Show that member's current loans. |
| `overdue` | None | Show loans whose due dates are before today. |
| `compass` | Genre or `any`, minutes per day, days | Suggest available books within the reading budget. |
| `dashboard` | None | Show catalog and loan totals. |
| `help` | None | Display the command list. |
| `exit` | None | Close the application. |

For example, enter `borrow`, then `1`, then `Alice` to borrow the first starter book. Enter `loans` followed by `Alice` to review the loan. Enter `return`, `1`, and `Alice` to return it. Successful changes print `Saved.`.

Member names are trimmed and compared without case sensitivity: `Alice` and `alice` share the same loan allowance. A book due today is not overdue; it becomes overdue on the next calendar day. Dates use the machine's local timezone.

## How recommendations work

Reading Compass uses a transparent estimate of **one page per minute**:

```text
Maximum pages = reading minutes per day × number of days
```

It keeps available books within that budget whose genre exactly matches the requested genre, ignoring case. Use `any` to include every genre. Results are sorted by:

1. Highest lifetime checkout count.
2. Fewest pages when checkout counts match.
3. Lowest book ID when both values match.

The first three matches are shown with estimated reading days. For example, `Classic`, `20`, and `7` gives a 140-page budget and includes *A Christmas Carol* from the starter catalog when available. Its 104 pages take approximately six days at that pace. This is a rule-based estimate; actual reading speed varies.

## Starter catalog

These entries are defined in `Library.load()` and loaded only when the selected data file does not exist:

| ID | Title | Author | Genre | Pages |
| --- | --- | --- | --- | --- |
| 1 | Verity | Colleen Hoover | Thriller | 336 |
| 2 | The Secret | Rhonda Byrne | Self-help | 198 |
| 3 | Grit | Angela Duckworth | Psychology | 352 |
| 4 | The Time Machine | H. G. Wells | Science fiction | 118 |
| 5 | A Christmas Carol | Charles Dickens | Classic | 104 |

## Data storage

The default file is `data/library.properties`, relative to the directory where the application is launched. To select another file, pass its path as the first argument:

```sh
java -cp out LibraryManagementSystem "data/my-library.properties"
```

The application saves after every successful `add`, `borrow`, or `return`. Merely viewing the starter catalog and exiting does not create a data file. Existing saved data replaces the starter catalog when loaded.

The format stores a version, book count, each book's metadata, current borrower and due date, and total checkouts. Saves write a temporary file first and attempt an atomic replacement, with a regular replacement fallback when atomic moves are unsupported. Invalid or unsupported saved data stops loading instead of being overwritten.

Back up the properties file to preserve your records. To start fresh, close the application and choose a new, nonexistent file path. The default `data/` directory is excluded from Git. If you use a custom location outside that directory, keep its records out of commits as well.

## Project structure

```text
reading-compass/
├── Book.java                      # Book metadata, loan state, and field validation
├── Library.java                   # Catalog rules, recommendations, and persistence
├── LibraryManagementSystem.java   # Interactive console entry point
├── LibraryTest.java               # Dependency-free regression checks
├── .github/workflows/java.yml     # Compile, regression, and console checks
├── .gitignore                     # Excludes build output and local records
└── README.md
```

Compiled classes go into `out/`, which is also excluded from Git. The code demonstrates object-oriented modeling, collections, streams, exception handling, the Java time API, and file I/O.

## Testing

Compile with compiler warnings enabled and run the existing regression suite:

```sh
javac -Xlint:all -d out Book.java Library.java LibraryManagementSystem.java LibraryTest.java
java -cp out LibraryTest
```

Successful output:

```text
All Reading Compass regression checks passed.
```

The suite covers field validation, searches, due dates, borrowing limits, return ownership, recommendation filtering, overdue boundaries, persistence round trips, and preservation of invalid saved data. It uses a fixed clock for date-sensitive checks and temporary files for storage checks.

The included GitHub Actions workflow runs on pushes and pull requests using Java 8, 17, and 21. It also exercises console interactions, persistence across restarts, invalid input, and end-of-input handling.

## Current scope and possible improvements

This project is a local console application. Member names identify borrowers without accounts or authentication, and saved records are plain text. Use one application instance per data file; concurrent writes are not coordinated. There is no GUI, book editing or deletion, renewal system, reservation queue, or fine calculation.

Possible extensions include member IDs, configurable lending rules, catalog editing, a database backend, and a graphical interface. These are future ideas rather than implemented features.

## Troubleshooting

- **`java` or `javac` is not recognized:** install a JDK and add its `bin` directory to PATH, then reopen the terminal.
- **Main class cannot be found:** compile from the project root and run with `-cp out` as shown above.
- **Storage error:** check the selected path and its directory permissions. If the data is invalid, retain a backup and inspect or restore the file before restarting.
- **No recommendations:** try `any`, increase the time budget, or check whether matching books are already borrowed.
