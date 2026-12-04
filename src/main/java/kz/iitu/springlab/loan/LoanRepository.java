package kz.iitu.springlab.loan;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;

public interface LoanRepository extends JpaRepository<Loan, Long> {

    /** Lab 13, task 3: loans whose due date has passed and that were not returned. */
    long countByDueDateBeforeAndReturnedFalse(LocalDate date);
}
