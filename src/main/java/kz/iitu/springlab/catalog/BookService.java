package kz.iitu.springlab.catalog;

import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class BookService {

    private final BookRepository repository;

    public BookService(BookRepository repository) {
        this.repository = repository;
    }

    /** The whole catalogue, or only the books whose author contains the filter. */
    public List<Book> findAll(String author) {
        if (author == null || author.isBlank()) {
            return repository.findAll(Sort.by("id"));
        }
        return repository.findByAuthorContainingIgnoreCaseOrderByIdAsc(author.trim());
    }

    public Book byId(long id) {
        return repository.findById(id)
                .orElseThrow(() -> new BookNotFoundException(id));
    }

    public List<Book> availableBooksBy(String author) {
        return repository.findByAuthorIgnoreCaseAndAvailableTrueOrderByTitleAsc(author.trim());
    }

    // Variant 1 of lab 5: search by part of the title, case-insensitive
    public List<Book> searchByTitle(String fragment) {
        return repository.findByTitleContainingIgnoreCaseOrderByIdAsc(fragment.trim());
    }

    // Lab 10, task 3.2: the rule travels with the method. Both BookPageController (/books)
    // and BookRestController (/api/books) reach these methods; whichever URL rule lets a
    // request through, a USER is still refused here.
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public Book create(BookRequest request) {
        return repository.save(new Book(request.title().trim(), request.author().trim(), request.year()));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public Book update(long id, BookRequest request) {
        Book book = byId(id);
        book.update(request.title().trim(), request.author().trim(), request.year());
        return repository.save(book);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void delete(long id) {
        repository.delete(byId(id));
    }

    /**
     * Lab 12, variant 1: archiving marks the book unavailable. Archiving a book that is
     * already archived is the branch that is easy to forget: it is rejected and nothing is saved.
     */
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public Book archive(long id) {
        Book book = byId(id);
        if (!book.isAvailable()) {
            throw new BookAlreadyArchivedException(id);
        }
        book.markArchived();
        return repository.save(book);
    }
}
