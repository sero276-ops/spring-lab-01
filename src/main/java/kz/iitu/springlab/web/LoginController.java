package kz.iitu.springlab.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.web.WebAttributes;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Lab 10, variant 1: our own login page instead of the generated one.
 * GET /login only renders the form; POST /login is still handled by Spring Security's
 * UsernamePasswordAuthenticationFilter, which redirects to /login?error on failure.
 */
@Controller
public class LoginController {

    @GetMapping("/login")
    public String login(@RequestParam(required = false) String error,
                        HttpServletRequest request,
                        Model model) {
        if (error != null) {
            HttpSession session = request.getSession(false);
            Object cause = session != null
                    ? session.getAttribute(WebAttributes.AUTHENTICATION_EXCEPTION)
                    : null;
            // A wrong username and a wrong password get the SAME message,
            // so the page does not reveal which usernames exist.
            model.addAttribute("errorMessage", cause instanceof DisabledException
                    ? "This account is disabled. Contact the administrator."
                    : "Invalid username or password.");
        }
        return "login";
    }
}
