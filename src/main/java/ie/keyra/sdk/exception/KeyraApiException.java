package ie.keyra.sdk.exception;

import java.util.Optional;

/** Thrown when the Keyra auth backend or upstream proxy returns a non-success HTTP status. */
public class KeyraApiException extends RuntimeException {
    private final int statusCode;
    private final String error;
    private final String errorDescription;
    private final String rawBody;

    public KeyraApiException(
            int statusCode,
            String error,
            String errorDescription,
            String rawBody,
            String message) {
        super(message);
        this.statusCode = statusCode;
        this.error = error;
        this.errorDescription = errorDescription;
        this.rawBody = rawBody;
    }

    public int getStatusCode() {
        return statusCode;
    }

    public Optional<String> getError() {
        return Optional.ofNullable(error);
    }

    public Optional<String> getErrorDescription() {
        return Optional.ofNullable(errorDescription);
    }

    public Optional<String> getRawBody() {
        return Optional.ofNullable(rawBody);
    }
}
