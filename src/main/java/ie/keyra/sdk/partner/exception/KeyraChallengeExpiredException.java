package ie.keyra.sdk.partner.exception;

public final class KeyraChallengeExpiredException extends KeyraPartner2faException {
    public KeyraChallengeExpiredException() {
        super("Challenge expired");
    }
}

