package ie.keyra.sdk.http;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BearerClientCredentialsTest {

    @Test
    void authorizationHeaderValue() {
        BearerClientCredentials creds = new BearerClientCredentials("cp_test_abc", "sk_test_secret");
        assertThat(creds.authorizationHeaderValue())
                .isEqualTo("Bearer cp_test_abc:sk_test_secret");
    }

    @Test
    void parseAuthorizationHeader() {
        BearerClientCredentials creds =
                BearerClientCredentials.parseAuthorizationHeader(
                        "Bearer cp_test_x:sk_test_y:withcolon");
        assertThat(creds.clientId()).isEqualTo("cp_test_x");
        assertThat(creds.clientSecret()).isEqualTo("sk_test_y:withcolon");
    }

    @Test
    void allowsColonInSecret() {
        BearerClientCredentials creds = new BearerClientCredentials("cp_test_a", "sk_test_part:extra");
        assertThat(creds.clientSecret()).isEqualTo("sk_test_part:extra");
    }
}
