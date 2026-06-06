package ie.keyra.sdk;

import java.util.Objects;

/** Configuration for {@link KeyraOAuthServer} (mirrors TypeScript {@code KeyraServerClientConfig} + publishable id). */
public final class KeyraServerConfig {
    private final String baseUrl;
    private final String clientId;
    private final String clientSecret;

    public KeyraServerConfig(String baseUrl, String clientId, String clientSecret) {
        this.baseUrl = Objects.requireNonNull(baseUrl, "baseUrl").trim();
        this.clientId = Objects.requireNonNull(clientId, "clientId").trim();
        this.clientSecret = Objects.requireNonNull(clientSecret, "clientSecret").trim();
    }

    public String baseUrl() {
        return baseUrl;
    }

    public String clientId() {
        return clientId;
    }

    public String clientSecret() {
        return clientSecret;
    }
}
