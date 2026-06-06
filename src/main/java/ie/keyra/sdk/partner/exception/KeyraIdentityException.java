package ie.keyra.sdk.partner.exception;

/** Partner helper called before an active identity exists for the user. */
public final class KeyraIdentityException extends KeyraPartner2faException {
    public KeyraIdentityException(String message) {
        super(message);
    }
}
