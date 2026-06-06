package ie.keyra.sdk.partner.exception;

/** Partner API rejected the configured secret client id / secret (HTTP 401 invalid_client). */
public final class KeyraAuthenticationException extends KeyraPartner2faException {
    public KeyraAuthenticationException(String message) {
        super(message);
    }
}
