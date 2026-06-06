package ie.keyra.sdk.partner.exception;

public final class KeyraTimeoutException extends KeyraPartner2faException {
    public KeyraTimeoutException(String message) {
        super(message);
    }
}

