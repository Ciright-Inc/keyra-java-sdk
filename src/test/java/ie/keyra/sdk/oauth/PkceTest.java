package ie.keyra.sdk.oauth;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PkceTest {

    @Test
    void s256_producesChallenge() {
        Pkce pkce = Pkce.s256();
        assertThat(pkce.codeVerifier()).isNotBlank();
        assertThat(pkce.codeChallenge()).isNotBlank();
        assertThat(pkce.codeChallengeMethod()).isEqualTo("S256");
        assertThat(pkce.codeChallenge()).isNotEqualTo(pkce.codeVerifier());
    }
}
