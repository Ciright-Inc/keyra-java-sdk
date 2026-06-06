package ie.keyra.sdk;

import ie.keyra.sdk.auth.TokenResponse;
import ie.keyra.sdk.verification.VerificationStartRequest;
import ie.keyra.sdk.verification.VerificationStartResponse;
import ie.keyra.sdk.verification.VerificationValidationResponse;

import java.io.IOException;
import java.util.Map;

/**
 * OAuth / authorize-verify facade matching TypeScript {@code createKeyraServer()}.
 *
 * <p>Delegates to {@link KeyraClient#auth()} and {@link KeyraClient#verification()}.
 */
public final class KeyraOAuthServer {
    private final KeyraClient client;
    private final String publishableClientId;

    KeyraOAuthServer(KeyraClient client, String publishableClientId) {
        this.client = client;
        this.publishableClientId = publishableClientId;
    }

    public VerificationStartResponse createVerification(VerificationStartRequest request) throws IOException {
        return client.verification().createVerification(request);
    }

    public TokenResponse exchangeAuthorizationCode(
            String code, String codeVerifier, String redirectUri) throws IOException {
        return client.auth().exchangeAuthorizationCode(code, codeVerifier, redirectUri, publishableClientId);
    }

    public Map<String, Object> getOAuthUserInfo(String accessToken) throws IOException {
        return client.auth().getOAuthUserInfo(accessToken);
    }

    public VerificationValidationResponse validateVerification(String verificationToken) throws IOException {
        return client.verification().validateVerification(verificationToken, publishableClientId);
    }

    public KeyraClient underlyingClient() {
        return client;
    }
}
