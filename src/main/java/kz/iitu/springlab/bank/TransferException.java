package kz.iitu.springlab.bank;

/**
 * Checked exception used in Task A to show that, by default,
 * Spring does NOT roll back a transaction on a checked exception.
 */
public class TransferException extends Exception {

    public TransferException(String message) {
        super(message);
    }
}
