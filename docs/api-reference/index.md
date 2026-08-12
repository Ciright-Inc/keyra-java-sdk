# keyra-java-sdk — API Reference

JVM library for KEYRA verification infrastructure. Use **only on your server** — never expose secret credentials to browsers or mobile clients.

## Installation

```kotlin
implementation("ie.keyra:keyra-java-sdk:1.0.0")
```

```java
import ie.keyra.sdk.KeyraSdk;
import ie.keyra.sdk.KeyraPartnerConfig;
import ie.keyra.sdk.KeyraServerConfig;
import ie.keyra.sdk.partner.KeyraPartner2FA;
import ie.keyra.sdk.KeyraOAuthServer;
import ie.keyra.sdk.oauth.Pkce;
```

## Two integrations

| Integration | Factory | Credentials | Use when |
|-------------|---------|-------------|----------|
| **Partner 2FA** | `KeyraSdk.createKeyraPartner2FA(config)` | `projectId`, secret `clientId` (`cp_*`), `clientSecret` (`sk_*`) | You authenticate users; KEYRA enrolls phone once, approves each sign-in. |
| **Authorize / verify** | `KeyraSdk.createKeyraServer(config)` | Publishable `client_id` in verify bodies; `KeyraServerConfig` also needs secret for HTTP client | Post-login verification (popup or redirect + authorization code). |

Browser UI (QR, enroll, challenge) runs on **get-started**. Your JVM backend orchestrates via this SDK.

---

## Method parity vs `@keyra/typescript-sdk`

### Factories & utilities

| TypeScript (`@keyra/typescript-sdk`) | Java (`keyra-java-sdk`) | Notes |
|----------------------------------|-------------------------|-------|
| `createKeyraPartner2FA(config)` | `KeyraSdk.createKeyraPartner2FA(KeyraPartnerConfig)` | Returns `KeyraPartner2FA` |
| `createKeyraServer({ baseUrl })` | `KeyraSdk.createKeyraServer(KeyraServerConfig)` | Returns `KeyraOAuthServer` |
| `generatePkce()` | `KeyraSdk.generatePkce()` → `Pkce` | Also `Pkce.s256()` |

### Partner 2FA (`KeyraPartner2FA`)

| TypeScript | Java | HTTP |
|------------|------|------|
| `get2FAStatus(externalUserId)` | `get2FAStatus(String)` | `POST /v1/identities/status` |
| `enable2FA(id)` / `enable2FA(id, { returnUrl })` | `enable2FA(id)` / `enable2FA(id, returnUrl)` | `POST /v1/identities/enroll` |
| `pollEnrollment(enrollmentId)` | `pollEnrollment(String)` | `GET /v1/identities/enroll/{id}/status` |
| `waitForEnrollment(id, opts?)` | `waitForEnrollment(id)` / `(id, timeout, interval)` | Poll loop |
| `startAuthentication(id, opts?)` | `startAuthentication(id)` / `(id, nonce)` / `(id, nonce, returnUrl)` | `POST /v1/auth/challenge` |
| `pollChallenge(challengeId)` | `pollChallenge(String)` | `GET /v1/auth/challenge/{id}` |
| `waitForChallengeApproval(id, opts?)` | `waitForChallengeApproval(id)` / with `Duration` args | Poll loop |
| `consumeChallenge(id, token)` | `consumeChallenge(String, String)` | `POST /v1/auth/challenge/{id}/consume` |
| `disable2FA(externalUserId)` | `disable2FA(String)` | `POST /v1/identities/{identityId}/disable` |
| `recoverIdentity(externalUserId)` | `recoverIdentity(String)` | `POST /v1/identities/{id}/recovery/initiate` |
| `generateRecoveryCodes(externalUserId)` | `generateRecoveryCodes(String)` | `POST /v1/identities/{id}/recovery/codes` |

**Response naming:** TypeScript uses `enabled` on status; Java exposes `isEnrolled()` and alias `isEnabled()`. Enrollment/challenge URLs: `getQrCode()` equals `getEnrollmentUrl()` / challenge URL.

### OAuth / verify (`KeyraOAuthServer`)

| TypeScript (`createKeyraServer`) | Java (`KeyraOAuthServer`) | HTTP |
|----------------------------------|---------------------------|------|
| `createVerification(input)` | `createVerification(VerificationStartRequest)` | `POST /verify/start` |
| `exchangeAuthorizationCode(input)` | `exchangeAuthorizationCode(code, verifier, redirectUri)` | `POST /oauth/token` |
| `getOAuthUserInfo(accessToken)` | `getOAuthUserInfo(String)` | `GET /oauth/userinfo` |
| `validateVerification(input)` | `validateVerification(verificationToken)` | `POST /verify/validate` |

Publishable `client_id` is bound on `KeyraOAuthServer` construction — you do not pass it again on `validateVerification` / `exchangeAuthorizationCode`.

### Lower-level facade (`KeyraClient` builder)

For fine-grained control (credential probe, custom transport):

| Surface | Java |
|---------|------|
| `keyra.verification()` | `VerificationApi` — same HTTP as `createVerification` / `validateVerification` |
| `keyra.auth()` | `AuthApi` — token + userinfo |
| `keyra.validateCredentials()` | Optional startup probe |
| N/A in TS factory | `KeyraClient.builder()` — see [sdk-parity](../sdk-parity.md) |

---

## Configuration

### `KeyraPartnerConfig`

| Field | Description |
|-------|-------------|
| `baseUrl` | KEYRA auth API origin, e.g. `https://auth.keyra.ie` |
| `projectId` | Project UUID from developer portal |
| `clientId` | Secret API client ID (`cp_test_…`) |
| `clientSecret` | Secret key (`sk_test_…`) — Bearer `clientId:clientSecret` |

### `KeyraServerConfig`

| Field | Description |
|-------|-------------|
| `baseUrl` | Auth backend origin |
| `clientId` | **Publishable** client ID used in verify-flow JSON bodies |
| `clientSecret` | Secret key for `KeyraClient` HTTP layer (not sent as OAuth `client_id`) |

---

## `externalUserId` (Partner 2FA)

Stable identifier in **your** user system:

- Length: 1–128 characters
- Characters: `A–Z`, `a–z`, `0–9`, `._-`

---

## Errors

| Java | When |
|------|------|
| `KeyraApiException` | Non-2xx HTTP from verify/OAuth APIs — use `getError()`, `getErrorDescription()`, `getStatusCode()` |
| `KeyraAuthenticationException` | Partner API `401` with `invalid_client` |
| `KeyraNetworkException` | Transport failure or timeout (`extends IOException`) |
| `KeyraIdentityException` | `disable2FA` / recovery called with no active identity |
| `KeyraEnrollmentExpiredException` | Enrollment terminal `EXPIRED` |
| `KeyraEnrollmentCancelledException` | User cancelled |
| `KeyraEnrollmentFailedException` | Failed / revoked identity |
| `KeyraChallengeDeniedException` | User declined challenge |
| `KeyraChallengeExpiredException` | Challenge expired |
| `KeyraTimeoutException` | `waitFor*` exceeded timeout |
| `InvalidKeyraCredentialsException` | Credential probe rejected (strict builder mode) |

Partner errors mirror TypeScript `KeyraError` subclasses — see [server-sdk error catalog](../../keyra-server-sdk/docs/api-reference/errors.md).

---

## Related

- [Partner 2FA guide](../partner-2fa/index.md)
- [OAuth guide](../oauth/index.md)
- [SDK parity](../sdk-parity.md)
- Package README: [../../README.md](../../README.md)
