# Partner 2FA

Add phone approval to **your existing login**. KEYRA does not replace your user database or password flow.

## When to use

- You authenticate users today (email, SSO, LDAP).
- You want a second factor tied to the user's phone / KEYRA trust layer.
- You run this SDK on a **trusted JVM backend**.

## Core concepts

| Term | Meaning |
|------|---------|
| `externalUserId` | Your stable user id (1–128 chars: `A-Za-z0-9._-`) |
| Enrollment | One-time QR + OTP on get-started |
| Challenge | Per sign-in approval |
| `verificationToken` | Short-lived proof of approval — consume once |

## Initialize

```java
import ie.keyra.sdk.KeyraSdk;
import ie.keyra.sdk.KeyraPartnerConfig;
import ie.keyra.sdk.partner.KeyraPartner2FA;

KeyraPartner2FA keyra = KeyraSdk.createKeyraPartner2FA(
        new KeyraPartnerConfig(baseUrl, projectId, clientId, clientSecret));
```

Or construct directly:

```java
KeyraPartner2FA keyra = new KeyraPartner2FA(baseUrl, projectId, clientId, clientSecret);
```

## Enrollment flow

```java
PartnerIdentityStatus status = keyra.get2FAStatus(externalUserId);
if (!status.isEnrolled()) {
    PartnerEnrollmentSession session = keyra.enable2FA(externalUserId, returnUrl);
    String qrPayload = session.getQrCode();       // URL for QR encoder
    String enrollmentId = session.getEnrollmentId();

    // SPA polls your API → pollEnrollment / waitForEnrollment on server
    PartnerEnrollmentPollResult done = keyra.waitForEnrollment(enrollmentId);
}
```

**Terminal states** (`EnrollmentTerminalStatus`): `COMPLETED`, `EXPIRED`, `CANCELLED`, `FAILED`.

**In-progress statuses:** `pending` → `phone_sent` → `verified` → `completed`.

## Verification flow (return login)

```java
PartnerChallengeSession challenge = keyra.startAuthentication(
        externalUserId,
        nonce,      // optional
        returnUrl); // optional HTTPS; same origin as portal callback

String challengeId = challenge.getChallengeId();
String qrPayload = challenge.getQrCode();

PartnerChallengePollResult approved = keyra.waitForChallengeApproval(challengeId);
keyra.consumeChallenge(challengeId, approved.getVerificationToken());
```

## Admin & recovery

| Method | Purpose |
|--------|---------|
| `disable2FA(externalUserId)` | Disable active identity |
| `recoverIdentity(externalUserId)` | Start recovery session |
| `generateRecoveryCodes(externalUserId)` | Issue new recovery codes |

## Production pattern

```text
Browser                    Your JVM API              KeyraPartner2FA
   │                            │                         │
   │ POST /login                │ get2FAStatus            │
   │◄── QR + enrollmentId ──────┤ enable2FA               │
   │ poll GET /enrollment/:id   │ pollEnrollment          │
   │                            │                         │
   │ scan QR (phone)            │                         │──► auth.keyra.ie
   │◄── session cookie ─────────┤ consumeChallenge        │
```

Do **not** embed `clientSecret` in mobile or SPA bundles. See [server-sdk Partner 2FA](../../keyra-server-sdk/docs/partner-2fa/index.md) for enrollment, polling, and return URL deep dives.

## OpenAPI

Partner routes: `simsecure-auth-session/docs/openapi/partner-2fa-v1.yaml`

## API reference

[Method parity table](../api-reference/index.md#partner-2fa-keyrapartner2fa)
