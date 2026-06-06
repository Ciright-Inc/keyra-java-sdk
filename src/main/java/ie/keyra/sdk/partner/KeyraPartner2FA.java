package ie.keyra.sdk.partner;

import ie.keyra.sdk.http.BearerClientCredentials;
import ie.keyra.sdk.http.JdkHttpTransport;
import ie.keyra.sdk.http.KeyraHttpClient;
import ie.keyra.sdk.http.KeyraHttpRequest;
import ie.keyra.sdk.http.KeyraHttpResponse;
import ie.keyra.sdk.http.KeyraHttpTransport;
import ie.keyra.sdk.partner.exception.KeyraChallengeDeniedException;
import ie.keyra.sdk.partner.exception.KeyraChallengeExpiredException;
import ie.keyra.sdk.partner.exception.KeyraEnrollmentCancelledException;
import ie.keyra.sdk.partner.exception.KeyraEnrollmentExpiredException;
import ie.keyra.sdk.partner.exception.KeyraEnrollmentFailedException;
import ie.keyra.sdk.partner.exception.KeyraIdentityException;
import ie.keyra.sdk.partner.exception.KeyraTimeoutException;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.IOException;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** Partner 2FA — project-scoped identities (kid_*) with QR + OTP V1. */
public final class KeyraPartner2FA {
    private final String projectId;
    private final KeyraHttpClient http;

    public KeyraPartner2FA(String baseUrl, String projectId, String clientId, String clientSecret) {
        this.projectId = Objects.requireNonNull(projectId, "projectId");
        BearerClientCredentials credentials = new BearerClientCredentials(clientId, clientSecret);
        KeyraHttpTransport transport = new JdkHttpTransport(baseUrl);
        ObjectMapper mapper =
                new ObjectMapper()
                        .registerModule(new JavaTimeModule())
                        .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        this.http = new KeyraHttpClient(transport, credentials, mapper);
    }

    public PartnerIdentityStatus get2FAStatus(String externalUserId) throws IOException {
        Map<String, String> body = new LinkedHashMap<>();
        body.put("projectId", projectId);
        body.put("externalUserId", externalUserId);
        KeyraHttpResponse response = http.postJsonWithBearer("/v1/identities/status", body);
        if (!response.isSuccess()) {
            http.throwIfPartnerError(response, "POST /v1/identities/status");
        }
        return http.mapper().readValue(response.body(), PartnerIdentityStatus.class);
    }

    public PartnerEnrollmentSession enable2FA(String externalUserId) throws IOException {
        return enable2FA(externalUserId, null);
    }

    public PartnerEnrollmentSession enable2FA(String externalUserId, String returnUrl) throws IOException {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("projectId", projectId);
        body.put("externalUserId", externalUserId);
        if (returnUrl != null && !returnUrl.isBlank()) {
            body.put("returnUrl", returnUrl);
        }
        KeyraHttpResponse response = http.postJsonWithBearer("/v1/identities/enroll", body);
        if (!response.isSuccess()) {
            http.throwIfPartnerError(response, "POST /v1/identities/enroll");
        }
        return http.mapper().readValue(response.body(), PartnerEnrollmentSession.class);
    }

    public PartnerEnrollmentPollResult pollEnrollment(String enrollmentId) throws IOException {
        KeyraHttpRequest req =
                KeyraHttpRequest.builder("GET", "/v1/identities/enroll/" + enrollmentId + "/status")
                        .header("Authorization", http.credentials().authorizationHeaderValue())
                        .header("Accept", "application/json")
                        .build();
        KeyraHttpResponse response = http.execute(req);
        if (!response.isSuccess()) {
            http.throwIfPartnerError(response, "GET /v1/identities/enroll/{id}/status");
        }
        return http.mapper().readValue(response.body(), PartnerEnrollmentPollResult.class);
    }

    public PartnerEnrollmentPollResult waitForEnrollment(String enrollmentId) throws IOException {
        return waitForEnrollment(enrollmentId, Duration.ofMinutes(10), Duration.ofMillis(1500));
    }

    public PartnerEnrollmentPollResult waitForEnrollment(
            String enrollmentId, Duration timeout, Duration interval) throws IOException {
        long deadline = System.currentTimeMillis() + timeout.toMillis();
        while (System.currentTimeMillis() < deadline) {
            PartnerEnrollmentPollResult r = pollEnrollment(enrollmentId);
            EnrollmentTerminalStatus term = r.terminalStatus();
            if (term == EnrollmentTerminalStatus.COMPLETED) return r;
            if (term == EnrollmentTerminalStatus.EXPIRED) throw new KeyraEnrollmentExpiredException();
            if (term == EnrollmentTerminalStatus.CANCELLED) throw new KeyraEnrollmentCancelledException();
            if (term == EnrollmentTerminalStatus.FAILED) throw new KeyraEnrollmentFailedException();
            sleep(interval);
        }
        throw new KeyraTimeoutException("Enrollment timed out");
    }

    public PartnerChallengeSession startAuthentication(String externalUserId) throws IOException {
        return startAuthentication(externalUserId, null, null);
    }

    public PartnerChallengeSession startAuthentication(String externalUserId, String nonce) throws IOException {
        return startAuthentication(externalUserId, nonce, null);
    }

