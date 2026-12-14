import java.time.LocalDate;

/** One catalog copy, including its current loan. */
public class Book {
    final int id;
    final String title;
    final String author;
    final String genre;
    final int pages;
    String member = "";
    LocalDate due;
    int timesBorrowed;

    public Book(int id, String title, String author, String genre, int pages) {
        if (id < 1 || pages < 1) throw new IllegalArgumentException("ID and pages must be positive.");
        this.id = id;
        this.title = required(title);
        this.author = required(author);
        this.genre = required(genre);
        this.pages = pages;
    }

    static String required(String value) {
        if (value == null || value.trim().isEmpty())
            throw new IllegalArgumentException("Fields cannot be blank.");
        return value.trim();
    }

    public boolean isAvailable() { return due == null; }

    public String describe() {
        return "#" + id + " | " + title + " by " + author + " | " + genre + " | " + pages
                + " pages | " + (isAvailable() ? "Available" : "Borrowed; due " + due);
    }
}
