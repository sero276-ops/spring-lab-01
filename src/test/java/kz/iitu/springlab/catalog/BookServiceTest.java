package kz.iitu.springlab.catalog;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class BookServiceTest {

    @Mock
    BookRepository repository;

    @InjectMocks
    BookService service;

    // 1. The happy path
    @Test
    void returnsTheBookThatTheRepositoryFound() {
        Book dune = new Book(1L, "Dune", "Frank Herbert", 1965, true);
        given(repository.findById(1L)).willReturn(Optional.of(dune));

        BookDto found = service.byId(1L);

        // lab 13: byId returns the DTO that is cached, never the entity
        assertThat(found).isEqualTo(new BookDto(1L, "Dune", "Frank Herbert", 1965, true));
    }

    // 2. The not-found path
    @Test
    void missingBookIsReportedAsNotFound() {
        given(repository.findById(7L)).willReturn(Optional.empty());

        assertThatThrownBy(() -> service.byId(7L))
                .isInstanceOf(BookNotFoundException.class)
                .hasMessage("Book 7 was not found");
    }

    // 3. The interaction check with an ArgumentCaptor
    @Test
    void archivingAnAvailableBookStoresItAsUnavailable() {
        given(repository.findById(1L))
                .willReturn(Optional.of(new Book(1L, "Dune", "Frank Herbert", 1965, true)));

        service.archive(1L);

        ArgumentCaptor<Book> saved = ArgumentCaptor.forClass(Book.class);
        verify(repository).save(saved.capture());
        assertThat(saved.getValue().getId()).isEqualTo(1L);
        assertThat(saved.getValue().isAvailable()).isFalse();
    }

    // 4. Variant 1: the branch that is easy to forget
    @Test
    void archivingAnAlreadyArchivedBookIsRejectedAndNothingIsSaved() {
        given(repository.findById(2L))
                .willReturn(Optional.of(new Book(2L, "Dune Messiah", "Frank Herbert", 1969, false)));

        assertThatThrownBy(() -> service.archive(2L))
                .isInstanceOf(BookAlreadyArchivedException.class)
                .hasMessage("Book 2 is already archived");
        verify(repository, never()).save(any());
    }

    // Variant 1, extra requirement: a @ParameterizedTest with at least three cases
    @ParameterizedTest(name = "[{index}] filter \"{0}\" is sent to the repository as \"{1}\"")
    @CsvSource({
            "bloch,          bloch",
            "'  Martin  ',   Martin",
            "WALLS,          WALLS"
    })
    void anAuthorFilterIsTrimmedAndSentToTheRepository(String filter, String expectedQuery) {
        Book book = new Book(1L, "Effective Java", "Joshua Bloch", 2018, true);
        given(repository.findByAuthorContainingIgnoreCaseOrderByIdAsc(expectedQuery))
                .willReturn(List.of(book));

        List<Book> found = service.findAll(filter);

        assertThat(found).containsExactly(book);
        verify(repository).findByAuthorContainingIgnoreCaseOrderByIdAsc(expectedQuery);
        verify(repository, never()).findAll(any(Sort.class));
    }

    // Lab 12, task 5: written after the JaCoCo report showed line 22 of BookService yellow
    // ("2 of 4 branches missed"): no test had ever called findAll without an author filter.
    @ParameterizedTest(name = "[{index}] filter [{0}] returns the whole catalogue sorted by id")
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void withoutAnAuthorFilterTheWholeCatalogueIsReturned(String filter) {
        List<Book> catalogue = List.of(
                new Book(1L, "Effective Java", "Joshua Bloch", 2018, true),
                new Book(2L, "Clean Code", "Robert Martin", 2008, false));
        given(repository.findAll(Sort.by("id"))).willReturn(catalogue);

        List<Book> found = service.findAll(filter);

        assertThat(found).containsExactlyElementsOf(catalogue);
        verify(repository, never()).findByAuthorContainingIgnoreCaseOrderByIdAsc(any());
    }
}
