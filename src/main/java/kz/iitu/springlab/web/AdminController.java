package kz.iitu.springlab.web;

import kz.iitu.springlab.security.AppUserRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Lab 10, task 3.1: the administrator area. Access is decided by the URL rule
 * .requestMatchers("/admin/**").hasRole("ADMIN") before this controller is reached.
 */
@Controller
@RequestMapping("/admin")
public class AdminController {

    private final AppUserRepository users;

    public AdminController(AppUserRepository users) {
        this.users = users;
    }

    @GetMapping
    public String users(Model model) {
        model.addAttribute("users", users.findAll(Sort.by("username")));
        return "admin/users";
    }
}
