package ie.keyra.sdk.partner;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import ie.keyra.sdk.exception.KeyraApiException;
import ie.keyra.sdk.partner.exception.KeyraAuthenticationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class KeyraPartner2FAErrorTest {

    @RegisterExtension
    static WireMockExtension wireMock = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    @Test
    void get2FAStatus_invalidClient_mapsToAuthenticationException() {
        wireMock.stubFor(
                post(urlEqualTo("/v1/identities/status"))
                        .willReturn(
                                aResponse()
                                        .withStatus(401)
                                        .withHeader("Content-Type", "application/json")
                                        .withBody(
                                                "{\"error\":\"invalid_client\",\"message\":\"Invalid API credentials\"}")));

        KeyraPartner2FA partner =
                new KeyraPartner2FA(
                        wireMock.baseUrl(), "proj-1", "cp_test_bad", "sk_test_bad");

        assertThatThrownBy(() -> partner.get2FAStatus("user-1"))
                .isInstanceOf(KeyraAuthenticationException.class)
                .hasMessage("Invalid API credentials");
    }

    @Test
    void enable2FA_alreadyEnrolled_surfacesApiExceptionWithCode() {
        wireMock.stubFor(
                post(urlEqualTo("/v1/identities/enroll"))
                        .willReturn(
                                aResponse()
                                        .withStatus(409)
                                        .withHeader("Content-Type", "application/json")
                                        .withBody(
                                                "{\"error\":\"already_enrolled\",\"message\":\"Identity is already active\"}")));

        KeyraPartner2FA partner =
                new KeyraPartner2FA(
                        wireMock.baseUrl(), "proj-1", "cp_test_ok", "sk_test_ok");

        assertThatThrownBy(() -> partner.enable2FA("user-1"))
                .isInstanceOf(KeyraApiException.class)
                .satisfies(
                        ex -> {
                            KeyraApiException api = (KeyraApiException) ex;
                            assertThat(api.getStatusCode()).isEqualTo(409);
                            assertThat(api.getError()).contains("already_enrolled");
                            assertThat(api.getErrorDescription()).contains("Identity is already active");
                        });
    }
}
