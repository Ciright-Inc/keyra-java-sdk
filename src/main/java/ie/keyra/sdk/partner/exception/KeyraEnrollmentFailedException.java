package ie.keyra.sdk.partner.exception;

public final class KeyraEnrollmentFailedException extends KeyraPartner2faException {
    public KeyraEnrollmentFailedException() {
        super("Enrollment failed");
    }
}

