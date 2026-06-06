# OAuth / Authorize–Verify (Java)

OAuth 2.0 with PKCE for **post-login verification**. KEYRA hosts the UI on get-started; your JVM server exchanges the code and validates the token.

Use this when KEYRA runs the verification UI — not when you manage enrollment/challenge QR yourself ([Partner 2FA](../partner-2fa/index.md)).

| Integration | Credentials | SDK entry |
|-------------|-------------|-----------|
| Partner 2FA | Secret `clientId` + `sk_*` + `projectId` | `KeyraSdk.createKeyraPartner2FA()` |
| Authorize / Verify | Publishable `cp_*` on verify bodies | `KeyraSdk.createKeyraServer()` + `KeyraSdk.generatePkce()` |

---

## Credentials (three portal values)

The developer portal shows **three** values. They are not interchangeable.

| Portal name | Env variable | Used in verify flow? |
|-------------|--------------|----------------------|
| **Publishable client ID** | `KEYRA_PUBLISHABLE_CLIENT_ID` | **Yes** — `client_id` on `/verify/start`, `/oauth/token`, `/verify/validate` |
| **Secret client ID** | `KEYRA_CLIENT_ID` | **No** as OAuth `client_id` — required to build `KeyraClient` |
| **Secret key** | `KEYRA_CLIENT_SECRET` | **No** in verify JSON — HTTP client credential only |

```bash
KEYRA_AUTH_BACKEND_URL=https://auth.keyra.ie
KEYRA_PUBLISHABLE_CLIENT_ID=cp_test_xxxxxxxx
KEYRA_VERIFY_REDIRECT_URI=https://yourapp.com/callback
KEYRA_CLIENT_ID=cp_test_yyyyyyyy
KEYRA_CLIENT_SECRET=sk_test_zzzzzzzz
```

---

## Setup

```java
KeyraOAuthServer keyra = KeyraSdk.createKeyraServer(
        new KeyraServerConfig(
                System.getenv("KEYRA_AUTH_BACKEND_URL"),
                System.getenv("KEYRA_PUBLISHABLE_CLIENT_ID"),
                System.getenv("KEYRA_CLIENT_SECRET")));

String redirectUri = System.getenv("KEYRA_VERIFY_REDIRECT_URI");
```

| Method | HTTP |
|--------|------|
| `createVerification(request)` | `POST /verify/start` |
| `exchangeAuthorizationCode(code, verifier, redirectUri)` | `POST /oauth/token` |
| `getOAuthUserInfo(accessToken)` | `GET /oauth/userinfo` |
| `validateVerification(token)` | `POST /verify/validate` |

---

## Verification flow

| Step | Where | Action |
|------|--------|--------|
| 1 | Your API | User completes **your** login |
| 2 | Your API | `KeyraSdk.generatePkce()` + UUID `state`; store verifier + state in **server session** |
| 3 | Your API | `createVerification` → return `authorizeUrl` |
| 4 | Browser | Open authorize URL (popup / redirect) |
| 5 | Browser → API | Callback with `code` + `state` |
| 6 | Your API | Match `state`; `exchangeAuthorizationCode` |
| 7 | Your API | `validateVerification` → require `isValid()` |
| 8 | Your API | Mark session verified |

### Start verification

```java
Pkce pkce = KeyraSdk.generatePkce();
String state = UUID.randomUUID().toString();

VerificationStartRequest req = new VerificationStartRequest();
req.setClientId(publishableClientId);
req.setRedirectUri(redirectUri);
req.setState(state);
req.setCodeChallenge(pkce.codeChallenge());
req.setCodeChallengeMethod("S256");
req.setMode("popup");
req.setScope("openid profile phone");

VerificationStartResponse start = keyra.createVerification(req);
```

### Complete verification

```java
TokenResponse tokens = keyra.exchangeAuthorizationCode(code, verifier, redirectUri);
if (!keyra.validateVerification(tokens.getAccessToken()).isValid()) {
    throw new SecurityException("KEYRA verification failed");
}
```

Use the **same publishable** client id for start, token, and validate.

---

## PKCE

`KeyraSdk.generatePkce()` returns `Pkce` with:

- `codeVerifier()` — store server-side only
- `codeChallenge()` — SHA-256 base64url
- `codeChallengeMethod()` — `"S256"`

---

## Suggested routes

| Route | Handler |
|-------|---------|
| `POST /api/login` | Your authentication |
| `POST /api/verify/start` | PKCE + `createVerification` |
| `POST /api/verify/complete` | Exchange + `validateVerification` |
| `GET /callback` | SPA forwards `code`+`state` |

Demo: `examples/local-test-app` on port **8081**.

---

## Browser alternative

If the browser should own popup/redirect without your JVM completing token exchange, use [@keyra/web-sdk](../../keyra-web-sdk/docs/oauth/index.md) and still **validate on the JVM**.

---

## Related

- [server-sdk OAuth guide](../../keyra-server-sdk/docs/oauth/index.md)
- [Architecture](../architecture/index.md)
- [FAQ](../faq.md)
