package kz.iitu.springlab.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Lab 12: a book is now a JPA entity in the "books" table (V6__books.sql) instead of an
 * in-memory record, so the catalogue can be tested at the data layer and against PostgreSQL.
 * "available = false" means the book is archived.
 */
@Entity
@Table(name = "books")
public class Book {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 120)
    private String author;

    // "year" is a reserved word in H2, so the column has its own name
    @Column(name = "published_year", nullable = false)
    private int year;

    @Column(nullable = false)
    private boolean available = true;

    protected Book() {
        // required by JPA
    }

    public Book(String title, String author, int year) {
        this(null, title, author, year, true);
    }

    public Book(String title, String author, int year, boolean available) {
        this(null, title, author, year, available);
    }

    /** Full constructor, also used by tests to build a book that already has an id. */
    public Book(Long id, String title, String author, int year, boolean available) {
        this.id = id;
        this.title = title;
        this.author = author;
        this.year = year;
        this.available = available;
    }

    public void update(String title, String author, int year) {
        this.title = title;
        this.author = author;
        this.year = year;
    }

    public void markArchived() {
        this.available = false;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getAuthor() {
        return author;
    }

    public int getYear() {
        return year;
    }

    public boolean isAvailable() {
        return available;
    }

    @Override
    public String toString() {
        return "Book{id=" + id + ", title=" + title + ", author=" + author
                + ", year=" + year + ", available=" + available + "}";
    }
}
