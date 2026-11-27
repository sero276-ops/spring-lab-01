package kz.iitu.springlab.bank;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * Task A: declarative transactions and rollback.
 * The transaction boundary is the public service method (one business operation),
 * not the repository and not the controller.
 */
@Service
public class AccountService {

    private static final Logger log = LoggerFactory.getLogger(AccountService.class);

    private final AccountRepository repository;

    public AccountService(AccountRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void transfer(Long fromId, Long toId, BigDecimal amount) {
        Account from = repository.findById(fromId).orElseThrow();
        Account to = repository.findById(toId).orElseThrow();

        from.debit(amount);
        to.credit(amount);
        repository.save(from);
        repository.save(to);
        log.info("[TASK A] Transferred {} from {} to {}", amount, from.getOwnerName(), to.getOwnerName());
    }

    /**
     * Test case 3: an unchecked exception is thrown after the debit but before the credit.
     * The debit is even flushed to the database, but the whole transaction is rolled back.
     */
    @Transactional
    public void transferWithFailureAfterDebit(Long fromId, Long toId, BigDecimal amount) {
        Account from = repository.findById(fromId).orElseThrow();
        Account to = repository.findById(toId).orElseThrow();

        from.debit(amount);
        repository.saveAndFlush(from);
        log.info("[TASK A] Debit of {} from {} flushed (UPDATE sent), simulating a failure before the credit",
                amount, from.getOwnerName());
        failAfterDebit();

        to.credit(amount); // never reached
        repository.save(to);
    }

    /**
     * Test case 4: a CHECKED exception after the debit.
     * Default rule: Spring rolls back only on RuntimeException and Error, so this debit is COMMITTED.
     */
    @Transactional
    public void transferWithCheckedException(Long fromId, Long toId, BigDecimal amount) throws TransferException {
        debitThenThrowChecked(fromId, toId, amount);
    }

    /**
     * Test case 4 (fixed): rollbackFor tells Spring to roll back on the checked exception as well.
     */
    @Transactional(rollbackFor = TransferException.class)
    public void transferWithCheckedExceptionAndRollbackFor(Long fromId, Long toId, BigDecimal amount)
            throws TransferException {
        debitThenThrowChecked(fromId, toId, amount);
    }

    /** Used by the writer transaction in Task C. */
    @Transactional
    public Account deposit(Long accountId, BigDecimal amount) {
        Account account = repository.findById(accountId).orElseThrow();
        account.credit(amount);
        return repository.save(account);
    }

    @Transactional(readOnly = true)
    public List<Account> findAll() {
        return repository.findAll(Sort.by("id"));
    }

    @Transactional(readOnly = true)
    public Account findById(Long id) {
        return repository.findById(id).orElseThrow();
    }

    private void debitThenThrowChecked(Long fromId, Long toId, BigDecimal amount) throws TransferException {
        Account from = repository.findById(fromId).orElseThrow();
        Account to = repository.findById(toId).orElseThrow();

        from.debit(amount);
        repository.saveAndFlush(from);
        log.info("[TASK A] Debit of {} from {} flushed, throwing a checked TransferException",
                amount, from.getOwnerName());
        throwChecked(to);

        to.credit(amount); // never reached
        repository.save(to);
    }

    private void failAfterDebit() {
        throw new IllegalStateException("Simulated failure after debit, before credit");
    }

    private void throwChecked(Account to) throws TransferException {
        throw new TransferException("Simulated checked failure before crediting " + to.getOwnerName());
    }
}
