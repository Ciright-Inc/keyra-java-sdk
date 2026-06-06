package ie.keyra.sdk.verification;

import com.fasterxml.jackson.annotation.JsonProperty;

public final class VerificationStatusResponse {
    @JsonProperty("verification_id")
    private String verificationId;

    private String status;

    @JsonProperty("link_id")
    private String linkId;

    @JsonProperty("link_status")
    private String linkStatus;

    public String getVerificationId() {
        return verificationId;
    }

    public String getStatus() {
        return status;
    }

    public String getLinkId() {
        return linkId;
    }

    public String getLinkStatus() {
        return linkStatus;
    }
}
