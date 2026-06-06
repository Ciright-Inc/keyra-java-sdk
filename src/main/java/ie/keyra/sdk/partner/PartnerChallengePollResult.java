package ie.keyra.sdk.partner;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;

@JsonIgnoreProperties(ignoreUnknown = true)
public final class PartnerChallengePollResult {
    @JsonProperty("challengeId")
    private String challengeId;
    private String status;
    @JsonProperty("identityId")
    private String identityId;
    @JsonProperty("approvedAt")
    private Instant approvedAt;
    @JsonProperty("verificationToken")
    private String verificationToken;
    @JsonProperty("pollAfterMs")
    private Integer pollAfterMs;

    public String getChallengeId() {
        return challengeId;
    }

    public String getStatus() {
        return status;
    }

    public String getIdentityId() {
        return identityId;
    }

    public Instant getApprovedAt() {
        return approvedAt;
    }

    public String getVerificationToken() {
        return verificationToken;
    }

    public Integer getPollAfterMs() {
        return pollAfterMs;
    }
}
