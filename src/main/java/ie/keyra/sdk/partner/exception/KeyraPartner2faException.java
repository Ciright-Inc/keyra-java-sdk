package ie.keyra.sdk.partner.exception;

/** Base runtime exception for Partner 2FA flow errors (terminal states, timeouts). */
public class KeyraPartner2faException extends RuntimeException {
    public KeyraPartner2faException(String message) {
        super(message);
    }
}

