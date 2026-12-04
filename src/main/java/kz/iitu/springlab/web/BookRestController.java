package kz.iitu.springlab.web;

import jakarta.validation.Valid;
import kz.iitu.springlab.catalog.Book;
import kz.iitu.springlab.catalog.BookDto;
import kz.iitu.springlab.catalog.BookRequest;
import kz.iitu.springlab.catalog.BookService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/books")
public class BookRestController {

    private final BookService service;

    public BookRestController(BookService service) {
        this.service = service;
    }

    @GetMapping
    public List<BookDto> list(@RequestParam(required = false) String author,
                                   @RequestParam(defaultValue = "10") int limit) {
        return service.findAll(author).stream().limit(limit).map(BookDto::from).toList();
    }

    // мой первый вариант 1
    @GetMapping("/search")
    public List<BookDto> search(@RequestParam String title) {
        return service.searchByTitle(title).stream().map(BookDto::from).toList();
    }

    /** The available (not archived) books of one author, sorted by title. */
    @GetMapping("/available")
    public List<BookDto> available(@RequestParam String author) {
        return service.availableBooksBy(author).stream().map(BookDto::from).toList();
    }

    /** Lab 13: returns exactly the DTO that BookService.byId caches. */
    @GetMapping("/{id}")
    public BookDto find(@PathVariable long id) {
        return service.byId(id);
    }

    @PostMapping
    public ResponseEntity<BookDto> create(@Valid @RequestBody BookRequest request) {
        Book saved = service.create(request);
        return ResponseEntity
                .created(URI.create("/api/books/" + saved.getId()))
                .body(BookDto.from(saved));
    }

    @PutMapping("/{id}")
    public BookDto replace(@PathVariable long id, @Valid @RequestBody BookRequest request) {
        return BookDto.from(service.update(id, request));
    }

    /** Variant 1: 200 with the archived book, or 409 if it was archived already. */
    @PostMapping("/{id}/archive")
    public BookDto archive(@PathVariable long id) {
        return BookDto.from(service.archive(id));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        service.delete(id);
    }
}
