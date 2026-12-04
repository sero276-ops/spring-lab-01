package kz.iitu.springlab.catalog;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** Lab 12: Spring Data JPA repository; the derived queries are tested in BookRepositoryTest. */
public interface BookRepository extends JpaRepository<Book, Long> {

    /** Case-insensitive search by part of the author's name (catalogue filter). */
    List<Book> findByAuthorContainingIgnoreCaseOrderByIdAsc(String author);

    /** Case-insensitive search by part of the title (variant 1 of lab 5). */
    List<Book> findByTitleContainingIgnoreCaseOrderByIdAsc(String fragment);

    /** The available (not archived) books of one author, sorted by title. */
    List<Book> findByAuthorIgnoreCaseAndAvailableTrueOrderByTitleAsc(String author);
}
