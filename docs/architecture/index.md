# Architecture overview (Java SDK)

The Java SDK calls the same KEYRA auth APIs as `@keyra/typescript-sdk`. **Canonical flow diagrams** live in the server-sdk docs — this page links them and notes JVM-specific placement.

## Flow diagrams (server-sdk)

| Diagram | Description |
|---------|-------------|
| [Enrollment flow](../../keyra-server-sdk/docs/architecture/enrollment-flow.md) | First-time phone binding |
| [Verification flow](../../keyra-server-sdk/docs/architecture/verification-flow.md) | Return login approval |
| [OAuth flow](../../keyra-server-sdk/docs/architecture/oauth-flow.md) | Hosted authorize + PKCE |
| [SPA production flow](../../keyra-server-sdk/docs/architecture/spa-production-flow.md) | Recommended desktop + mobile |

## Components (Partner 2FA)

```text
Your App (browser)     Your API (JVM)           KEYRA Auth          get-started (browser)
      │                      │                    │                      │
      │  login               │                    │                      │
      ├─────────────────────►│                    │                      │
      │  QR + poll status    │  KeyraPartner2FA   │                      │
      │◄─────────────────────┤───────────────────►│                      │
      │                      │                    │  challenge/enroll    │
      │  scan QR (phone)     │                    ├─────────────────────►│
      │                      │  poll / consume    │◄─────────────────────┤
      │  session cookie      │                    │                      │
      │◄─────────────────────┤                    │                      │
```

## Components (OAuth verify)

```text
Browser SPA  →  Your Spring/JVM API  →  KeyraOAuthServer  →  auth.keyra.ie
                     │                                      get-started UI
                     └── PKCE verifier + state in HttpSession / Redis
```

## Credential boundaries

| Credential | Where | Never |
|------------|-------|-------|
| `clientSecret` (`sk_*`) | JVM server only | Browser, mobile bundle |
| Secret `clientId` + Bearer | Partner 2FA API | OAuth `client_id` fields |
| Publishable `cp_*` | OAuth start + token + validate | Partner 2FA Bearer |

## Threading note

`waitForEnrollment` and `waitForChallengeApproval` block the calling thread. In servlet containers, run polling on a worker thread or expose poll endpoints to the SPA instead of blocking request threads.

## Related

- [server-sdk architecture hub](../../keyra-server-sdk/docs/architecture/index.md)
- [SDK parity](../sdk-parity.md)
