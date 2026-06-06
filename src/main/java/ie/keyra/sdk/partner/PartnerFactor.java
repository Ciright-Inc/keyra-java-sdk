package ie.keyra.sdk.partner;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;

@JsonIgnoreProperties(ignoreUnknown = true)
public final class PartnerFactor {
    private String type;
    @JsonProperty("verifiedAt")
    private Instant verifiedAt;

    public String getType() {
        return type;
    }

    public Instant getVerifiedAt() {
        return verifiedAt;
    }
}
