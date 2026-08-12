# Getting started

**Audience:** New JVM integrators  
**Goal:** Choose a flow and complete first integration in under 30 minutes.

## Decision tree

```text
Which integration do I need?

I already have login (email/password, SSO, LDAP, etc.)
  → Partner 2FA
     • enroll phone once (QR on get-started)
     • verify every later sign-in (QR approve)

I want KEYRA to run the verification UI (popup/redirect)
  → OAuth / Authorize
     • PKCE + authorization code
     • validate verification token on your server
```

## Prerequisites

1. [KEYRA Developer Portal](https://developer.keyra.ie) — project, API keys, callback URL.
2. Auth backend reachable (`https://auth.keyra.ie` or local `simsecure-auth-session`).
3. **Java 11+** and Maven or Gradle.

## Install

### Gradle (Maven Central)

```kotlin
repositories { mavenCentral() }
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

### Composite / local build

```kotlin
includeBuild("../keyra-java-sdk")
dependencies {
    implementation("ie.keyra:keyra-java-sdk")
}
```

## Environment variables

### Partner 2FA (secret key)

```bash
KEYRA_BASE_URL=https://auth.keyra.ie
KEYRA_PROJECT_ID=<uuid>
KEYRA_CLIENT_ID=cp_test_...          # secret API client id row
KEYRA_CLIENT_SECRET=sk_test_...      # server only
```

### OAuth (publishable key)

```bash
KEYRA_AUTH_BACKEND_URL=https://auth.keyra.ie
KEYRA_PUBLISHABLE_CLIENT_ID=cp_test_...
KEYRA_VERIFY_REDIRECT_URI=https://yourapp.com/callback

# Required to build KeyraClient (secret row — not used as client_id on verify APIs)
KEYRA_CLIENT_ID=cp_test_...
KEYRA_CLIENT_SECRET=sk_test_...
```

See [OAuth credentials](../oauth/index.md#credentials-three-portal-values) for why both publishable and secret rows appear in OAuth setups.

## Initialize (recommended factories)

```java
import ie.keyra.sdk.KeyraSdk;
import ie.keyra.sdk.KeyraPartnerConfig;
import ie.keyra.sdk.KeyraServerConfig;
import ie.keyra.sdk.partner.KeyraPartner2FA;
import ie.keyra.sdk.KeyraOAuthServer;

KeyraPartner2FA partner = KeyraSdk.createKeyraPartner2FA(
        new KeyraPartnerConfig(
                System.getenv("KEYRA_BASE_URL"),
                System.getenv("KEYRA_PROJECT_ID"),
                System.getenv("KEYRA_CLIENT_ID"),
                System.getenv("KEYRA_CLIENT_SECRET")));

KeyraOAuthServer oauth = KeyraSdk.createKeyraServer(
        new KeyraServerConfig(
                System.getenv("KEYRA_AUTH_BACKEND_URL"),
                System.getenv("KEYRA_PUBLISHABLE_CLIENT_ID"),
                System.getenv("KEYRA_CLIENT_SECRET")));
```

Alternative: `KeyraClient.builder()` for advanced credential validation — [SDK parity](../sdk-parity.md).

## Next steps

| Path | Guide |
|------|-------|
| Partner 2FA | [Quick start: Partner 2FA](./quickstart-partner-2fa.md) |
| OAuth | [Quick start: OAuth](./quickstart-oauth.md) |
| Full API | [API reference](../api-reference/index.md) |
| TypeScript twin | [server-sdk getting started](../../keyra-server-sdk/docs/getting-started/index.md) |
