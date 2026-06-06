# Frequently asked questions (Java SDK)

Answers for `ie.keyra:keyra-java-sdk`. See also [Partner 2FA](./partner-2fa/index.md), [OAuth](./oauth/index.md), and [server-sdk FAQ](../../keyra-server-sdk/docs/faq.md).

---

### 1. What is keyra-java-sdk?

A JVM library for **server-side** KEYRA: Partner 2FA (enrollment + challenge) and OAuth authorize/verify (PKCE). It is not an Android/WebView UI kit.

### 2. When should I use Partner 2FA vs OAuth verify?

**Partner 2FA** when you control login UI and show your own QR after password/SSO. **OAuth verify** when KEYRA hosts the authorize UI (`KeyraSdk.createKeyraServer` + publishable `cp_*`).

### 3. Can I call the SDK from Android or Kotlin Multiplatform?

Only from a **trusted backend** you control. Do not ship `clientSecret` in mobile apps. Mobile apps call **your API**; your API uses this SDK.

### 4. Why do factory names match TypeScript?

`KeyraSdk.createKeyraPartner2FA`, `createKeyraServer`, and `generatePkce` align with `@keyra/typescript-sdk` so docs and code reviews transfer across stacks.

### 5. What is the difference between `KeyraSdk` and `KeyraClient.builder()`?

`KeyraSdk` is the parity entry point. `KeyraClient.builder()` adds credential validation, custom HTTP transport, and split `auth()` / `verification()` APIs. See [sdk-parity.md](./sdk-parity.md).

### 6. What Java version is required?

Java **11+** (records-friendly runtimes; SDK targets modern LTS).

### 7. How do I add the dependency in Spring Boot?

`implementation("ie.keyra:keyra-java-sdk:0.1.0")` in Gradle, or composite `includeBuild` during local development.

### 8. Why does OAuth need both publishable and secret credentials?

`KeyraServerConfig` builds an HTTP client that may probe credentials; verify-flow **JSON** uses only publishable `client_id`. Secret row must not appear on `/oauth/token` as `client_id`.

### 9. What is `externalUserId`?

Your stable user identifier (1–128 chars: letters, digits, `._-`). Same value for status, enroll, and challenge.

### 10. Can I use email as `externalUserId`?

Only if email never changes. Prefer internal UUID to avoid orphaned identities.

### 11. What does `get2FAStatus` return?

`PartnerIdentityStatus` with `isEnrolled()`, `getIdentityId()`, `getStatus()`, `getFactors()`, `getEnrolledAt()`.

### 12. What is the difference between `isEnrolled()` and `isEnabled()`?

Aliases — both reflect enrollment state (parity with TypeScript `enabled`).

### 13. How do I start enrollment?

`enable2FA(externalUserId)` or `enable2FA(externalUserId, returnUrl)` when `!get2FAStatus().isEnrolled()`.

### 14. What is `getQrCode()`?

A URL string (same as enrollment/challenge URL) for your QR encoder — not a base64 image.

### 15. Should I use `waitForEnrollment` in a `@RestController`?

Avoid blocking HTTP threads for minutes. Expose `pollEnrollment` to the SPA or use `@Async` / a job queue.

### 16. What exceptions can `waitForEnrollment` throw?

`KeyraEnrollmentExpiredException`, `KeyraEnrollmentCancelledException`, `KeyraEnrollmentFailedException`, `KeyraTimeoutException`.

### 17. Must I call `consumeChallenge`?

Yes, once per approved challenge with the `verificationToken` from poll.

### 18. Why are methods declared `throws IOException`?

HTTP I/O uses JDK `HttpClient`. Map to your API error model at the controller boundary.

### 19. How do I configure QR for mobile dev on LAN?

Set auth server `KEYRA_ENROLL_BASE_URL` and `KEYRA_CHALLENGE_BASE_URL` to your machine IP — not `localhost`. Same as Node docs.

### 20. Can I use Micronaut or Quarkus?

Yes — register `KeyraPartner2FA` or `KeyraOAuthServer` as singleton beans from env config.

### 21. Does the SDK work with `simsecure-auth-session` locally?

Point `baseUrl` / `KEYRA_BASE_URL` to `http://localhost:4000` (or your local port). Register matching callback URLs in the portal.

### 22. How do I test without credential probe failures?

Do not enable `validateCredentialsOnBuild(true)` until secret pair matches the environment, or use verify-only local config per `examples/local-test-app`.

### 23. What is `PartnerChallengePollResult.getPollAfterMs()`?

Server-suggested delay; `waitForChallengeApproval` honors it when present.

### 24. Can I mix Partner 2FA and OAuth in one app?

Yes — separate credentials and flows. Do not use secret Partner Bearer on OAuth token exchange.

### 25. Where is the OpenAPI for Partner routes?

`simsecure-auth-session/docs/openapi/partner-2fa-v1.yaml`

### 26. How do I migrate from raw HTTP to the SDK?

Replace manual `Authorization: Bearer id:secret` posts with `KeyraSdk.createKeyraPartner2FA` — paths and bodies match the OpenAPI.

### 27. Is Jackson required?

Yes — the SDK uses Jackson for JSON. Spring Boot includes it by default.

### 28. What about virtual threads (Java 21)?

Blocking `waitFor*` is still blocking; virtual threads help throughput but SPA polling remains the better UX for long enrollments.

### 29. Where is the Spring Boot example?

`examples/local-test-app` — OAuth verify with vanilla JS frontend calling `/api/*` only.

### 30. Who do I compare behavior with when debugging?

Run the same flow in [@keyra/typescript-sdk examples](../../keyra-server-sdk/examples/) — HTTP payloads should match byte-for-byte aside from JSON field order.
