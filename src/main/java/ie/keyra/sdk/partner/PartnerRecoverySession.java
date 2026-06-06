package ie.keyra.sdk.partner;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public final class PartnerRecoverySession {
    @JsonProperty("recoverySessionId")
    private String recoverySessionId;

    @JsonProperty("recoveryUrl")
    private String recoveryUrl;

    @JsonProperty("expiresIn")
    private int expiresIn;

    public String getRecoverySessionId() {
        return recoverySessionId;
    }

    public String getRecoveryUrl() {
        return recoveryUrl;
    }

    public int getExpiresIn() {
        return expiresIn;
    }
}

