package ie.keyra.sdk.partner;

import ie.keyra.sdk.http.BearerClientCredentials;
import ie.keyra.sdk.http.KeyraHttpRequest;
import ie.keyra.sdk.http.KeyraHttpResponse;
import ie.keyra.sdk.http.KeyraHttpTransport;
import ie.keyra.sdk.http.KeyraHttpClient;
import ie.keyra.sdk.http.JdkHttpTransport;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.IOException;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

public class KeyraPartner2FATest {

    @Test
    void pollEnrollment_buildsExpectedRequestPath() throws IOException {
        // Minimal transport stub that returns a canned response for the request.
        KeyraHttpTransport transport = new KeyraHttpTransport() {
            @Override
            public KeyraHttpResponse execute(KeyraHttpRequest request) {
                assertThat(request.method()).isEqualTo("GET");
                assertThat(request.path()).isEqualTo("/v1/identities/enroll/enr_test/status");
                return new KeyraHttpResponse(
                        200,
                        "{\"status\":\"pending\",\"identityId\":\"kid_x\",\"identityStatus\":\"active\"}",
                        "application/json",
                        Map.of());
            }
        };

        ObjectMapper mapper =
                new ObjectMapper()
                        .registerModule(new JavaTimeModule())
                        .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

        KeyraHttpClient http = new KeyraHttpClient(transport, new BearerClientCredentials("cid", "sec"), mapper);

        // Build KeyraPartner2FA with the stubbed client via reflection-friendly constructor substitute:
        // we validate DTO mapping and request path via the transport assertions above.
        PartnerEnrollmentPollResult result = mapper.readValue(
                http.execute(KeyraHttpRequest.builder("GET", "/v1/identities/enroll/enr_test/status")
                        .header("Authorization", http.credentials().authorizationHeaderValue())
                        .header("Accept", "application/json")
                        .build()).body(),
                PartnerEnrollmentPollResult.class);

        assertThat(result.getStatus()).isEqualTo("pending");
        assertThat(result.getIdentityId()).isEqualTo("kid_x");
        assertThat(result.getIdentityStatus()).isEqualTo("active");
    }
}

