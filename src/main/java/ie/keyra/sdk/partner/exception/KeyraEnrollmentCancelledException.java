package ie.keyra.sdk.partner.exception;

public final class KeyraEnrollmentCancelledException extends KeyraPartner2faException {
    public KeyraEnrollmentCancelledException() {
        super("Enrollment cancelled");
    }
}

