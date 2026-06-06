package ie.keyra.sdk;

import java.util.Objects;

/** Configuration for {@link ie.keyra.sdk.partner.KeyraPartner2FA} (mirrors TypeScript {@code KeyraPartnerConfig}). */
public final class KeyraPartnerConfig {
    private final String baseUrl;
    private final String projectId;
    private final String clientId;
    private final String clientSecret;

    public KeyraPartnerConfig(String baseUrl, String projectId, String clientId, String clientSecret) {
        this.baseUrl = Objects.requireNonNull(baseUrl, "baseUrl").trim();
        this.projectId = Objects.requireNonNull(projectId, "projectId").trim();
        this.clientId = Objects.requireNonNull(clientId, "clientId").trim();
        this.clientSecret = Objects.requireNonNull(clientSecret, "clientSecret").trim();
    }

    public String baseUrl() {
        return baseUrl;
    }

    public String projectId() {
        return projectId;
    }

    public String clientId() {
        return clientId;
    }

    public String clientSecret() {
        return clientSecret;
    }
}
