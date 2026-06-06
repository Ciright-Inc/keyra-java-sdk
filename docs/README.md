# KEYRA Java SDK Documentation

**Artifact:** `ie.keyra:keyra-java-sdk`  
**Audience:** JVM backend engineers (Spring Boot, Micronaut, plain Java) integrating KEYRA Partner 2FA or OAuth verify flows.

## 3-minute overview

KEYRA adds **phone-based sign-in approval** on top of your existing login. Your JVM server owns sessions; KEYRA owns enrollment, challenges, and verification tokens.

| I already have login | I want KEYRA-hosted verification |
|----------------------|----------------------------------|
| **Partner 2FA** | **OAuth / Authorize** |
| Secret API key on server | Publishable client ID + PKCE |
| [Partner 2FA guide](./partner-2fa/index.md) | [OAuth guide](./oauth/index.md) |

Factory names match TypeScript `@keyra/typescript-sdk`: `KeyraSdk.createKeyraPartner2FA`, `KeyraSdk.createKeyraServer`, `KeyraSdk.generatePkce`.

## Documentation map

| Section | Purpose |
|---------|---------|
| [Getting started](./getting-started/index.md) | Install, env, choose a flow |
| [Partner 2FA](./partner-2fa/index.md) | Enrollment + verification for existing login |
| [OAuth](./oauth/index.md) | Popup/redirect verification after your login |
| [API reference](./api-reference/index.md) | Every public method + TypeScript parity table |
| [Architecture](./architecture/index.md) | Flow diagrams (links to server-sdk) |
| [Troubleshooting](./troubleshooting/index.md) | Symptoms → cause → fix |
| [FAQ](./faq.md) | Java-specific questions |
| [SDK parity](./sdk-parity.md) | `KeyraSdk` factories vs `KeyraClient` builder |

## Related SDKs

| SDK | When |
|-----|------|
| [@keyra/typescript-sdk](../../keyra-server-sdk/docs/README.md) | Node.js — same API surface |
| [@keyra/web-sdk](../../keyra-web-sdk/docs/README.md) | Browser OAuth UI; Partner 2FA via your proxy |

## Production checklist

- [ ] Secret keys (`sk_*`) **only** on the JVM server
- [ ] `returnUrl` origin matches project **callback URL** in developer portal
- [ ] QR URLs use LAN IP when testing phone scan (not `localhost`)
- [ ] `consumeChallenge` called **once** per approval
- [ ] Prefer **server polling** + SPA status UI over blocking `waitFor*` in HTTP request handlers
- [ ] OAuth: exact redirect URI registered; `state` validated server-side
- [ ] Publishable `cp_*` on verify-flow bodies — never the secret client row

## Examples in this repo

| Example | Flow |
|---------|------|
| `examples/local-test-app` | OAuth verify (Spring Boot + vanilla JS) |

Partner 2FA reference app: [partner-email-login](../../keyra-server-sdk/examples/partner-email-login/) (Node + React; same API calls in Java).
