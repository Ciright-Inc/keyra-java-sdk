package ie.keyra.sdk.partner;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public final class PartnerChallengeSession {
    @JsonProperty("challengeId")
    private String challengeId;
    private String status;
    @JsonProperty("expiresIn")
    private int expiresIn;
    @JsonProperty("challengeUrl")
    private String challengeUrl;
    @JsonProperty("pollAfterMs")
    private int pollAfterMs;
    @JsonProperty("returnUrl")
    private String returnUrl;

    public String getChallengeId() {
        return challengeId;
    }

    public String getStatus() {
        return status;
    }

    public int getExpiresIn() {
        return expiresIn;
    }

    public String getChallengeUrl() {
        return challengeUrl;
    }

    /** String to encode as a QR code (alias of `challengeUrl`). */
    public String getQrCode() {
        return challengeUrl;
    }

    public int getPollAfterMs() {
        return pollAfterMs;
    }

    public String getReturnUrl() {
        return returnUrl;
    }
}
