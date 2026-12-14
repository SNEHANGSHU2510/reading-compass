import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.*;

/** Dependency-free regression suite; failures throw AssertionError. */
public class LibraryTest {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
    private static void rejects(Runnable action) {
        try { action.run(); } catch (IllegalArgumentException expected) { return; }
        throw new AssertionError("Expected validation failure");
    }
    public static void main(String[] args) throws Exception {
        Clock fixed = Clock.fixed(Instant.parse("2026-12-14T00:00:00Z"), ZoneOffset.UTC);
        Library library = new Library(fixed);
        Book first = library.add("A = Book", "Author", "Classic", 100);
        library.add("Second", "Other", "Classic", 200);
        library.add("Third", "Other", "Science", 80);
        library.add("Fourth", "Other", "Classic", 400);
        rejects(() -> library.add(" ", "Author", "Genre", 1));
        rejects(() -> library.add("Title", "Author", "Genre", 0));
        check(library.search(" AUTHOR ").size() == 1, "Trimmed author search");
        check(library.search("classic").size() == 3, "Genre search");
        rejects(() -> library.search(" "));
        library.borrow(first.id, " Alice ");
        check(first.due.equals(LocalDate.of(2026, 12, 28)), "14-day due date");
        rejects(() -> library.borrow(first.id, "Bob"));
        rejects(() -> library.returnBook(first.id, "Bob"));
        library.borrow(2, "alice");
        library.borrow(3, "ALICE");
        rejects(() -> library.borrow(4, "Alice"));
        check(library.loans("alice").size() == 3, "Case-insensitive member limit");
        check(library.recommend("any", 20, 7).isEmpty(), "Exclude loans and oversized books");
        library.returnBook(1, "alice");
        rejects(() -> library.returnBook(1, "Alice"));
        check(library.recommend("classic", 20, 7).get(0).id == 1, "Budget and genre recommendation");
        rejects(() -> library.recommend("any", 0, 1));
        library.find(2).due = library.today().minusDays(1);
        library.find(3).due = library.today();
        check(library.overdue().size() == 1, "Due today is not overdue");
        Path directory = Files.createTempDirectory("reading-compass-test-");
        Path file = directory.resolve("library.properties");
        try {
            library.save(file);
            Library restored = Library.load(file);
            check(restored.catalog().size() == 4, "Catalog round trip");
            check(restored.find(1).title.equals("A = Book"), "Escaped property round trip");
            check(restored.find(1).timesBorrowed == 1, "Persist checkout history");
            check(restored.loans("alice").size() == 2, "Persist member loans");
            check(restored.find(2).due.equals(library.find(2).due), "Persist due dates");
            restored.returnBook(2, "alice");
            restored.save(file);
            check(Library.load(file).find(2).isAvailable(), "Replace saved state");
            Files.write(file, "version=broken\n".getBytes(StandardCharsets.UTF_8));
            try { Library.load(file); throw new AssertionError("Corruption must fail"); }
            catch (IOException expected) { /* preserve original data */ }
            check(new String(Files.readAllBytes(file), StandardCharsets.UTF_8).contains("broken"), "Preserve corrupt file");
        } finally {
            Files.deleteIfExists(file);
            Files.deleteIfExists(directory);
        }
        System.out.println("All Reading Compass regression checks passed.");
    }
}
