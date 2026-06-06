package ie.keyra.sdk.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import ie.keyra.sdk.http.KeyraHttpClient;
import ie.keyra.sdk.http.KeyraHttpResponse;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Probes the Keyra backend to assess whether the configured client id / secret pair is accepted.
 *
 * <p>The validator first tries the dedicated <code>POST /v1/keys/introspect</code> endpoint, which
 * returns a deterministic VALID / INVALID / revoked signal without any side effects. If that
 * endpoint is unavailable (HTTP 404 / 405 — older Keyra deployments), it falls back to the legacy
 * sentinel probe: <code>POST /token</code> with a recognisably fake code, whose response is then
 * classified heuristically.
 */
public final class CredentialValidator {

    /** Sentinel value sent as the {@code code} field of the legacy fallback probe. */
    public static final String PROBE_CODE = "__keyra_sdk_credential_probe__";

    /** Path of the dedicated credential-introspection endpoint. */
    public static final String INTROSPECT_PATH = "/v1/keys/introspect";

    /** Path of the legacy fallback probe endpoint. */
    public static final String LEGACY_PROBE_PATH = "/token";

    private final KeyraHttpClient http;

    public CredentialValidator(KeyraHttpClient http) {
        this.http = Objects.requireNonNull(http, "http");
    }

    /**
     * Run the probe. Never throws — always returns a result. Tries
     * {@link #INTROSPECT_PATH} first, falls back to {@link #LEGACY_PROBE_PATH} when introspection
     * is unsupported by the backend.
     */
    public CredentialValidationResult probe() {
        CredentialValidationResult introspectResult = tryIntrospect();
        if (introspectResult != null) {
            return introspectResult;
        }
        return legacyTokenProbe();
    }

    private CredentialValidationResult tryIntrospect() {
        KeyraHttpResponse response;
        try {
            response = http.postJsonWithBearer(INTROSPECT_PATH, new LinkedHashMap<>());
        } catch (IOException | RuntimeException e) {
            // Network / transport problem — let the caller try the legacy probe as well; the
            // worst case is that we hit the same problem twice and surface UNREACHABLE.
            return null;
        }
        return classifyIntrospect(response, http.mapper());
    }

    private CredentialValidationResult legacyTokenProbe() {
        Map<String, String> body = new LinkedHashMap<>();
        body.put("code", PROBE_CODE);
        KeyraHttpResponse response;
        try {
            response = http.postJsonWithBearer(LEGACY_PROBE_PATH, body);
        } catch (IOException e) {
            return CredentialValidationResult.unreachable(e.toString());
        } catch (RuntimeException e) {
            return CredentialValidationResult.unreachable(e.toString());
        }
        return classify(response, http.mapper());
    }

    /**
     * Classify a response from {@link #INTROSPECT_PATH}. Returns {@code null} when the endpoint
     * appears unavailable (HTTP 404 / 405) so the caller can fall back to the legacy probe.
     */
    static CredentialValidationResult classifyIntrospect(
            KeyraHttpResponse response, ObjectMapper mapper) {
        int status = response.statusCode();
        String error = null;
        String errorDescription = null;
        Boolean activeFlag = null;
        String rawBody = response.body();
        if (response.isJson() && rawBody != null && !rawBody.isBlank()) {
            try {
                JsonNode node = mapper.readTree(rawBody);
                if (node.has("error") && !node.get("error").isNull()) {
                    error = node.get("error").asText(null);
                }
                if (node.has("error_description") && !node.get("error_description").isNull()) {
                    errorDescription = node.get("error_description").asText(null);
                }
                if (node.has("active") && node.get("active").isBoolean()) {
                    activeFlag = node.get("active").booleanValue();
                }
            } catch (IOException ignored) {
                // fall through with nulls
            }
        }

        // Endpoint not deployed on this Keyra backend — let the caller use the legacy probe.
        if (status == 404 || status == 405) {
            return null;
        }

        if (response.isSuccess() && Boolean.TRUE.equals(activeFlag)) {
            return CredentialValidationResult.valid(status);
        }
        if (status == 401 || isInvalidClient(error) || isInvalidClient(errorDescription)) {
            return CredentialValidationResult.invalid(status, error, errorDescription, rawBody);
        }
        if (status == 403 && isRevoked(error)) {
            return CredentialValidationResult.invalid(status, error, errorDescription, rawBody);
        }
        // Any other surprise (e.g. 200 with active=false, 503, 5xx without invalid_client) —
        // treat as inconclusive; strict mode will still block it.
        return CredentialValidationResult.ambiguous(status, error, errorDescription, rawBody);
    }

    static CredentialValidationResult classify(KeyraHttpResponse response, ObjectMapper mapper) {
        int status = response.statusCode();
        String error = null;
        String errorDescription = null;
        String rawBody = response.body();
        if (response.isJson() && rawBody != null && !rawBody.isBlank()) {
            try {
                JsonNode node = mapper.readTree(rawBody);
                if (node.has("error") && !node.get("error").isNull()) {
                    error = node.get("error").asText(null);
                }
                if (node.has("error_description") && !node.get("error_description").isNull()) {
                    errorDescription = node.get("error_description").asText(null);
                }
            } catch (IOException ignored) {
                // fall through with nulls
            }
        }

        if (response.isSuccess()) {
            return CredentialValidationResult.valid(status);
        }
        if (status == 401 || isInvalidClient(error) || isInvalidClient(errorDescription)) {
            return CredentialValidationResult.invalid(status, error, errorDescription, rawBody);
        }
        if (status >= 400 && status < 500) {
            // 4xx other than 401 — usually means our request shape was accepted but rejected on
            // grounds unrelated to credential validity (e.g. invalid_grant for bad code).
            // That actually *proves* the credentials passed the auth layer, so treat as VALID.
            if (isInvalidGrant(error)) {
                return CredentialValidationResult.valid(status);
            }
            return CredentialValidationResult.ambiguous(status, error, errorDescription, rawBody);
        }
        return CredentialValidationResult.ambiguous(status, error, errorDescription, rawBody);
    }

    private static boolean isInvalidClient(String value) {
        return value != null && value.toLowerCase(Locale.ROOT).contains("invalid_client");
    }

    private static boolean isInvalidGrant(String value) {
        return value != null && value.toLowerCase(Locale.ROOT).contains("invalid_grant");
    }

    private static boolean isRevoked(String value) {
        return value != null && value.toLowerCase(Locale.ROOT).contains("revoked");
    }
}
