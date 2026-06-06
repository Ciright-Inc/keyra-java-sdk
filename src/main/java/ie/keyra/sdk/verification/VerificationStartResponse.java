package ie.keyra.sdk.verification;

import com.fasterxml.jackson.annotation.JsonProperty;

public final class VerificationStartResponse {
    @JsonProperty("verification_id")
    private String verificationId;
    private String status;
    @JsonProperty("authorize_url")
    private String authorizeUrl;
    @JsonProperty("expires_in")
    private long expiresIn;

    public String getVerificationId() {
        return verificationId;
    }

    public String getStatus() {
        return status;
    }

    public String getAuthorizeUrl() {
        return authorizeUrl;
    }

    public long getExpiresIn() {
        return expiresIn;
    }
}
