package kz.iitu.springlab.catalog;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;


@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class BookRepositoryTest {

    @Autowired
    BookRepository repository;

    @Autowired
    TestEntityManager em;

    @Test
    void findsTheAvailableBooksOfThatAuthorSortedByTitle() {
        em.persist(new Book("Dune", "Frank Herbert", 1965));
        em.persist(new Book("Children of Dune", "Frank Herbert", 1976));
        em.flush();
        em.clear(); // force the query to hit the database, not the persistence context

        List<Book> found = repository.findByAuthorIgnoreCaseAndAvailableTrueOrderByTitleAsc("frank herbert");

        assertThat(found)
                .extracting(Book::getTitle)
                .containsExactly("Children of Dune", "Dune");
    }

    @Test
    void excludesArchivedBooksAndBooksOfOtherAuthors() {
        em.persist(new Book("Dune", "Frank Herbert", 1965));
        em.persist(new Book("Dune Messiah", "Frank Herbert", 1969, false));            // archived
        em.persist(new Book("The Left Hand of Darkness", "Ursula K. Le Guin", 1969)); // other author
        em.flush();
        em.clear();

        List<Book> found = repository.findByAuthorIgnoreCaseAndAvailableTrueOrderByTitleAsc("Frank Herbert");

        assertThat(found)
                .extracting(Book::getTitle)
                .containsExactly("Dune")
                .doesNotContain("Dune Messiah", "The Left Hand of Darkness");
    }
}
