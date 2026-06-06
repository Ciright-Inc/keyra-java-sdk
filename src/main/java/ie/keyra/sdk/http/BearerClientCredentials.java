package ie.keyra.sdk.http;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Objects;

/** Authorization: Bearer clientId:clientSecret (first colon separates id from secret). */
public final class BearerClientCredentials {
    private final String clientId;
    private final String clientSecret;

    public BearerClientCredentials(String clientId, String clientSecret) {
        this.clientId = Objects.requireNonNull(clientId, "clientId").trim();
        this.clientSecret = Objects.requireNonNull(clientSecret, "clientSecret");
        if (this.clientId.isEmpty()) {
            throw new IllegalArgumentException("clientId must not be empty");
        }
        if (this.clientSecret.isEmpty()) {
            throw new IllegalArgumentException("clientSecret must not be empty");
        }
    }

    public String clientId() {
        return clientId;
    }

    public String clientSecret() {
        return clientSecret;
    }

    /** Value for Authorization header (includes Bearer prefix). */
    public String authorizationHeaderValue() {
        return "Bearer " + clientId + ":" + clientSecret;
    }

    public static BearerClientCredentials parseAuthorizationHeader(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new IllegalArgumentException("Missing or invalid Authorization Bearer clientId:clientSecret");
        }
        String raw = authorization.substring(7).trim();
        int i = raw.indexOf(':');
        if (i <= 0) {
            throw new IllegalArgumentException("Missing or invalid Authorization Bearer clientId:clientSecret");
        }
        String clientId = raw.substring(0, i).trim();
        String clientSecret = raw.substring(i + 1);
        if (clientId.isEmpty() || clientSecret.isEmpty()) {
            throw new IllegalArgumentException("Missing or invalid Authorization Bearer clientId:clientSecret");
        }
        return new BearerClientCredentials(clientId, clientSecret);
    }
}
