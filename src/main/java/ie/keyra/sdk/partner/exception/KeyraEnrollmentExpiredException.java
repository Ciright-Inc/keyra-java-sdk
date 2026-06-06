package ie.keyra.sdk.partner.exception;

public final class KeyraEnrollmentExpiredException extends KeyraPartner2faException {
    public KeyraEnrollmentExpiredException() {
        super("Enrollment expired");
    }
}

