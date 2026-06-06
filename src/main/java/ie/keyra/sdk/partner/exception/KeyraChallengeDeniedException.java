package ie.keyra.sdk.partner.exception;

public final class KeyraChallengeDeniedException extends KeyraPartner2faException {
    public KeyraChallengeDeniedException() {
        super("Challenge denied");
    }
}

