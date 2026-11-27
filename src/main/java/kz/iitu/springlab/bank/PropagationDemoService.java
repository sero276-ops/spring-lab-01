package kz.iitu.springlab.bank;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;

/**
 * Task B: the OUTER transactional methods. Each one withdraws money (a business change),
 * calls the inner audit method and then, optionally, fails AFTER the inner method returned.
 */
@Service
public class PropagationDemoService {

    private static final Logger log = LoggerFactory.getLogger(PropagationDemoService.class);

    private final AccountRepository accountRepository;
    private final AuditLogService auditLogService;

    public PropagationDemoService(AccountRepository accountRepository, AuditLogService auditLogService) {
        this.accountRepository = accountRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public void withdrawWithRequiredAudit(Long accountId, BigDecimal amount, boolean failAfterAudit) {
        withdraw(accountId, amount);
        auditLogService.logRequired("WITHDRAW", "Withdraw " + amount + " from account " + accountId);
        failIfRequested(failAfterAudit, "REQUIRED");
    }

    @Transactional
    public void withdrawWithRequiresNewAudit(Long accountId, BigDecimal amount, boolean failAfterAudit) {
        withdraw(accountId, amount);
        auditLogService.logRequiresNew("WITHDRAW", "Withdraw " + amount + " from account " + accountId);
        failIfRequested(failAfterAudit, "REQUIRES_NEW");
    }

    /**
     * The inner REQUIRED method fails, the outer method catches the exception and tries to commit.
     * Because both share ONE physical transaction, it is already marked rollback-only.
     */
    @Transactional
    public void withdrawAndSwallowInnerFailure(Long accountId, BigDecimal amount) {
        withdraw(accountId, amount);
        try {
            auditLogService.logRequiredAndFail("WITHDRAW", "Withdraw " + amount + " from account " + accountId);
        } catch (IllegalStateException ex) {
            log.warn("[TASK B] Outer method caught '{}' and continues as if nothing happened", ex.getMessage());
        }
    }

    private void withdraw(Long accountId, BigDecimal amount) {
        Account account = accountRepository.findById(accountId).orElseThrow();
        account.debit(amount);
        accountRepository.save(account);
        log.info("[TASK B] Outer transaction '{}' withdrew {} from {}",
                TransactionSynchronizationManager.getCurrentTransactionName(), amount, account.getOwnerName());
    }

    private void failIfRequested(boolean fail, String innerPropagation) {
        if (fail) {
            log.warn("[TASK B] Outer method fails AFTER the inner {} method returned", innerPropagation);
            throw new IllegalStateException("Outer transaction failed after the " + innerPropagation + " audit");
        }
    }
}
