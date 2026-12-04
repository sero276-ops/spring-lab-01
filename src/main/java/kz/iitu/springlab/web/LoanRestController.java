package kz.iitu.springlab.web;

import jakarta.validation.constraints.NotNull;
import kz.iitu.springlab.loan.Loan;
import kz.iitu.springlab.loan.LoanService;
import kz.iitu.springlab.loan.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.security.Principal;
import java.time.LocalDate;

/**
 * Lab 13, task 2: lending a book triggers the confirmation e-mail.
 *   POST /api/loans                    -> @Async through the proxy: answers in milliseconds
 *   POST /api/loans/self-invocation    -> the broken call: answers after about two seconds
 * Both need a logged-in user and the CSRF token (lab 10). Measured with lab13-demo.sh async.
 */
@RestController
@RequestMapping("/api/loans")
public class LoanRestController {

    private static final Logger log = LoggerFactory.getLogger(LoanRestController.class);

    private final LoanService loans;
    private final NotificationService notifications;

    public LoanRestController(LoanService loans, NotificationService notifications) {
        this.loans = loans;
        this.notifications = notifications;
    }

    public record LoanRequest(@NotNull Long bookId) { }

    public record LoanResponse(Long id, Long bookId, String borrower, LocalDate dueDate) {
        static LoanResponse from(Loan loan) {
            return new LoanResponse(loan.getId(), loan.getBookId(), loan.getBorrower(), loan.getDueDate());
        }
    }

    @PostMapping
    public ResponseEntity<LoanResponse> lend(@Validated @RequestBody LoanRequest request, Principal principal) {
        Loan loan = loans.lend(request.bookId(), principal.getName());   // committed here
        log.info("loan {} created, e-mail requested on {}", loan.getId(), Thread.currentThread().getName());
        notifications.loanConfirmed(loan.getId());                       // through the proxy -> async
        return ResponseEntity.created(URI.create("/api/loans/" + loan.getId())).body(LoanResponse.from(loan));
    }

    @PostMapping("/self-invocation")
    public ResponseEntity<LoanResponse> lendWithSelfInvocation(@Validated @RequestBody LoanRequest request,
                                                               Principal principal) {
        Loan loan = loans.lend(request.bookId(), principal.getName());
        log.info("loan {} created, e-mail requested on {} (self-invocation)", loan.getId(),
                Thread.currentThread().getName());
        notifications.loanConfirmedBySelfInvocation(loan.getId());       // inner call bypasses the proxy
        return ResponseEntity.created(URI.create("/api/loans/" + loan.getId())).body(LoanResponse.from(loan));
    }
}
