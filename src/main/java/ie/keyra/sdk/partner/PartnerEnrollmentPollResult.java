package ie.keyra.sdk.partner;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;

@JsonIgnoreProperties(ignoreUnknown = true)
public final class PartnerEnrollmentPollResult {
    @JsonProperty("status")
    private String status;

    @JsonProperty("identityId")
    private String identityId;

    @JsonProperty("identityStatus")
    private String identityStatus;

    @JsonProperty("completedAt")
    private Instant completedAt;

    public String getStatus() {
        return status;
    }

    public String getIdentityId() {
        return identityId;
    }

    public String getIdentityStatus() {
        return identityStatus;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public EnrollmentTerminalStatus terminalStatus() {
        if (status == null) return null;
        String s = status.trim().toLowerCase();
        if ("completed".equals(s)) return EnrollmentTerminalStatus.COMPLETED;
        if ("expired".equals(s)) return EnrollmentTerminalStatus.EXPIRED;
        if ("cancelled".equals(s)) return EnrollmentTerminalStatus.CANCELLED;
        if (identityStatus != null) {
            String is = identityStatus.trim().toLowerCase();
            if ("revoked".equals(is) || "suspended".equals(is)) return EnrollmentTerminalStatus.FAILED;
        }
        return null;
    }
}

