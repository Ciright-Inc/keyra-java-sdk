package ie.keyra.sdk.auth;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import ie.keyra.sdk.KeyraClient;
import ie.keyra.sdk.exception.KeyraApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import java.util.Map;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AuthApiContractTest {

    @RegisterExtension
    static WireMockExtension wireMock = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    private KeyraClient client;

    @BeforeEach
    void setUp() {
        client =
                KeyraClient.builder()
                        .baseUrl(wireMock.baseUrl())
                        .credentials("cp_test_abc123", "sk_test_secretvalue")
                        .build();
    }

    @Test
    void exchangeAuthorizationCode_success() throws Exception {
        wireMock.stubFor(
                post(urlEqualTo("/oauth/token"))
                        .withRequestBody(matchingJsonPath("$.code", equalTo("auth-code-1")))
                        .willReturn(
                                aResponse()
                                        .withStatus(200)
                                        .withHeader("Content-Type", "application/json")
                                        .withBody(
                                                "{\"access_token\":\"at_1\",\"token_type\":\"Bearer\","
                                                        + "\"expires_in\":3600,"
                                                        + "\"user\":{\"id\":1,\"phone\":\"+353871234567\"}}")));

        TokenResponse tokens =
                client.auth().exchangeAuthorizationCode(
                        "auth-code-1", "verifier-xyz", "http://localhost/callback", "cp_test_pub");

        assertThat(tokens.getAccessToken()).isEqualTo("at_1");
        assertThat(tokens.getUser()).containsEntry("phone", "+353871234567");
    }

    @Test
    void exchangeAuthorizationCode_invalidGrant() {
        wireMock.stubFor(
                post(urlEqualTo("/oauth/token"))
                        .willReturn(
                                aResponse()
                                        .withStatus(400)
                                        .withHeader("Content-Type", "application/json")
                                        .withBody("{\"error\":\"invalid_grant\"}")));

        assertThatThrownBy(
                        () ->
                                client.auth()
                                        .exchangeAuthorizationCode(
                                                "used", "verifier", "http://localhost/callback", "cp_test_pub"))
                .isInstanceOf(KeyraApiException.class)
                .satisfies(
                        ex -> assertThat(((KeyraApiException) ex).getStatusCode()).isEqualTo(400));
    }

    @Test
    void getOAuthUserInfo_success() throws Exception {
        wireMock.stubFor(
                get(urlEqualTo("/oauth/userinfo"))
                        .withHeader("Authorization", equalTo("Bearer at_xyz"))
                        .willReturn(
                                aResponse()
                                        .withStatus(200)
                                        .withHeader("Content-Type", "application/json")
                                        .withBody("{\"id\":1,\"phone\":\"+353871234567\"}")));

        Map<String, Object> claims = client.auth().getOAuthUserInfo("at_xyz");

        assertThat(claims).containsEntry("phone", "+353871234567");
    }
}
