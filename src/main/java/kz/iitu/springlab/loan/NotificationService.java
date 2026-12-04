package kz.iitu.springlab.loan;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;

/**
 * Lab 13, task 2 (variant 1): the loan confirmation e-mail, moved off the request thread.
 */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    static final Duration MAIL_SERVER_DELAY = Duration.ofSeconds(2);

    private final LoanRepository loans;

    public NotificationService(LoanRepository loans) {
        this.loans = loans;
    }

    /**
     * Takes the loan's id, not the Loan entity: this method runs on another thread, outside the
     * caller's transaction and persistence context, so it reads the committed row itself.
     */
    @Async
    public CompletableFuture<Void> loanConfirmed(long loanId) {
        log.info("sending confirmation for loan {} on {}", loanId, Thread.currentThread().getName());
        sleep(MAIL_SERVER_DELAY); // stands in for a mail server
        loans.findById(loanId).ifPresent(loan -> log.info(
                "confirmation for loan {} sent to {}: book {} is due on {} ({})",
                loanId, loan.getBorrower(), loan.getBookId(), loan.getDueDate(),
                Thread.currentThread().getName()));
        return CompletableFuture.completedFuture(null);
    }

    /**
     * Broken ON PURPOSE (task 2, defence item 6): a call from another method of the same class
     * goes through "this", not through the Spring proxy, so @Async is ignored and the
     * two-second e-mail runs on the caller's request thread.
     */
    public CompletableFuture<Void> loanConfirmedBySelfInvocation(long loanId) {
        log.info("self-invocation: calling loanConfirmed({}) through 'this' on {}",
                loanId, Thread.currentThread().getName());
        return loanConfirmed(loanId);
    }

    private static void sleep(Duration duration) {
        try {
            Thread.sleep(duration);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
