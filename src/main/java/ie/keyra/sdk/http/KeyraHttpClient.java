package ie.keyra.sdk.http;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import ie.keyra.sdk.exception.KeyraApiException;
import ie.keyra.sdk.partner.exception.KeyraAuthenticationException;

import java.io.IOException;
import java.util.Map;
import java.util.Objects;

/** Shared JSON request/response handling for Keyra APIs. */
public final class KeyraHttpClient {
    private final KeyraHttpTransport transport;
    private final BearerClientCredentials credentials;
    private final ObjectMapper mapper;

    public KeyraHttpClient(KeyraHttpTransport transport, BearerClientCredentials credentials, ObjectMapper mapper) {
        this.transport = Objects.requireNonNull(transport, "transport");
        this.credentials = Objects.requireNonNull(credentials, "credentials");
        this.mapper = Objects.requireNonNull(mapper, "mapper");
    }

    public BearerClientCredentials credentials() {
        return credentials;
    }

    public ObjectMapper mapper() {
        return mapper;
    }

    public KeyraHttpResponse execute(KeyraHttpRequest request) throws IOException {
        return transport.execute(request);
    }

    public KeyraHttpResponse postJsonWithBearer(String path, Object body) throws IOException {
        String json = mapper.writeValueAsString(body);
        KeyraHttpRequest req =
                KeyraHttpRequest.builder("POST", path)
                        .header("Authorization", credentials.authorizationHeaderValue())
                        .jsonBody(json)
                        .build();
        return transport.execute(req);
    }

    public KeyraHttpResponse postJsonPublic(String path, Object body) throws IOException {
        String json = mapper.writeValueAsString(body);
        KeyraHttpRequest req = KeyraHttpRequest.builder("POST", path).jsonBody(json).build();
        return transport.execute(req);
    }

    public KeyraHttpResponse getPublic(String path) throws IOException {
        KeyraHttpRequest req =
                KeyraHttpRequest.builder("GET", path)
                        .header("Accept", "application/json")
                        .build();
        return transport.execute(req);
    }

    public void throwIfError(KeyraHttpResponse response, String operation) {
        throwIfError(response, operation, false);
    }

    /** Partner 2FA — maps HTTP 401 {@code invalid_client} to {@link KeyraAuthenticationException}. */
    public void throwIfPartnerError(KeyraHttpResponse response, String operation) {
        throwIfError(response, operation, true);
    }

    private void throwIfError(KeyraHttpResponse response, String operation, boolean partnerAuthMapping) {
        if (response.isSuccess()) {
            return;
        }
        String error = null;
        String errorDescription = null;
        if (response.isJson() && !response.body().isBlank()) {
            try {
                JsonNode node = mapper.readTree(response.body());
                if (node.has("error")) {
                    error = node.get("error").asText(null);
                }
                if (node.has("error_description")) {
                    errorDescription = node.get("error_description").asText(null);
                }
                if (errorDescription == null && node.has("message")) {
                    errorDescription = node.get("message").asText(null);
                }
            } catch (JsonProcessingException ignored) {
                // use raw body in message
            }
        }
        if (partnerAuthMapping
                && response.statusCode() == 401
                && "invalid_client".equals(error)) {
            throw new KeyraAuthenticationException(
                    errorDescription != null ? errorDescription : "Invalid API credentials");
        }
        String msg =
                operation
                        + " failed with HTTP "
                        + response.statusCode()
                        + (error != null ? " (" + error + ")" : "")
                        + (errorDescription != null ? ": " + errorDescription : "");
        throw new KeyraApiException(
                response.statusCode(), error, errorDescription, response.body(), msg);
    }

    public JsonNode readJsonTree(KeyraHttpResponse response) throws IOException {
        if (response.body().isBlank()) {
            return mapper.createObjectNode();
        }
        return mapper.readTree(response.body());
    }

    public Map<String, Object> readJsonMap(KeyraHttpResponse response) throws IOException {
        if (!response.isJson() || response.body().isBlank()) {
            throw new KeyraApiException(
                    response.statusCode(),
                    null,
                    "Expected JSON response",
                    response.body(),
                    "Response is not JSON");
        }
        return mapper.readValue(response.body(), new TypeReference<Map<String, Object>>() {});
    }
}
