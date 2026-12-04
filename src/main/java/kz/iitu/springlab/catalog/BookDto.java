package kz.iitu.springlab.catalog;

/**
 * Lab 13, task 1: what the cache stores and what /api/books returns. An immutable record,
 * never the JPA entity: a cached entity would be detached, shared between requests and could
 * throw LazyInitializationException on a cache hit. (Lab 12 called this record BookResponse.)
 */
public record BookDto(Long id, String title, String author, int year, boolean available) {

    public static BookDto from(Book book) {
        return new BookDto(book.getId(), book.getTitle(), book.getAuthor(),
                book.getYear(), book.isAvailable());
    }
}
