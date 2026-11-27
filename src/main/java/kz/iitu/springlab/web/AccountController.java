package kz.iitu.springlab.web;

import kz.iitu.springlab.bank.Account;
import kz.iitu.springlab.bank.AccountService;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Lab 06: REST access to accounts. The controller only delegates;
 * the transaction boundary is inside AccountService.
 */
@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping
    public List<AccountView> list() {
        return accountService.findAll().stream().map(AccountView::from).toList();
    }

    @GetMapping("/{id}")
    public AccountView find(@PathVariable Long id) {
        return AccountView.from(accountService.findById(id));
    }

    @PostMapping("/transfer")
    public List<AccountView> transfer(@RequestParam Long from,
                                      @RequestParam Long to,
                                      @RequestParam BigDecimal amount) {
        accountService.transfer(from, to, amount);
        return list();
    }

    @ExceptionHandler(NoSuchElementException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String handleNotFound() {
        return "Account not found";
    }

    @ExceptionHandler({IllegalArgumentException.class, IllegalStateException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String handleBadRequest(RuntimeException ex) {
        return ex.getMessage();
    }

    /** Safe response to an optimistic-lock conflict: report it, the client reloads and decides. */
    @ExceptionHandler(OptimisticLockingFailureException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public String handleConflict() {
        return "The account was changed by another transaction. Reload the data and try again.";
    }

    public record AccountView(Long id, String ownerName, BigDecimal balance, Long version, String status) {

        static AccountView from(Account account) {
            return new AccountView(account.getId(), account.getOwnerName(), account.getBalance(),
                    account.getVersion(), account.getStatus());
        }
    }
}