    public PartnerChallengeSession startAuthentication(
            String externalUserId, String nonce, String returnUrl) throws IOException {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("projectId", projectId);
        body.put("externalUserId", externalUserId);
        if (nonce != null && !nonce.isBlank()) {
            body.put("nonce", nonce);
        }
        if (returnUrl != null && !returnUrl.isBlank()) {
            body.put("returnUrl", returnUrl);
        }
        KeyraHttpResponse response = http.postJsonWithBearer("/v1/auth/challenge", body);
        if (!response.isSuccess()) {
            http.throwIfPartnerError(response, "POST /v1/auth/challenge");
        }
        return http.mapper().readValue(response.body(), PartnerChallengeSession.class);
    }

    public PartnerChallengePollResult pollChallenge(String challengeId) throws IOException {
        KeyraHttpRequest req =
                KeyraHttpRequest.builder("GET", "/v1/auth/challenge/" + challengeId)
                        .header("Authorization", http.credentials().authorizationHeaderValue())
                        .header("Accept", "application/json")
                        .build();
        KeyraHttpResponse response = http.execute(req);
        if (!response.isSuccess()) {
            http.throwIfPartnerError(response, "GET /v1/auth/challenge/{id}");
        }
        return http.mapper().readValue(response.body(), PartnerChallengePollResult.class);
    }

    public PartnerChallengePollResult waitForChallengeApproval(String challengeId) throws IOException {
        return waitForChallengeApproval(challengeId, Duration.ofMinutes(2), Duration.ofMillis(1500));
    }

    public PartnerChallengePollResult waitForChallengeApproval(
            String challengeId, Duration timeout, Duration interval) throws IOException {
        long deadline = System.currentTimeMillis() + timeout.toMillis();
        long pollAfterMs = interval.toMillis();

        while (System.currentTimeMillis() < deadline) {
            PartnerChallengePollResult r = pollChallenge(challengeId);
            if ("approved".equalsIgnoreCase(r.getStatus()) && r.getVerificationToken() != null
                    && !r.getVerificationToken().isBlank()) {
                return r;
            }
            if ("denied".equalsIgnoreCase(r.getStatus())) throw new KeyraChallengeDeniedException();
            if ("expired".equalsIgnoreCase(r.getStatus())) throw new KeyraChallengeExpiredException();
            if (r.getPollAfterMs() != null && r.getPollAfterMs() > 0) {
                pollAfterMs = r.getPollAfterMs();
            }
            sleep(Duration.ofMillis(pollAfterMs));
        }
        throw new KeyraTimeoutException("Challenge approval timed out");
    }

    public PartnerConsumeChallengeResult consumeChallenge(String challengeId, String verificationToken) throws IOException {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("verificationToken", verificationToken);
        KeyraHttpResponse response =
                http.postJsonWithBearer("/v1/auth/challenge/" + challengeId + "/consume", body);
        if (!response.isSuccess()) {
            http.throwIfPartnerError(response, "POST /v1/auth/challenge/{id}/consume");
        }
        return http.mapper().readValue(response.body(), PartnerConsumeChallengeResult.class);
    }

    public void disable2FA(String externalUserId) throws IOException {
        PartnerIdentityStatus status = get2FAStatus(externalUserId);
        if (status.getIdentityId() == null || status.getIdentityId().isBlank()) {
            throw new KeyraIdentityException("No identity to disable");
        }
        KeyraHttpResponse response =
                http.postJsonWithBearer(
                        "/v1/identities/" + status.getIdentityId() + "/disable", Map.of());
        if (!response.isSuccess()) {
            http.throwIfPartnerError(response, "POST /v1/identities/{id}/disable");
        }
    }

    public PartnerRecoverySession recoverIdentity(String externalUserId) throws IOException {
        PartnerIdentityStatus status = get2FAStatus(externalUserId);
        if (status.getIdentityId() == null || status.getIdentityId().isBlank()) {
            throw new KeyraIdentityException("No active identity");
        }
        KeyraHttpResponse response =
                http.postJsonWithBearer("/v1/identities/" + status.getIdentityId() + "/recovery/initiate", Map.of());
        if (!response.isSuccess()) {
            http.throwIfPartnerError(response, "POST /v1/identities/{id}/recovery/initiate");
        }
        return http.mapper().readValue(response.body(), PartnerRecoverySession.class);
    }

    public PartnerRecoveryCodesResult generateRecoveryCodes(String externalUserId) throws IOException {
        PartnerIdentityStatus status = get2FAStatus(externalUserId);
        if (status.getIdentityId() == null || status.getIdentityId().isBlank()) {
            throw new KeyraIdentityException("No active identity");
        }
        KeyraHttpResponse response =
                http.postJsonWithBearer("/v1/identities/" + status.getIdentityId() + "/recovery/codes", Map.of());
        if (!response.isSuccess()) {
            http.throwIfPartnerError(response, "POST /v1/identities/{id}/recovery/codes");
        }
        return http.mapper().readValue(response.body(), PartnerRecoveryCodesResult.class);
    }

    private static void sleep(Duration duration) {
        try {
            Thread.sleep(Math.max(0L, duration.toMillis()));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
