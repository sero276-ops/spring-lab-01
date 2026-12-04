package kz.iitu.springlab.web;

import kz.iitu.springlab.catalog.Book;
import kz.iitu.springlab.catalog.BookAlreadyArchivedException;
import kz.iitu.springlab.catalog.BookNotFoundException;
import kz.iitu.springlab.catalog.BookRequest;
import kz.iitu.springlab.catalog.BookService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/books")
public class BookPageController {

    private final BookService service;

    public BookPageController(BookService service) {
        this.service = service;
    }

    @GetMapping
    public String list(@RequestParam(required = false) String author, Model model) {
        model.addAttribute("books", service.findAll(author));
        model.addAttribute("author", author);
        model.addAttribute("title", "Catalogue");
        return "books/list";
    }

    @PostMapping
    public String create(@RequestParam String title,
                         @RequestParam String author,
                         @RequestParam int year,
                         RedirectAttributes redirect) {
        Book saved = service.create(new BookRequest(title, author, year));
        redirect.addFlashAttribute("message",
                "Book «" + saved.getTitle() + "» has been added");
        return "redirect:/books";
    }

    // Lab 10: deleting is a POST (it changes state), so it carries the CSRF token
    @PostMapping("/{id}/delete")
    public String delete(@PathVariable long id, RedirectAttributes redirect) {
        try {
            service.delete(id);
            redirect.addFlashAttribute("message", "Book no. " + id + " has been deleted");
        } catch (BookNotFoundException ex) {
            redirect.addFlashAttribute("message", ex.getMessage());
        }
        return "redirect:/books";
    }

    // Lab 12, variant 1: archiving from the page; a second archive shows the service's refusal
    @PostMapping("/{id}/archive")
    public String archive(@PathVariable long id, RedirectAttributes redirect) {
        try {
            service.archive(id);
            redirect.addFlashAttribute("message", "Book no. " + id + " has been archived");
        } catch (BookNotFoundException | BookAlreadyArchivedException ex) {
            redirect.addFlashAttribute("message", ex.getMessage());
        }
        return "redirect:/books";
    }
}
