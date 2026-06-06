package ie.keyra.sdk.http;

/** HTTP transport abstraction for testing. */
public interface KeyraHttpTransport {
    KeyraHttpResponse execute(KeyraHttpRequest request) throws java.io.IOException;
}
