package ie.keyra.sdk.auth;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Best-effort assessment of whether the configured Keyra client id / secret pair is accepted by
 * {@code auth.keyra.ie}.
 *
 * <p>Today's Keyra backend collapses several distinct failure modes into a single
 * {@code 500 server_error / "Token exchange failed"} envelope when probed via {@code POST /token},
 * so the SDK cannot always distinguish "revoked key" from "valid key, bad code".
 * Inspect {@link #status()} to see which bucket the probe landed in.
 */
public final class CredentialValidationResult {

    /** Outcome of a probe call to the Keyra auth backend. */
    public enum Status {
        /** HTTP 2xx returned. Credentials definitely work (rare for a sentinel probe). */
        VALID,
        /**
         * HTTP 401 or {@code error == "invalid_client"}. The credentials are confidently rejected.
         */
        INVALID,
        /**
         * Keyra responded (HTTP-wise) but the response cannot prove credentials are good or bad.
         * Most often a 500 {@code server_error}. The SDK lets the call proceed in this case.
         */
        AMBIGUOUS,
        /** No HTTP response received (DNS, TLS, network, timeout). */
        UNREACHABLE
    }

    private final Status status;
    private final String message;
    private final Integer httpStatus;
    private final String error;
    private final String errorDescription;
    private final String rawBody;
    private final Instant checkedAt;

    private CredentialValidationResult(
            Status status,
            String message,
            Integer httpStatus,
            String error,
            String errorDescription,
            String rawBody) {
        this.status = Objects.requireNonNull(status, "status");
        this.message = Objects.requireNonNull(message, "message");
        this.httpStatus = httpStatus;
        this.error = error;
        this.errorDescription = errorDescription;
        this.rawBody = rawBody;
        this.checkedAt = Instant.now();
    }

    public static CredentialValidationResult valid(int httpStatus) {
        return new CredentialValidationResult(
                Status.VALID,
                "Keyra accepted the credentials (HTTP " + httpStatus + ")",
                httpStatus, null, null, null);
    }

    public static CredentialValidationResult invalid(
            int httpStatus, String error, String errorDescription, String rawBody) {
        String msg =
                "Keyra rejected the credentials (HTTP " + httpStatus
                        + (error != null ? ", error=" + error : "")
                        + (errorDescription != null ? ", " + errorDescription : "")
                        + "). Rotate or re-issue your cp_*/sk_* pair at developer.keyra.ie.";
        return new CredentialValidationResult(
                Status.INVALID, msg, httpStatus, error, errorDescription, rawBody);
    }

    public static CredentialValidationResult ambiguous(
            int httpStatus, String error, String errorDescription, String rawBody) {
        String msg =
                "Keyra returned an inconclusive response (HTTP " + httpStatus
                        + (error != null ? ", error=" + error : "")
                        + "). Credentials may still be valid; verify in the developer portal if SDK calls keep failing.";
        return new CredentialValidationResult(
                Status.AMBIGUOUS, msg, httpStatus, error, errorDescription, rawBody);
    }

    public static CredentialValidationResult unreachable(String message) {
        return new CredentialValidationResult(
                Status.UNREACHABLE, "Keyra is unreachable: " + message, null, null, null, null);
    }

    public Status status() { return status; }
    public String message() { return message; }
    public Optional<Integer> httpStatus() { return Optional.ofNullable(httpStatus); }
    public Optional<String> error() { return Optional.ofNullable(error); }
    public Optional<String> errorDescription() { return Optional.ofNullable(errorDescription); }
    public Optional<String> rawBody() { return Optional.ofNullable(rawBody); }
    public Instant checkedAt() { return checkedAt; }

    /** True only when the probe is sure credentials are NOT accepted. */
    public boolean isConfidentlyInvalid() {
        return status == Status.INVALID;
    }

    /** True when the SDK should permit subsequent calls (i.e. not confidently invalid). */
    public boolean allowsSdkCalls() {
        return status != Status.INVALID;
    }

    /**
     * Strict view of {@link #allowsSdkCalls()} — also rejects {@link Status#AMBIGUOUS} responses.
     * Use this when you would rather block valid keys during transient upstream hiccups than ever
     * let a revoked key through. Today's Keyra backend cannot reliably signal revocation, so this
     * is currently the only client-side way to fail-closed against a revoked key.
     */
    public boolean allowsSdkCallsStrict() {
        return status == Status.VALID;
    }

    @Override
    public String toString() {
        return "CredentialValidationResult{" + status + ": " + message + "}";
    }
}
