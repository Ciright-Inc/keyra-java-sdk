package ie.keyra.sdk;

import ie.keyra.sdk.oauth.Pkce;
import ie.keyra.sdk.partner.KeyraPartner2FA;

/**
 * Entry point matching TypeScript {@code @keyra/typescript-sdk} factory names.
 *
 * <pre>{@code
 * KeyraPartner2FA partner = KeyraSdk.createKeyraPartner2FA(
 *     new KeyraPartnerConfig(baseUrl, projectId, clientId, clientSecret));
 * KeyraOAuthServer oauth = KeyraSdk.createKeyraServer(
 *     new KeyraServerConfig(baseUrl, publishableClientId, secretOrPlaceholder));
 * Pkce pkce = KeyraSdk.generatePkce();
 * }</pre>
 */
public final class KeyraSdk {
    private KeyraSdk() {}

    /** Partner 2FA — same surface as TypeScript {@code createKeyraPartner2FA}. */
    public static KeyraPartner2FA createKeyraPartner2FA(KeyraPartnerConfig config) {
        return new KeyraPartner2FA(
                config.baseUrl(),
                config.projectId(),
                config.clientId(),
                config.clientSecret());
    }

    /**
     * OAuth / verify — same surface as TypeScript {@code createKeyraServer}.
     *
     * <p>{@code config.clientId()} should be the <strong>publishable</strong> client id used in
     * verify-flow API bodies. {@code config.clientSecret()} is the Java HTTP client credential
     * (secret key for Partner APIs; for verify-only you may use the secret key from the portal).
     */
    public static KeyraOAuthServer createKeyraServer(KeyraServerConfig config) {
        KeyraClient client =
                KeyraClient.builder()
                        .baseUrl(config.baseUrl())
                        .credentials(config.clientId(), config.clientSecret())
                        .build();
        return new KeyraOAuthServer(client, config.clientId());
    }

    /** PKCE pair — same as TypeScript {@code generatePkce()}. */
    public static Pkce generatePkce() {
        return Pkce.s256();
    }
}
