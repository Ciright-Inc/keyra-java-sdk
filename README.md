# Keyra Java SDK

Server-side JVM library for KEYRA **Partner 2FA** and **OAuth authorize/verify**. Use on your backend (Spring Boot, Micronaut, plain Java) for enrollment, challenges, PKCE, and token validation.

KEYRA is a **post-login verification** layer (step-up / device trust), not a replacement for your primary identity provider.

**Full documentation:** [docs/README.md](./docs/README.md)

---

## 30-second decision tree

```text
Which integration do I need?

I already have login (email, password, SSO, …)
  → Partner 2FA
     Enroll phone once · approve every sign-in · secret API key

I want KEYRA to run the verification UI (popup / redirect)
  → OAuth / Authorize
     PKCE · publishable client ID · callback URL
```

| Integration | Credentials | Docs |
|-------------|-------------|------|
| **Partner 2FA** | `projectId` + secret `clientId` + `clientSecret` | [Partner 2FA](./docs/partner-2fa/index.md) |
| **OAuth verify** | Publishable `cp_*` + redirect URI | [OAuth](./docs/oauth/index.md) |

Factories match TypeScript: `KeyraSdk.createKeyraPartner2FA`, `KeyraSdk.createKeyraServer`, `KeyraSdk.generatePkce`. See [SDK parity](./docs/sdk-parity.md).

---

## When to use this SDK

| Use Java SDK | Use `@keyra/web-sdk` instead |
|--------------|------------------------------|
| Browser talks only to **your** API | Browser calls auth backend directly |
| You store PKCE verifier server-side | You accept PKCE in the browser |
| You call `POST /verify/start` | You call `POST /oauth/authorize/init` |

**Recommended production pattern:** your frontend → your Java API → this SDK → `auth.keyra.ie`.

---

## Architecture

```mermaid
sequenceDiagram
  participant Browser
  participant YourApp as Your Java API
  participant SDK as keyra-java-sdk
  participant Auth as auth.keyra.ie
  participant UI as get-started UI

  Browser->>YourApp: POST /login (your auth)
  Browser->>YourApp: POST /verify/start
  YourApp->>SDK: createVerification + PKCE
  SDK->>Auth: POST /verify/start
  Auth-->>SDK: authorize_url
  YourApp-->>Browser: authorize_url
  Browser->>UI: Open authorize_url (popup/redirect)
  UI-->>Browser: code + state (callback)
  Browser->>YourApp: POST /verify/complete
  YourApp->>SDK: exchangeAuthorizationCode
  SDK->>Auth: POST /oauth/token
  YourApp->>SDK: validateVerification
  SDK->>Auth: POST /verify/validate
  YourApp-->>Browser: session / home
```

---

## Prerequisites

