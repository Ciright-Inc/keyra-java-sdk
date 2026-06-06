package ie.keyra.sdk.auth;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Map;
import java.util.Optional;

@JsonIgnoreProperties(ignoreUnknown = true)
public final class TokenResponse {
    @JsonProperty("access_token")
    private String accessToken;

    @JsonProperty("refresh_token")
    private String refreshToken;

    @JsonProperty("id_token")
    private String idToken;

    @JsonProperty("token_type")
    private String tokenType;

    @JsonProperty("expires_in")
    private Long expiresIn;

    private String error;

    @JsonProperty("error_description")
    private String errorDescription;

    /** Present on {@code POST /oauth/token} (authorize/verify flow). */
    private Map<String, Object> user;

    public String getAccessToken() {
        return accessToken;
    }

    public Optional<String> getRefreshToken() {
        return Optional.ofNullable(refreshToken);
    }

    public Optional<String> getIdToken() {
        return Optional.ofNullable(idToken);
    }

    public Optional<String> getTokenType() {
        return Optional.ofNullable(tokenType);
    }

    public Optional<Long> getExpiresIn() {
        return Optional.ofNullable(expiresIn);
    }

    public Optional<String> getError() {
        return Optional.ofNullable(error);
    }

    public Optional<String> getErrorDescription() {
        return Optional.ofNullable(errorDescription);
    }

    public boolean hasOAuthError() {
        return error != null && !error.isBlank();
    }

    public Map<String, Object> getUser() {
        return user;
    }
}
