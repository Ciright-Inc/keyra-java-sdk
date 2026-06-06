package ie.keyra.sdk.verification;

import ie.keyra.sdk.http.KeyraHttpClient;
import ie.keyra.sdk.http.KeyraHttpResponse;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** Backend-first verification APIs. */
public final class VerificationApi {
    private final KeyraHttpClient http;
    private final Runnable preflightCheck;

    public VerificationApi(KeyraHttpClient http, Runnable preflightCheck) {
        this.http = Objects.requireNonNull(http, "http");
        this.preflightCheck = Objects.requireNonNull(preflightCheck, "preflightCheck");
    }

    public VerificationStartResponse createVerification(VerificationStartRequest request) throws IOException {
        preflightCheck.run();
        KeyraHttpResponse response = http.postJsonPublic("/verify/start", request);
        if (!response.isSuccess()) {
            http.throwIfError(response, "POST /verify/start");
        }
        return http.mapper().readValue(response.body(), VerificationStartResponse.class);
    }

    public VerificationStatusResponse getVerificationStatus(String verificationId) throws IOException {
        KeyraHttpResponse response = http.getPublic("/verify/" + verificationId + "/status");
        if (!response.isSuccess()) {
            http.throwIfError(response, "GET /verify/{id}/status");
        }
        return http.mapper().readValue(response.body(), VerificationStatusResponse.class);
    }

    public VerificationValidationResponse validateVerification(String verificationToken, String clientId) throws IOException {
        preflightCheck.run();
        Map<String, String> body = new LinkedHashMap<>();
        body.put("verification_token", verificationToken);
        if (clientId != null && !clientId.trim().isEmpty()) {
            body.put("client_id", clientId.trim());
        }
        KeyraHttpResponse response = http.postJsonPublic("/verify/validate", body);
        if (!response.isSuccess()) {
            http.throwIfError(response, "POST /verify/validate");
        }
        return http.mapper().readValue(response.body(), VerificationValidationResponse.class);
    }
}
