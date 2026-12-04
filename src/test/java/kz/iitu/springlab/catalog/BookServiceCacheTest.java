package kz.iitu.springlab.catalog;

import kz.iitu.springlab.config.CacheConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/**
 * Lab 13, task 1: the cache works only through the Spring proxy, so this test needs a (tiny)
 * Spring context: the real CacheConfig (@EnableCaching), the real BookService and a Caffeine
 * cache manager — but a mocked repository, so every "select" is a counted findById call.
 */
@SpringJUnitConfig
class BookServiceCacheTest {

    @Configuration
    @Import({CacheConfig.class, BookService.class})
    static class Config {
        @Bean
        CacheManager cacheManager() {
            return new CaffeineCacheManager("books");
        }
    }

    @MockitoBean
    BookRepository repository;

    @Autowired
    BookService service;

    @Autowired
    CacheManager cacheManager;

    @Test
    void theSecondReadIsServedFromTheCacheAndAnUpdateEvictsTheEntry() {
        Book dune = new Book(1L, "Dune", "Frank Herbert", 1965, true);
        given(repository.findById(1L)).willReturn(Optional.of(dune));
        given(repository.save(any(Book.class))).willAnswer(call -> call.getArgument(0));

        BookDto first = service.byId(1L);
        BookDto second = service.byId(1L);

        assertThat(second).isEqualTo(first);
        verify(repository, times(1)).findById(1L);           // two reads, one "select"
        assertThat(cacheManager.getCache("books").get(1L)).isNotNull();

        service.update(1L, new BookRequest("Dune (revised)", "Frank Herbert", 1965));
        assertThat(cacheManager.getCache("books").get(1L)).isNull();   // evicted
        clearInvocations(repository);

        BookDto afterUpdate = service.byId(1L);

        assertThat(afterUpdate.title()).isEqualTo("Dune (revised)");   // not the stale entry
        verify(repository).findById(1L);                     // the read went to the database again
    }

    @Test
    void archivingIsAWritePathAndEvictsToo() {
        given(repository.findById(2L))
                .willReturn(Optional.of(new Book(2L, "Clean Code", "Robert Martin", 2008, true)));
        given(repository.save(any(Book.class))).willAnswer(call -> call.getArgument(0));

        assertThat(service.byId(2L).available()).isTrue();
        service.archive(2L);

        assertThat(service.byId(2L).available()).isFalse();
        verify(repository, times(3)).findById(2L);           // read, archive, read again after eviction
    }
}
