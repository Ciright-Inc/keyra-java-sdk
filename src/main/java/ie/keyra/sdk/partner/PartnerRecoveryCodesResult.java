package ie.keyra.sdk.partner;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public final class PartnerRecoveryCodesResult {
    @JsonProperty("identityId")
    private String identityId;

    @JsonProperty("codes")
    private List<String> codes;

    public String getIdentityId() {
        return identityId;
    }

    public List<String> getCodes() {
        return codes;
    }
}

