package ie.keyra.sdk.auth;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import ie.keyra.sdk.KeyraClient;
import ie.keyra.sdk.exception.InvalidKeyraCredentialsException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CredentialValidationTest {

    @RegisterExtension
    static WireMockExtension wireMock =
            WireMockExtension.newInstance().options(wireMockConfig().dynamicPort()).build();

    private KeyraClient buildClient() {
        return KeyraClient.builder()
                .baseUrl(wireMock.baseUrl())
                .credentials("cp_test_abc", "sk_test_xyz")
                .autoValidateCredentials(true)
                .build();
    }

    @Test
    void classifiesHttp401AsInvalid() {
        wireMock.stubFor(
                post(urlEqualTo("/token"))
                        .willReturn(
                                aResponse()
                                        .withStatus(401)
                                        .withHeader("Content-Type", "application/json")
                                        .withBody(
                                                "{\"error\":\"invalid_client\","
                                                        + "\"error_description\":\"Unknown client\"}")));

        KeyraClient client = buildClient();
        CredentialValidationResult result = client.validateCredentials();

        assertThat(result.status()).isEqualTo(CredentialValidationResult.Status.INVALID);
        assertThat(result.allowsSdkCalls()).isFalse();
        assertThat(result.error()).contains("invalid_client");
    }

    @Test
    void classifiesInvalidClientBodyAsInvalidEvenOn500() {
        wireMock.stubFor(
                post(urlEqualTo("/token"))
                        .willReturn(
                                aResponse()
                                        .withStatus(500)
                                        .withHeader("Content-Type", "application/json")
                                        .withBody(
                                                "{\"error\":\"invalid_client\","
                                                        + "\"error_description\":\"Key revoked\"}")));

        CredentialValidationResult result = buildClient().validateCredentials();

        assertThat(result.status()).isEqualTo(CredentialValidationResult.Status.INVALID);
        assertThat(result.allowsSdkCalls()).isFalse();
    }

    @Test
    void classifiesServerError500AsAmbiguous() {
        wireMock.stubFor(
                post(urlEqualTo("/token"))
                        .willReturn(
                                aResponse()
                                        .withStatus(500)
                                        .withHeader("Content-Type", "application/json")
                                        .withBody(
                                                "{\"error\":\"server_error\","
                                                        + "\"error_description\":\"Token exchange failed\"}")));

        CredentialValidationResult result = buildClient().validateCredentials();

        assertThat(result.status()).isEqualTo(CredentialValidationResult.Status.AMBIGUOUS);
        assertThat(result.allowsSdkCalls()).isTrue();
    }

    @Test
    void classifiesInvalidGrantAsValid() {
        wireMock.stubFor(
                post(urlEqualTo("/token"))
                        .willReturn(
                                aResponse()
                                        .withStatus(400)
                                        .withHeader("Content-Type", "application/json")
                                        .withBody(
                                                "{\"error\":\"invalid_grant\","
                                                        + "\"error_description\":\"Code expired\"}")));

        CredentialValidationResult result = buildClient().validateCredentials();

        assertThat(result.status()).isEqualTo(CredentialValidationResult.Status.VALID);
        assertThat(result.allowsSdkCalls()).isTrue();
    }

    @Test
    void invalidProbeBlocksAuthorizationCodeExchange() {
        wireMock.stubFor(
                post(urlEqualTo("/token"))
                        .willReturn(
                                aResponse()
                                        .withStatus(401)
                                        .withHeader("Content-Type", "application/json")
                                        .withBody("{\"error\":\"invalid_client\"}")));

        KeyraClient client = buildClient();

        assertThatThrownBy(
                        () ->
                                client.auth()
                                        .exchangeAuthorizationCode(
                                                "real-auth-code",
                                                "verifier",
                                                "http://localhost/callback",
                                                "cp_test_pub"))
                .isInstanceOf(InvalidKeyraCredentialsException.class)
                .hasMessageContaining("Keyra rejected the credentials");

        wireMock.verify(1, postRequestedFor(urlEqualTo("/token")));
        wireMock.verify(0, postRequestedFor(urlEqualTo("/oauth/token")));
    }

    @Test
    void validateCredentialsOnBuildThrowsIfInvalid() {
        wireMock.stubFor(
                post(urlEqualTo("/token"))
                        .willReturn(
                                aResponse()
                                        .withStatus(401)
                                        .withHeader("Content-Type", "application/json")
                                        .withBody("{\"error\":\"invalid_client\"}")));

        assertThatThrownBy(
                        () ->
                                KeyraClient.builder()
                                        .baseUrl(wireMock.baseUrl())
                                        .credentials("cp_test_abc", "sk_test_xyz")
                                        .validateCredentialsOnBuild(true)
                                        .build())
                .isInstanceOf(InvalidKeyraCredentialsException.class)
                .hasMessageContaining("Keyra rejected the credentials");
    }

    @Test
    void strictModeBlocksAmbiguous500Responses() {
        wireMock.stubFor(
                post(urlEqualTo("/token"))
                        .willReturn(
                                aResponse()
                                        .withStatus(500)
                                        .withHeader("Content-Type", "application/json")
                                        .withBody(
                                                "{\"error\":\"server_error\","
                                                        + "\"error_description\":\"Token exchange failed\"}")));

        KeyraClient strict =
                KeyraClient.builder()
                        .baseUrl(wireMock.baseUrl())
                        .credentials("cp_test_abc", "sk_test_xyz")
                        .strictValidation(true)
                        .build();

        assertThatThrownBy(
                        () ->
                                strict.auth()
                                        .exchangeAuthorizationCode(
                                                "real-auth-code",
                                                "verifier",
                                                "http://localhost/callback",
                                                "cp_test_pub"))
                .isInstanceOf(InvalidKeyraCredentialsException.class)
                .hasMessageContaining("strict mode");

        wireMock.verify(1, postRequestedFor(urlEqualTo("/token")));
        wireMock.verify(0, postRequestedFor(urlEqualTo("/oauth/token")));
    }

    @Test
    void requireValidCredentialsThrowsInStrictModeWhenAmbiguous() {
        wireMock.stubFor(
                post(urlEqualTo("/token"))
                        .willReturn(
                                aResponse()
                                        .withStatus(500)
                                        .withHeader("Content-Type", "application/json")
                                        .withBody(
                                                "{\"error\":\"server_error\","
                                                        + "\"error_description\":\"Token exchange failed\"}")));

        KeyraClient strict =
                KeyraClient.builder()
                        .baseUrl(wireMock.baseUrl())
                        .credentials("cp_test_abc", "sk_test_xyz")
                        .strictValidation(true)
                        .build();

        assertThat(strict.isStrictValidationEnabled()).isTrue();
        assertThat(strict.credentialsCurrentlyUsable()).isFalse();
        assertThatThrownBy(strict::requireValidCredentials)
                .isInstanceOf(InvalidKeyraCredentialsException.class);
    }

    @Test
    void cacheReusesSingleProbeAcrossManyCalls() throws Exception {
        wireMock.stubFor(
                post(urlEqualTo("/token"))
                        .willReturn(
                                aResponse()
                                        .withStatus(500)
                                        .withHeader("Content-Type", "application/json")
                                        .withBody(
                                                "{\"error\":\"server_error\","
                                                        + "\"error_description\":\"Token exchange failed\"}")));

        KeyraClient client = buildClient();

        for (int i = 0; i < 5; i++) {
            client.validateCredentials();
        }

        wireMock.verify(1, postRequestedFor(urlEqualTo("/token")));
    }

    // ---------------------------------------------------------------------
    // /v1/keys/introspect — preferred path. The validator tries this first;
    // /token is only used when introspect returns 404 / 405.
    // ---------------------------------------------------------------------

    @Test
    void introspectActiveResponseClassifiesAsValid() {
        wireMock.stubFor(
                post(urlEqualTo("/v1/keys/introspect"))
                        .willReturn(
                                aResponse()
                                        .withStatus(200)
                                        .withHeader("Content-Type", "application/json")
                                        .withBody(
                                                "{\"active\":true,\"clientId\":\"cp_test_abc\","
                                                        + "\"type\":\"secret\",\"environment\":\"sandbox\"}")));

        CredentialValidationResult result = buildClient().validateCredentials();

        assertThat(result.status()).isEqualTo(CredentialValidationResult.Status.VALID);
        assertThat(result.allowsSdkCalls()).isTrue();
        wireMock.verify(1, postRequestedFor(urlEqualTo("/v1/keys/introspect")));
        wireMock.verify(0, postRequestedFor(urlEqualTo("/token")));
    }

    @Test
    void introspectRevokedClassifiesAsInvalidWithoutStrictMode() {
        wireMock.stubFor(
                post(urlEqualTo("/v1/keys/introspect"))
                        .willReturn(
                                aResponse()
                                        .withStatus(403)
                                        .withHeader("Content-Type", "application/json")
                                        .withBody(
                                                "{\"active\":false,\"error\":\"revoked\","
                                                        + "\"error_description\":\"This API key has been revoked\"}")));

        CredentialValidationResult result = buildClient().validateCredentials();

        assertThat(result.status()).isEqualTo(CredentialValidationResult.Status.INVALID);
        assertThat(result.allowsSdkCalls()).isFalse();
        assertThat(result.error()).contains("revoked");
        wireMock.verify(1, postRequestedFor(urlEqualTo("/v1/keys/introspect")));
        wireMock.verify(0, postRequestedFor(urlEqualTo("/token")));
    }

    @Test
    void introspectInvalidClientClassifiesAsInvalid() {
        wireMock.stubFor(
                post(urlEqualTo("/v1/keys/introspect"))
                        .willReturn(
                                aResponse()
                                        .withStatus(401)
                                        .withHeader("Content-Type", "application/json")
                                        .withBody(
                                                "{\"active\":false,\"error\":\"invalid_client\","
                                                        + "\"error_description\":\"Invalid client secret\"}")));

        CredentialValidationResult result = buildClient().validateCredentials();

        assertThat(result.status()).isEqualTo(CredentialValidationResult.Status.INVALID);
        assertThat(result.allowsSdkCalls()).isFalse();
        wireMock.verify(1, postRequestedFor(urlEqualTo("/v1/keys/introspect")));
        wireMock.verify(0, postRequestedFor(urlEqualTo("/token")));
    }

    @Test
    void introspectNotFoundFallsBackToTokenProbe() {
        wireMock.stubFor(
                post(urlEqualTo("/v1/keys/introspect"))
                        .willReturn(
                                aResponse()
                                        .withStatus(404)
                                        .withHeader("Content-Type", "application/json")
                                        .withBody("{\"error\":\"not_found\"}")));
        wireMock.stubFor(
                post(urlEqualTo("/token"))
                        .willReturn(
                                aResponse()
                                        .withStatus(401)
                                        .withHeader("Content-Type", "application/json")
                                        .withBody("{\"error\":\"invalid_client\"}")));

        CredentialValidationResult result = buildClient().validateCredentials();

        assertThat(result.status()).isEqualTo(CredentialValidationResult.Status.INVALID);
        wireMock.verify(1, postRequestedFor(urlEqualTo("/v1/keys/introspect")));
        wireMock.verify(1, postRequestedFor(urlEqualTo("/token")));
    }

    @Test
    void revokedIntrospectBlocksAuthorizationCodeExchangeInDefaultMode() {
        wireMock.stubFor(
                post(urlEqualTo("/v1/keys/introspect"))
                        .willReturn(
                                aResponse()
                                        .withStatus(403)
                                        .withHeader("Content-Type", "application/json")
                                        .withBody(
                                                "{\"active\":false,\"error\":\"revoked\","
                                                        + "\"error_description\":\"Key revoked at developer.keyra.ie\"}")));

        KeyraClient client = buildClient(); // default mode — NOT strict

        assertThatThrownBy(
                        () ->
                                client.auth()
                                        .exchangeAuthorizationCode(
                                                "real-auth-code",
                                                "verifier",
                                                "http://localhost/callback",
                                                "cp_test_pub"))
                .isInstanceOf(InvalidKeyraCredentialsException.class)
                .hasMessageContaining("Keyra rejected the credentials");

        wireMock.verify(1, postRequestedFor(urlEqualTo("/v1/keys/introspect")));
        wireMock.verify(0, postRequestedFor(urlEqualTo("/token")));
        wireMock.verify(0, postRequestedFor(urlEqualTo("/oauth/token")));
    }
}
