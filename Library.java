import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Clock;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/** Catalog and loan rules. Storage is a UTF-8 properties file, never Java deserialization. */
public class Library {
    private final List<Book> books = new ArrayList<>();
    private final Clock clock;
    public Library() { this(Clock.systemDefaultZone()); }
    Library(Clock clock) { this.clock = clock; }
    LocalDate today() { return LocalDate.now(clock); }

    public Book add(String title, String author, String genre, int pages) {
        int id = books.stream().mapToInt(b -> b.id).max().orElse(0) + 1;
        Book book = new Book(id, title, author, genre, pages);
        books.add(book);
        return book;
    }

    public List<Book> catalog() { return Collections.unmodifiableList(books); }
    public Book find(int id) {
        return books.stream().filter(b -> b.id == id).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No book with ID " + id + "."));
    }

    public List<Book> search(String query) {
        String term = Book.required(query).toLowerCase(Locale.ROOT);
        return books.stream().filter(b -> (b.title + " " + b.author + " " + b.genre)
                .toLowerCase(Locale.ROOT).contains(term)).collect(Collectors.toList());
    }

    public void borrow(int id, String member) {
        Book book = find(id);
        member = Book.required(member);
        if (!book.isAvailable()) throw new IllegalArgumentException("This copy is already borrowed.");
        if (loans(member).size() >= 3) throw new IllegalArgumentException("A member may hold at most 3 books.");
        book.member = member;
        book.due = today().plusDays(14);
        book.timesBorrowed++;
    }

    public void returnBook(int id, String member) {
        Book book = find(id);
        if (book.isAvailable()) throw new IllegalArgumentException("This copy is already available.");
        if (!book.member.equalsIgnoreCase(Book.required(member)))
            throw new IllegalArgumentException("This loan belongs to another member.");
        book.member = "";
        book.due = null;
    }

    public List<Book> loans(String member) {
        String name = Book.required(member);
        return books.stream().filter(b -> !b.isAvailable() && b.member.equalsIgnoreCase(name))
                .sorted(Comparator.comparing(b -> b.due)).collect(Collectors.toList());
    }

    public List<Book> overdue() {
        return books.stream().filter(b -> !b.isAvailable() && b.due.isBefore(today()))
                .sorted(Comparator.comparing(b -> b.due)).collect(Collectors.toList());
    }

    /** Reading Compass: available genre matches fitting a daily reading budget. */
    public List<Book> recommend(String genre, int minutesPerDay, int days) {
        String preference = Book.required(genre);
        if (minutesPerDay < 1 || days < 1) throw new IllegalArgumentException("Minutes and days must be positive.");
        long budget = (long) minutesPerDay * days; // transparent estimate: one page per minute
        return books.stream().filter(b -> b.isAvailable() && b.pages <= budget
                && (preference.equalsIgnoreCase("any") || b.genre.equalsIgnoreCase(preference)))
                .sorted(Comparator.comparingInt((Book b) -> b.timesBorrowed).reversed()
                        .thenComparingInt(b -> b.pages).thenComparingInt(b -> b.id))
                .limit(3).collect(Collectors.toList());
    }

    public String dashboard() {
        long available = books.stream().filter(Book::isAvailable).count();
        int checkouts = books.stream().mapToInt(b -> b.timesBorrowed).sum();
        return "Catalog: " + books.size() + " | Available: " + available + " | On loan: "
                + (books.size() - available) + " | Overdue: " + overdue().size()
                + " | Lifetime checkouts: " + checkouts;
    }

    public static Library load(Path path) throws IOException {
        Library library = new Library();
        if (!Files.exists(path)) {
            library.add("Verity", "Colleen Hoover", "Thriller", 336);
            library.add("The Secret", "Rhonda Byrne", "Self-help", 198);
            library.add("Grit", "Angela Duckworth", "Psychology", 352);
            library.add("The Time Machine", "H. G. Wells", "Science fiction", 118);
            library.add("A Christmas Carol", "Charles Dickens", "Classic", 104);
            return library;
        }
        Properties data = new Properties();
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) { data.load(reader); }
        try {
            if (!"1".equals(data.getProperty("version"))) throw new IllegalArgumentException("Unsupported format.");
            int count = Integer.parseInt(data.getProperty("count"));
            if (count < 0) throw new IllegalArgumentException("Invalid catalog size.");
            Set<Integer> ids = new HashSet<>();
            for (int i = 0; i < count; i++) {
                String key = "book." + i + ".";
                Book b = new Book(Integer.parseInt(data.getProperty(key + "id")),
                        data.getProperty(key + "title"), data.getProperty(key + "author"),
                        data.getProperty(key + "genre"), Integer.parseInt(data.getProperty(key + "pages")));
                if (!ids.add(b.id)) throw new IllegalArgumentException("Duplicate book ID.");
                b.timesBorrowed = Integer.parseInt(data.getProperty(key + "checkouts"));
                if (b.timesBorrowed < 0) throw new IllegalArgumentException("Invalid checkout count.");
                b.member = data.getProperty(key + "member", "");
                String due = data.getProperty(key + "due", "");
                b.due = due.isEmpty() ? null : LocalDate.parse(due);
                if (b.member.trim().isEmpty() != (b.due == null))
                    throw new IllegalArgumentException("Incomplete loan record.");
                library.books.add(b);
            }
        } catch (RuntimeException ex) {
            throw new IOException("Invalid library data; the original file has been preserved.", ex);
        }
        return library;
    }

    public void save(Path path) throws IOException {
        Properties data = new Properties();
        data.setProperty("version", "1");
        data.setProperty("count", Integer.toString(books.size()));
        for (int i = 0; i < books.size(); i++) {
            Book b = books.get(i);
            String key = "book." + i + ".";
            data.setProperty(key + "id", Integer.toString(b.id));
            data.setProperty(key + "title", b.title);
            data.setProperty(key + "author", b.author);
            data.setProperty(key + "genre", b.genre);
            data.setProperty(key + "pages", Integer.toString(b.pages));
            data.setProperty(key + "checkouts", Integer.toString(b.timesBorrowed));
            data.setProperty(key + "member", b.member);
            data.setProperty(key + "due", b.due == null ? "" : b.due.toString());
        }
        Path absolute = path.toAbsolutePath();
        Files.createDirectories(absolute.getParent());
        Path temp = Files.createTempFile(absolute.getParent(), "library-", ".tmp");
        try {
            try (Writer writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                data.store(writer, "Reading Compass library - format 1");
            }
            try { Files.move(temp, absolute, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }
            catch (AtomicMoveNotSupportedException ex) {
                Files.move(temp, absolute, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally { Files.deleteIfExists(temp); }
    }
}
