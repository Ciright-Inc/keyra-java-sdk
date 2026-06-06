# Partner 2FA — 5 minute quick start (Java)

**Audience:** Backend developers with existing login  
**Copy-paste ready** — adjust env and `externalUserId`.

## 1. Install & initialize

```java
import ie.keyra.sdk.KeyraSdk;
import ie.keyra.sdk.KeyraPartnerConfig;
import ie.keyra.sdk.partner.KeyraPartner2FA;

KeyraPartner2FA keyra = KeyraSdk.createKeyraPartner2FA(
        new KeyraPartnerConfig(
                System.getenv("KEYRA_BASE_URL"),
                System.getenv("KEYRA_PROJECT_ID"),
                System.getenv("KEYRA_CLIENT_ID"),
                System.getenv("KEYRA_CLIENT_SECRET")));
```

## 2. First enrollment (new user)

```java
import ie.keyra.sdk.partner.*;
import java.io.IOException;

String externalUserId = "user-42"; // stable id in your system

PartnerIdentityStatus status = keyra.get2FAStatus(externalUserId);
if (!status.isEnrolled()) {
    PartnerEnrollmentSession enrollment =
            keyra.enable2FA(externalUserId, "https://yourapp.com/auth/enroll-done");

    // Return to browser: enrollment.getEnrollmentId(), enrollment.getQrCode()
    PartnerEnrollmentPollResult done = keyra.waitForEnrollment(enrollment.getEnrollmentId());

    if (done.terminalStatus() != EnrollmentTerminalStatus.COMPLETED) {
        throw new IllegalStateException("Enrollment ended: " + done.getStatus());
    }
}

// Create YOUR session cookie / JWT here
```

> **Production:** Do not block an HTTP request on `waitForEnrollment` for minutes. Expose `pollEnrollment` via your REST API and let the SPA poll. See [Partner 2FA](../partner-2fa/index.md).

## 3. Returning user verification

```java
PartnerChallengeSession challenge = keyra.startAuthentication(
        externalUserId,
        null,
        "https://yourapp.com/auth/keyra-verify");

// Return challenge.getChallengeId(), challenge.getQrCode() to browser

PartnerChallengePollResult approved =
        keyra.waitForChallengeApproval(challenge.getChallengeId());

keyra.consumeChallenge(challenge.getChallengeId(), approved.getVerificationToken());

// Create YOUR session
```

## 4. Route sketch

| Route | Action |
|-------|--------|
| `POST /login` | Your auth → `get2FAStatus` → enroll or challenge |
| `GET /auth/enrollment/{id}/status` | `pollEnrollment` for SPA |
| `GET /auth/challenge/{id}/status` | `pollChallenge` for SPA |
| `POST /auth/challenge/consume` | `consumeChallenge` + your session |

Full flow: [Partner 2FA](../partner-2fa/index.md) · [Architecture](../architecture/index.md)
