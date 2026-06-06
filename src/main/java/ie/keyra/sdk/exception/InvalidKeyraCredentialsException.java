package ie.keyra.sdk.exception;

/**
 * Thrown when the Keyra backend confidently reports that the configured client id / secret pair
 * is not accepted (revoked, mistyped, or never existed).
 *
 * <p>Only thrown when the SDK has high confidence the rejection is credential-related — i.e. the
 * backend returned HTTP 401 or an {@code error == "invalid_client"} body. Ambiguous 500
 * {@code server_error} responses are surfaced as {@link KeyraApiException} instead and do not
 * raise this exception, because today's Keyra backend cannot reliably distinguish a revoked key
 * from an upstream issue.
 */
public final class InvalidKeyraCredentialsException extends KeyraApiException {

    public InvalidKeyraCredentialsException(
            int statusCode,
            String error,
            String errorDescription,
            String rawBody,
            String message) {
        super(statusCode, error, errorDescription, rawBody, message);
    }
}