1. A project on [developer.keyra.ie](https://developer.keyra.ie) with the credentials below
2. **Redirect URI** registered exactly (e.g. `https://yourapp.com/callback`)
3. **Auth backend** reachable (e.g. `https://auth.keyra.ie` or local `http://localhost:4000`)
4. **Authorize UI** served from get-started (opened via `authorize_url` from `/verify/start`)

---

## Credentials (what to enter where)

The portal shows **three separate values**. They are not interchangeable.

| Portal name | Env / code variable | Format | Used for authorize/verify? |
|-------------|---------------------|--------|----------------------------|
| **Publishable client ID** | `KEYRA_PUBLISHABLE_CLIENT_ID` | `cp_test_…` or `cp_live_…` (publishable row) | **Yes** — all verify-flow API `client_id` fields |
| **Secret client ID** | `KEYRA_CLIENT_ID` | `cp_test_…` or `cp_prod_…` (secret / API row, **different** from publishable) | **No** — not passed to `/verify/start`, `/oauth/token`, or `/verify/validate` |
| **Secret key** | `KEYRA_CLIENT_SECRET` | `sk_test_…` or `sk_prod_…` | **No** — never used in verify-flow HTTP bodies |

### Publishable client ID — required for verification

Use this value everywhere the verify flow sends `client_id`:

- `verification().createVerification()` → `POST /verify/start`
- `auth().exchangeAuthorizationCode(..., publishableClientId)` → `POST /oauth/token`
- `verification().validateVerification(token, publishableClientId)` → `POST /verify/validate`

Safe to expose to your frontend **only if** you proxy verification through your API (recommended). Do not embed it in public pages if the browser never needs it.

### Secret client ID + secret key — Java `KeyraClient` only

`KeyraClient.builder().credentials(secretClientId, secretKey)` expects the **secret client ID** and **secret key** pair from the portal (not the publishable id).

| Purpose | Needs secret pair? |
|---------|-------------------|
| `createVerification` / `exchangeAuthorizationCode` / `validateVerification` | **No** — publishable only |
| Building `KeyraClient` (current SDK) | **Yes** — `credentials(cp_*, sk_*)` is required on the builder |
| `validateCredentials()` on startup (optional) | Uses the secret pair |

For **local dev** against `localhost`, the demo disables strict credential probing so you can focus on the verify flow; you still set both pairs in `.env` because the Spring bean requires them.

### What not to do

| Mistake | Symptom |
|---------|---------|
| Secret client ID on `POST /oauth/token` | `invalid_grant` |
| Secret key (`sk_*`) as `client_id` in any verify call | `invalid_client` |
| Publishable ID in `KeyraClient.builder().credentials()` only, but different publishable on token exchange | `invalid_grant` |
| Same redirect URI typo vs portal | `invalid_redirect_uri` |

### This SDK — env cheat sheet

```bash
KEYRA_AUTH_BACKEND_URL=https://auth.keyra.ie

# REQUIRED for verify flow (POST /verify/start, /oauth/token, /verify/validate)
KEYRA_PUBLISHABLE_CLIENT_ID=cp_test_xxxxxxxx

# REQUIRED to construct KeyraClient (secret row + secret key — NOT used in verify client_id fields)
KEYRA_CLIENT_ID=cp_test_yyyyyyyy
KEYRA_CLIENT_SECRET=sk_test_zzzzzzzz

KEYRA_VERIFY_REDIRECT_URI=https://yourapp.com/callback
```

---

## Install

### Gradle

```kotlin
repositories {
    mavenCentral()
}

dependencies {
    implementation("ie.keyra:keyra-java-sdk:1.0.0")
}
```

### Maven

```xml
<dependency>
  <groupId>ie.keyra</groupId>
  <artifactId>keyra-java-sdk</artifactId>
  <version>1.0.0</version>
</dependency>
```

### Local / composite build

```kotlin
includeBuild("../keyra-java-sdk")
dependencies {
    implementation("ie.keyra:keyra-java-sdk")
}
```

Requires **Java 11+**.

To publish this library to Maven Central, see [PUBLISHING.md](./PUBLISHING.md).

---

## Configuration

```java
import ie.keyra.sdk.KeyraClient;

KeyraClient keyra = KeyraClient.builder()
        .baseUrl(System.getenv("KEYRA_AUTH_BACKEND_URL")) // e.g. https://auth.keyra.ie
        .credentials(
                System.getenv("KEYRA_CLIENT_ID"),      // secret cp_* (optional probe)
                System.getenv("KEYRA_CLIENT_SECRET"))  // sk_*
        .build();
```

| Variable | Credential type | Required? |
|----------|-----------------|-----------|
| `KEYRA_AUTH_BACKEND_URL` | Auth API base URL | Yes |
| `KEYRA_PUBLISHABLE_CLIENT_ID` | **Publishable client ID** | Yes (verify flow) |
| `KEYRA_VERIFY_REDIRECT_URI` | Redirect URI (portal) | Yes |
| `KEYRA_CLIENT_ID` | **Secret client ID** | Yes (build `KeyraClient`) |
| `KEYRA_CLIENT_SECRET` | **Secret key** (`sk_*`) | Yes (build `KeyraClient`) |

See [Credentials (what to enter where)](#credentials-what-to-enter-where) above.

---

## Implementation guide

### Step 0 — Your app login

Authenticate the user with your existing system (session, JWT, etc.). KEYRA verification runs **after** this.

### Step 1 — Start verification (server)

Generate PKCE on the server and call `/verify/start`:

```java
import ie.keyra.sdk.oauth.Pkce;
import ie.keyra.sdk.verification.VerificationStartRequest;
import ie.keyra.sdk.verification.VerificationStartResponse;

Pkce pkce = Pkce.s256();
String state = UUID.randomUUID().toString();

// Store in server session: state, pkce.codeVerifier(), redirectUri
VerificationStartRequest req = new VerificationStartRequest();
req.setClientId(publishableClientId);
req.setRedirectUri(redirectUri);
req.setState(state);
req.setCodeChallenge(pkce.codeChallenge());
req.setCodeChallengeMethod("S256");
req.setMode("popup");           // or "redirect"
req.setResponseType("code");
req.setScope("openid profile phone");

VerificationStartResponse start = keyra.verification().createVerification(req);
String authorizeUrl = start.getAuthorizeUrl(); // open in browser popup/redirect
```

Return `authorizeUrl` and `state` to your frontend. Do **not** expose `codeVerifier` to the browser if you complete the flow on the server.

### Step 2 — User completes authorize UI

The user opens `authorizeUrl` (get-started authorize/verify UI), approves on mobile/QR, and your callback receives `code` and `state` (popup `postMessage` or redirect query string).

### Step 3 — Complete verification (server)

```java
import ie.keyra.sdk.auth.TokenResponse;
import ie.keyra.sdk.verification.VerificationValidationResponse;

// Validate state matches server session
TokenResponse tokens = keyra.auth().exchangeAuthorizationCode(
        code,
        storedCodeVerifier,
        redirectUri,
        publishableClientId);

String accessToken = tokens.getAccessToken();
Map<String, Object> user = tokens.getUser();
if (user == null || user.isEmpty()) {
    user = keyra.auth().getOAuthUserInfo(accessToken);
}

VerificationValidationResponse validation =
        keyra.verification().validateVerification(accessToken, publishableClientId);

if (!validation.isValid()) {
    throw new SecurityException("KEYRA verification failed");
}

// Upgrade your app session: verified = true, attach user/validation
```

### Step 4 — Protected routes

Gate sensitive actions on `validation.isValid()` and your app session. Re-verification is a new `createVerification` call.

---

## API reference

| Entry point | Method | HTTP |
|-------------|--------|------|
| `keyra.verification()` | `createVerification(request)` | `POST /verify/start` |
| `keyra.verification()` | `validateVerification(token, clientId)` | `POST /verify/validate` |
| `keyra.verification()` | `getVerificationStatus(verificationId)` | `GET /verify/{id}/status` (optional polling) |
| `keyra.auth()` | `exchangeAuthorizationCode(code, verifier, redirectUri, publishableClientId)` | `POST /oauth/token` |
| `keyra.auth()` | `getOAuthUserInfo(accessToken)` | `GET /oauth/userinfo` |
| `Pkce.s256()` | `codeVerifier()`, `codeChallenge()`, `codeChallengeMethod()` | local PKCE |
| `keyra` | `validateCredentials()` | credential probe (optional) |

### Errors

`KeyraApiException` includes HTTP status, `error`, `error_description`, and raw body — map these to your API responses.

---

## Spring Boot example (reference)

See **`examples/local-test-app`** — full **login → verify → home**:

- Vanilla JS frontend calls only `/api/*`
- `VerifyFlowController` uses the SDK methods above
- No `@keyra/web-sdk` in the browser

```bash
cd examples/local-test-app
cp .env.example .env
# edit KEYRA_* values
set -a && source .env && set +a
./gradlew bootRun
```

Open [http://localhost:8081](http://localhost:8081). Register redirect URI `http://localhost:8081/callback` in the portal.

Details: [examples/local-test-app/README.md](examples/local-test-app/README.md)

---

## Security checklist

- Never expose `sk_*` secrets or PKCE verifiers to the browser when using server-side completion.
- Only embed **publishable** `cp_*` in frontend config if needed; prefer proxying through your API.
- Always call `validateVerification` on the server before trusting the user for sensitive actions.
- Register every callback URL in the developer portal (scheme, host, port, path must match).
- Use HTTPS in production.

---

## Troubleshooting

| Error | Likely cause |
|-------|----------------|
| `invalid_redirect_uri` | Redirect not registered or mismatch (port/path) |
| `invalid_grant` | Wrong `client_id` on token exchange (use publishable, same as `/verify/start`) |
| `invalid_state` | State not stored or compared on server |
| `verification_not_started` | Session lost between start and complete |
| Missing `authorize_url` | Auth backend or project misconfiguration |

---

## Partner 2FA (your login + KEYRA step-up)

Add KEYRA **enrollment** and **sign-in approval** when your JVM app already authenticates users. The SDK calls partner APIs with your **secret** API key; users complete phone OTP on **get-started** (QR URLs from the API).

| Partner 2FA | Authorize/verify (above) |
|-------------|--------------------------|
| Secret `clientId` + `clientSecret` (Bearer) | Publishable client ID + PKCE |
| `POST /v1/identities/*`, `/v1/auth/challenge` | `POST /verify/start`, `/oauth/token` |

**Node reference:** [@keyra/typescript-sdk Partner 2FA](../keyra-server-sdk/README.md#partner-2fa-your-login--keyra-step-up)  
**OpenAPI:** [partner-2fa-v1.yaml](../simsecure-auth-session/docs/openapi/partner-2fa-v1.yaml)

### SDK enrollment support

| SDK | Enrollment |
|-----|------------|
| **keyra-java-sdk** (this) | `get2FAStatus`, `enable2FA`, `pollEnrollment`, `waitForEnrollment` |
| **@keyra/typescript-sdk** | Same behavior (TypeScript) |
| **@keyra/web-sdk** | Not included — enroll runs on get-started; call this SDK from your JVM API |

### Enrollment flow (first-time setup)

When `get2FAStatus(externalUserId).isEnrolled()` is `false`:

1. **`enable2FA(externalUserId)`** or **`enable2FA(externalUserId, returnUrl)`** → `PartnerEnrollmentSession` with `enrollmentId`, `enrollmentUrl`, `getQrCode()`.
2. Show QR (`getQrCode()` equals `getEnrollmentUrl()`).
3. User completes phone + OTP on get-started (`/enroll/:token?exp=&sig=` — public APIs, not this SDK).
4. **`pollEnrollment(enrollmentId)`** or **`waitForEnrollment(enrollmentId)`** until `terminalStatus() == COMPLETED`.
5. Create your application session; identity status becomes `active` with `phone_otp` factor.

```java
PartnerIdentityStatus status = keyra.get2FAStatus(externalUserId);
if (!status.isEnrolled()) {
    PartnerEnrollmentSession enrollment = keyra.enable2FA(externalUserId);
    String enrollmentId = enrollment.getEnrollmentId();
    String qrPayload = enrollment.getQrCode();

    // Expose QR to client; poll from your REST API (never the secret key in browser)

    PartnerEnrollmentPollResult done = keyra.waitForEnrollment(
            enrollmentId,
            Duration.ofMinutes(10),
            Duration.ofMillis(1500));

    if (done.terminalStatus() != EnrollmentTerminalStatus.COMPLETED) {
        throw new IllegalStateException("Enrollment failed: " + done.getStatus());
    }
}
```

**Terminal states** (`terminalStatus()`): `COMPLETED`, `EXPIRED`, `CANCELLED`, `FAILED`.  
`waitForEnrollment` throws `KeyraEnrollmentExpiredException`, `KeyraEnrollmentCancelledException`, `KeyraEnrollmentFailedException`, or `KeyraTimeoutException`.

**Non-terminal poll statuses:** `pending`, `phone_sent`, `verified`, then `completed`.

After enroll OTP, get-started issues `simsecure_session` on the auth domain (same as Node flow). See server SDK [Enrollment flow](../keyra-server-sdk/README.md#enrollment-flow-first-time-setup).

### Credentials

```bash
KEYRA_BASE_URL=https://auth.keyra.ie
KEYRA_PROJECT_ID=xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx
KEYRA_CLIENT_ID=cp_test_xxxxxxxx      # secret client id (API key row)
KEYRA_CLIENT_SECRET=sk_test_xxxxxxxx  # server only
```

These are **different** from `KEYRA_PUBLISHABLE_CLIENT_ID` used in the authorize/verify flow.

### Quick implementation

```java
import ie.keyra.sdk.partner.KeyraPartner2FA;
import ie.keyra.sdk.partner.PartnerEnrollmentPollResult;
import ie.keyra.sdk.partner.PartnerChallengePollResult;
import ie.keyra.sdk.partner.PartnerIdentityStatus;
import ie.keyra.sdk.partner.EnrollmentTerminalStatus;

KeyraPartner2FA keyra = new KeyraPartner2FA(
        System.getenv("KEYRA_BASE_URL"),
        System.getenv("KEYRA_PROJECT_ID"),
        System.getenv("KEYRA_CLIENT_ID"),
        System.getenv("KEYRA_CLIENT_SECRET"));

String externalUserId = user.getId(); // stable in your system

PartnerIdentityStatus status = keyra.get2FAStatus(externalUserId);

if (!status.isEnrolled()) {
    var enrollment = keyra.enable2FA(externalUserId);
    String qrPayload = enrollment.getQrCode(); // same as enrollmentUrl
    String enrollmentId = enrollment.getEnrollmentId();
    // Return QR to client; poll from your API:
    PartnerEnrollmentPollResult done = keyra.waitForEnrollment(enrollmentId);
    // done.terminalStatus() == COMPLETED
} else {
    var challenge = keyra.startAuthentication(
            externalUserId,
            null,
            "https://your-app.com/auth/keyra/callback");
    String challengeId = challenge.getChallengeId();
    String qrPayload = challenge.getQrCode();
    PartnerChallengePollResult approved = keyra.waitForChallengeApproval(challengeId);
    keyra.consumeChallenge(challengeId, approved.getVerificationToken());
}
```

### Poll helpers

| Method | Use |
|--------|-----|
| `pollEnrollment(enrollmentId)` | Single status read |
| `waitForEnrollment(id)` / `waitForEnrollment(id, timeout, interval)` | Until `COMPLETED` or terminal error |
| `pollChallenge(challengeId)` | Single status read |
| `waitForChallengeApproval(id)` / with timeout | Until `approved` + `verificationToken` |
| `consumeChallenge(challengeId, verificationToken)` | One-time server-side consume |

Terminal enrollment states: `EnrollmentTerminalStatus.COMPLETED`, `EXPIRED`, `CANCELLED`, `FAILED` — thrown as `KeyraEnrollmentExpiredException`, etc.

### KEYRA browser session (fewer OTP prompts)

After the user finishes enrollment or challenge OTP on get-started, the auth backend sets `simsecure_session` and links the partner identity to `auth_users`. The next challenge on the **same hostname** can show **Approve / Decline** without OTP (handled by get-started + public challenge APIs, not this SDK).

Configure on the auth server: `KEYRA_ENROLL_BASE_URL`, `KEYRA_CHALLENGE_BASE_URL` (use LAN IP for mobile dev, not `localhost`).

**Mobile redirect (`returnUrl`):** Optional third argument on `startAuthentication`. After approve/decline on the challenge page, get-started redirects to that HTTPS URL with query `keyra_challenge_status=approved` or `denied`.

### Full API (`KeyraPartner2FA`)

| Method | HTTP |
|--------|------|
| `get2FAStatus(externalUserId)` | `POST /v1/identities/status` |
| `enable2FA(externalUserId)` / `enable2FA(id, returnUrl)` | `POST /v1/identities/enroll` |
| `pollEnrollment` / `waitForEnrollment` | `GET /v1/identities/enroll/{id}/status` |
| `startAuthentication` / `startAuthentication(id, nonce)` / `startAuthentication(id, nonce, returnUrl)` | `POST /v1/auth/challenge` |
| `pollChallenge` / `waitForChallengeApproval` | `GET /v1/auth/challenge/{id}` |
| `consumeChallenge` | `POST /v1/auth/challenge/{id}/consume` |
| `disable2FA`, `recoverIdentity`, `generateRecoveryCodes` | identity admin |

---

## Related SDKs

- **Documentation hub:** [docs/README.md](./docs/README.md) — guides, API parity, FAQ  
- **TypeScript server:** [@keyra/typescript-sdk](../keyra-server-sdk/docs/README.md) — authorize/verify + Partner 2FA for Node  
- **Browser:** [@keyra/web-sdk](../keyra-web-sdk/docs/README.md) — OAuth in the browser; Partner 2FA via proxy  
- **SDK parity:** [docs/sdk-parity.md](./docs/sdk-parity.md) — `KeyraSdk` vs `KeyraClient` builder

## License

MIT
