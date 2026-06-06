package ie.keyra.sdk.partner;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public final class PartnerEnrollmentSession {
    @JsonProperty("identityId")
    private String identityId;
    @JsonProperty("enrollmentId")
    private String enrollmentId;
    private String status;
    @JsonProperty("expiresIn")
    private int expiresIn;
    @JsonProperty("enrollmentUrl")
    private String enrollmentUrl;
    @JsonProperty("pollUrl")
    private String pollUrl;

    public String getIdentityId() {
        return identityId;
    }

    public String getEnrollmentId() {
        return enrollmentId;
    }

    public String getStatus() {
        return status;
    }

    public int getExpiresIn() {
        return expiresIn;
    }

    public String getEnrollmentUrl() {
        return enrollmentUrl;
    }

    /** String to encode as a QR code (alias of `enrollmentUrl`). */
    public String getQrCode() {
        return enrollmentUrl;
    }

    public String getPollUrl() {
        return pollUrl;
    }
}
