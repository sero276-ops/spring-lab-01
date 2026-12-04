package kz.iitu.springlab.catalog;

import org.springframework.cache.annotation.CacheConfig;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
@CacheConfig(cacheNames = "books")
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

    /**
     * Lab 13, task 1 (variant 1): the cached read. The first call for an id runs the select and
     * puts the DTO into the Caffeine cache "books" under the key = id; the next calls for the
     * same id are answered from the cache without touching the database. A missing book throws
     * BookNotFoundException, and an exception is never cached.
     */
    @Cacheable(key = "#id", unless = "#result == null")
    public BookDto byId(long id) {
        return BookDto.from(entity(id));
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
    // Lab 13: a new book gets a new id, so no cached entry can be stale — create does not evict.
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public Book create(BookRequest request) {
        return repository.save(new Book(request.title().trim(), request.author().trim(), request.year()));
    }

    /** Lab 13: every write path evicts the entry of the book it changed. */
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    @CacheEvict(key = "#id")
    public Book update(long id, BookRequest request) {
        Book book = entity(id);
        book.update(request.title().trim(), request.author().trim(), request.year());
        return repository.save(book);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    @CacheEvict(key = "#id")
    public void delete(long id) {
        repository.delete(entity(id));
    }

    /**
     * Lab 12, variant 1: archiving marks the book unavailable. Archiving a book that is
     * already archived is the branch that is easy to forget: it is rejected and nothing is saved.
     * Lab 13: archiving changes "available", so it is a write path and evicts too.
     */
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    @CacheEvict(key = "#id")
    public Book archive(long id) {
        Book book = entity(id);
        if (!book.isAvailable()) {
            throw new BookAlreadyArchivedException(id);
        }
        book.markArchived();
        return repository.save(book);
    }

    /** The entity itself, for the write paths; it never leaves the service and is never cached. */
    private Book entity(long id) {
        return repository.findById(id)
                .orElseThrow(() -> new BookNotFoundException(id));
    }
}
