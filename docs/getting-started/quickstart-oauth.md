# OAuth verify — 5 minute quick start (Java)

**Audience:** JVM developers using KEYRA as post-login verification UI.

## 1. Install & initialize

```java
import ie.keyra.sdk.KeyraSdk;
import ie.keyra.sdk.KeyraServerConfig;
import ie.keyra.sdk.KeyraOAuthServer;
import ie.keyra.sdk.oauth.Pkce;

KeyraOAuthServer keyra = KeyraSdk.createKeyraServer(
        new KeyraServerConfig(
                System.getenv("KEYRA_AUTH_BACKEND_URL"),
                System.getenv("KEYRA_PUBLISHABLE_CLIENT_ID"),
                System.getenv("KEYRA_CLIENT_SECRET")));

String redirectUri = System.getenv("KEYRA_VERIFY_REDIRECT_URI");
```

Register **exact** `redirectUri` in the developer portal.

## 2. Start verification (after your login)

```java
import ie.keyra.sdk.verification.*;
import java.util.UUID;

Pkce pkce = KeyraSdk.generatePkce();
String state = UUID.randomUUID().toString();

// Store pkce.codeVerifier() + state in SERVER session
VerificationStartRequest req = new VerificationStartRequest();
req.setClientId(System.getenv("KEYRA_PUBLISHABLE_CLIENT_ID"));
req.setRedirectUri(redirectUri);
req.setState(state);
req.setCodeChallenge(pkce.codeChallenge());
req.setCodeChallengeMethod("S256");
req.setMode("popup");
req.setResponseType("code");
req.setScope("openid profile phone");

VerificationStartResponse start = keyra.createVerification(req);
String authorizeUrl = start.getAuthorizeUrl(); // return to browser
```

## 3. Complete callback

```java
import ie.keyra.sdk.auth.TokenResponse;

// Validate state matches session
TokenResponse tokens = keyra.exchangeAuthorizationCode(
        code,
        storedCodeVerifier,
        redirectUri);

var validation = keyra.validateVerification(tokens.getAccessToken());
if (!validation.isValid()) {
    throw new SecurityException("Verification failed");
}

// Mark your session verified; optional: keyra.getOAuthUserInfo(tokens.getAccessToken())
```

Full flow: [OAuth](../oauth/index.md) · [Architecture](../architecture/index.md) · `examples/local-test-app`
