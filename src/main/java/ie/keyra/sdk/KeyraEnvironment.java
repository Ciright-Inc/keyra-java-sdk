package ie.keyra.sdk;

import java.util.Objects;

/** Sandbox vs production helpers for default base URL and credential prefix checks. */
public enum KeyraEnvironment {
    SANDBOX("https://auth.keyra.ie", "cp_test_", "sk_test_"),
    PRODUCTION("https://auth.keyra.ie", "cp_prod_", "sk_prod_");

    private final String defaultBaseUrl;
    private final String clientIdPrefix;
    private final String secretPrefix;

    KeyraEnvironment(String defaultBaseUrl, String clientIdPrefix, String secretPrefix) {
        this.defaultBaseUrl = defaultBaseUrl;
        this.clientIdPrefix = clientIdPrefix;
        this.secretPrefix = secretPrefix;
    }

    public String defaultBaseUrl() {
        return defaultBaseUrl;
    }

    public String clientIdPrefix() {
        return clientIdPrefix;
    }

    public String secretPrefix() {
        return secretPrefix;
    }

    /** Returns null if prefixes match this environment; otherwise a warning message. */
    public String validateCredentialPrefixes(String clientId, String clientSecret) {
        Objects.requireNonNull(clientId, "clientId");
        Objects.requireNonNull(clientSecret, "clientSecret");
        if (!clientId.startsWith(clientIdPrefix)) {
            return "clientId does not match " + name() + " prefix " + clientIdPrefix;
        }
        if (!clientSecret.startsWith(secretPrefix)) {
            return "clientSecret does not match " + name() + " prefix " + secretPrefix;
        }
        return null;
    }
}
