package kz.iitu.springlab.catalog;

/**
 * Variant 1: archiving a book that is already archived is an error, not a silent no-op.
 * The REST layer turns it into 409 Conflict with a problem detail.
 */
public class BookAlreadyArchivedException extends RuntimeException {

    public BookAlreadyArchivedException(long id) {
        super("Book " + id + " is already archived");
    }
}
