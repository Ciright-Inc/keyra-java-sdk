package ie.keyra.sdk.verification;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Map;

public final class VerificationValidationResponse {
    private boolean valid;
    @JsonProperty("verification_id")
    private String verificationId;
    @JsonProperty("client_id")
    private String clientId;
    @JsonProperty("expires_at")
    private String expiresAt;
    private Map<String, Object> user;
    private String error;

    public boolean isValid() {
        return valid;
    }

    public String getVerificationId() {
        return verificationId;
    }

    public String getClientId() {
        return clientId;
    }

    public String getExpiresAt() {
        return expiresAt;
    }

    public Map<String, Object> getUser() {
        return user;
    }

    public String getError() {
        return error;
    }
}
