package ie.keyra.sdk.exception;

import java.io.IOException;

/** Transport failure talking to the KEYRA auth backend (timeout, connection reset, interrupt). */
public final class KeyraNetworkException extends IOException {
    public KeyraNetworkException(String message, Throwable cause) {
        super(message, cause);
    }
}
