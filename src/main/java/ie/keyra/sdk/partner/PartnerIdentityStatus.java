package ie.keyra.sdk.partner;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public final class PartnerIdentityStatus {
    private boolean enrolled;
    @JsonProperty("identityId")
    private String identityId;
    private String status;
    private List<PartnerFactor> factors;
    @JsonProperty("enrolledAt")
    private Instant enrolledAt;

    public boolean isEnrolled() {
        return enrolled;
    }

    /** Alias for `enrolled` (DX). */
    public boolean isEnabled() {
        return enrolled;
    }

    public String getIdentityId() {
        return identityId;
    }

    public String getStatus() {
        return status;
    }

    public List<PartnerFactor> getFactors() {
        return factors;
    }

    public Instant getEnrolledAt() {
        return enrolledAt;
    }
}
