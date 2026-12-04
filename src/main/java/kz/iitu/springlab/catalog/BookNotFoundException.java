package kz.iitu.springlab.catalog;

/** Thrown when a book id does not exist; the REST layer turns it into 404 with a problem detail. */
public class BookNotFoundException extends RuntimeException {

    public BookNotFoundException(long id) {
        super("Book " + id + " was not found");
    }
}
