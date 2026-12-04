package kz.iitu.springlab.web;

import kz.iitu.springlab.catalog.Book;

/** The JSON contract of /api/books: the entity itself never leaves the service layer. */
public record BookResponse(Long id, String title, String author, int year, boolean available) {

    static BookResponse from(Book book) {
        return new BookResponse(book.getId(), book.getTitle(), book.getAuthor(),
                book.getYear(), book.isAvailable());
    }
}
