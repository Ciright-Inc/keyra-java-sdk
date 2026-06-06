package ie.keyra.sdk.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import ie.keyra.sdk.exception.KeyraApiException;
import ie.keyra.sdk.http.KeyraHttpRequest;
import ie.keyra.sdk.http.KeyraHttpResponse;
import ie.keyra.sdk.http.KeyraHttpClient;

import java.io.IOException;
import java.util.Map;
import java.util.Objects;

/** OAuth authorize/verify token exchange and userinfo. */
public final class AuthApi {
    private final KeyraHttpClient http;
    private final Runnable preflightCheck;

    public AuthApi(KeyraHttpClient http) {
        this(http, () -> {});
    }

    public AuthApi(KeyraHttpClient http, Runnable preflightCheck) {
        this.http = Objects.requireNonNull(http, "http");
        this.preflightCheck = Objects.requireNonNull(preflightCheck, "preflightCheck");
    }

    /**
     * Exchange an OAuth authorization code from the authorize/verify UI (PKCE).
     *
     * <p>Uses {@code POST /oauth/token} with the publishable {@code client_id} used at
     * {@code POST /verify/start}.
     */
    public TokenResponse exchangeAuthorizationCode(
            String code, String codeVerifier, String redirectUri, String publishableClientId) throws IOException {
        preflightCheck.run();
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(codeVerifier, "codeVerifier");
        Objects.requireNonNull(redirectUri, "redirectUri");
        Objects.requireNonNull(publishableClientId, "publishableClientId");
        AuthorizationCodeExchangeRequest body = new AuthorizationCodeExchangeRequest();
        body.setCode(code.trim());
        body.setCodeVerifier(codeVerifier.trim());
        body.setRedirectUri(redirectUri.trim());
        body.setClientId(publishableClientId.trim());
        KeyraHttpResponse response = http.postJsonPublic("/oauth/token", body);
        ObjectMapper mapper = http.mapper();
        TokenResponse tokenResponse = mapper.readValue(response.body(), TokenResponse.class);
        if (response.isSuccess()) {
            if (tokenResponse.hasOAuthError()) {
                throw new KeyraApiException(
                        response.statusCode(),
                        tokenResponse.getError().orElse(null),
                        tokenResponse.getErrorDescription().orElse(null),
                        response.body(),
                        "OAuth token exchange returned error");
            }
            return tokenResponse;
        }
        http.throwIfError(response, "POST /oauth/token");
        return tokenResponse;
    }

    /** User claims for an access token issued by {@code POST /oauth/token}. */
    public Map<String, Object> getOAuthUserInfo(String accessToken) throws IOException {
        preflightCheck.run();
        Objects.requireNonNull(accessToken, "accessToken");
        String trimmed = accessToken.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("accessToken must not be blank");
        }
        KeyraHttpRequest req =
                KeyraHttpRequest.builder("GET", "/oauth/userinfo")
                        .header("Authorization", "Bearer " + trimmed)
                        .header("Accept", "application/json")
                        .build();
        KeyraHttpResponse response = http.execute(req);
        if (!response.isSuccess()) {
            http.throwIfError(response, "GET /oauth/userinfo");
        }
        return http.readJsonMap(response);
    }
}
