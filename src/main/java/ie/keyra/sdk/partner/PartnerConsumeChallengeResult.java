package ie.keyra.sdk.partner;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public final class PartnerConsumeChallengeResult {
    @JsonProperty("consumed")
    private boolean consumed;

    @JsonProperty("challengeId")
    private String challengeId;

    @JsonProperty("identityId")
    private String identityId;

    public boolean isConsumed() {
        return consumed;
    }

    public String getChallengeId() {
        return challengeId;
    }

    public String getIdentityId() {
        return identityId;
    }
}

