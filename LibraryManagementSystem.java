import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;

public class LibraryManagementSystem {
    private static String input(Scanner scanner, String prompt) {
        System.out.print(prompt);
        if (!scanner.hasNextLine()) throw new EndOfInput();
        return scanner.nextLine().trim();
    }
    private static int number(Scanner scanner, String prompt) {
        try { return Integer.parseInt(input(scanner, prompt)); }
        catch (NumberFormatException ex) { throw new IllegalArgumentException("Please enter a whole number."); }
    }
    private static void show(List<Book> books) {
        if (books.isEmpty()) System.out.println("No matching books.");
        for (Book book : books) System.out.println(book.describe());
    }
    private static void help() {
        System.out.println("catalog | search | add | borrow | return | loans | overdue | compass | dashboard | help | exit");
    }
    public static void main(String[] args) {
        Path path = Paths.get(args.length == 0 ? "data/library.properties" : args[0]);
        try {
            run(path);
        } catch (IOException ex) {
            System.err.println("Storage error: " + ex.getMessage());
            System.err.println("Stopped to protect saved data. Check the file and directory permissions.");
            System.exit(1);
        }
    }
    private static void run(Path path) throws IOException {
        Library library = Library.load(path);
        System.out.println("\n=== READING COMPASS | Your next chapter starts here ===");
        System.out.println(library.dashboard());
        help();
        try (Scanner scanner = new Scanner(System.in)) {
            while (true) {
                try {
                    String action = input(scanner, "\ncompass> ").toLowerCase(Locale.ROOT);
                    boolean changed = false;
                    switch (action) {
                        case "exit": System.out.println("Happy reading!"); return;
                        case "help": help(); break;
                        case "catalog": show(library.catalog()); break;
                        case "dashboard": System.out.println(library.dashboard()); break;
                        case "search": show(library.search(input(scanner, "Title, author, or genre: "))); break;
                        case "add": {
                            String title = input(scanner, "Title: ");
                            String author = input(scanner, "Author: ");
                            String genre = input(scanner, "Genre: ");
                            int pages = number(scanner, "Pages: ");
                            Book book = library.add(title, author, genre, pages);
                            System.out.println("Added " + book.describe());
                            changed = true;
                            break;
                        }
                        case "borrow": {
                            int id = number(scanner, "Book ID: ");
                            library.borrow(id, input(scanner, "Member name: "));
                            System.out.println("Borrowed. Due: " + library.find(id).due);
                            changed = true;
                            break;
                        }
                        case "return": {
                            int id = number(scanner, "Book ID: ");
                            library.returnBook(id, input(scanner, "Member name: "));
                            System.out.println("Returned successfully.");
                            changed = true;
                            break;
                        }
                        case "loans": show(library.loans(input(scanner, "Member name: "))); break;
                        case "overdue":
                            for (Book book : library.overdue())
                                System.out.println(book.describe() + " | Member: " + book.member);
                            if (library.overdue().isEmpty()) System.out.println("No overdue loans. All caught up!");
                            break;
                        case "compass": {
                            String genre = input(scanner, "Preferred genre (or 'any'): ");
                            int minutes = number(scanner, "Reading minutes per day: ");
                            int days = number(scanner, "Number of days: ");
                            System.out.println("Reading Compass estimates 1 page per minute; your pace may vary.");
                            List<Book> picks = library.recommend(genre, minutes, days);
                            show(picks);
                            for (Book book : picks)
                                System.out.println("#" + book.id + ": about " + ((book.pages + (long) minutes - 1) / minutes)
                                        + " days at your pace; " + book.timesBorrowed + " previous checkouts.");
                            break;
                        }
                        default: System.out.println("Unknown command. Type 'help' for options.");
                    }
                    if (changed) {
                        library.save(path);
                        System.out.println("Saved.");
                    }
                } catch (IllegalArgumentException ex) {
                    System.out.println(ex.getMessage());
                } catch (EndOfInput ex) {
                    System.out.println("\nHappy reading!");
                    return;
                }
            }
        }
    }
    private static class EndOfInput extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }
}
