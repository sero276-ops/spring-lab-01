package kz.iitu.springlab.loan;

import kz.iitu.springlab.catalog.BookNotFoundException;
import kz.iitu.springlab.catalog.BookRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
public class LoanService {

    static final int LOAN_DAYS = 14;

    private final LoanRepository loans;
    private final BookRepository books;

    public LoanService(LoanRepository loans, BookRepository books) {
        this.loans = loans;
        this.books = books;
    }

    /**
     * Lends a book for 14 days. The transaction commits when this method returns, so the
     * caller can hand the new id to the @Async e-mail and the e-mail thread will find the row.
     */
    @Transactional
    public Loan lend(long bookId, String borrower) {
        if (!books.existsById(bookId)) {
            throw new BookNotFoundException(bookId);
        }
        return loans.save(new Loan(bookId, borrower, LocalDate.now().plusDays(LOAN_DAYS)));
    }
}
