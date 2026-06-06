# SDK parity: Java vs TypeScript

`keyra-java-sdk` mirrors `@keyra/typescript-sdk` factory names and Partner 2FA method names so teams can share integration playbooks across Node and JVM.

## Factory parity (recommended entry)

| Concern | TypeScript | Java |
|---------|------------|------|
| Partner 2FA | `createKeyraPartner2FA(config)` | `KeyraSdk.createKeyraPartner2FA(KeyraPartnerConfig)` |
| OAuth verify | `createKeyraServer({ baseUrl })` | `KeyraSdk.createKeyraServer(KeyraServerConfig)` |
| PKCE | `generatePkce()` | `KeyraSdk.generatePkce()` |

TypeScript `createKeyraServer` only needs `baseUrl`; you pass publishable `client_id` on each call. Java `KeyraServerConfig` binds publishable id at construction and injects it into `exchangeAuthorizationCode` / `validateVerification`.

## `KeyraSdk` factory vs `KeyraClient` builder

Two ways to call OAuth / verify APIs on the JVM:

### 1. `KeyraSdk` + `KeyraOAuthServer` (parity path)

```java
KeyraOAuthServer oauth = KeyraSdk.createKeyraServer(
        new KeyraServerConfig(baseUrl, publishableClientId, clientSecret));

oauth.createVerification(request);
oauth.exchangeAuthorizationCode(code, verifier, redirectUri);
oauth.validateVerification(accessToken);
```

- Matches TypeScript mental model.
- Publishable client id stored once on the facade.
- Internally builds a `KeyraClient` with `credentials(publishableClientId, clientSecret)` — the secret is for HTTP transport, **not** OAuth `client_id` fields.

### 2. `KeyraClient.builder()` (advanced)

```java
KeyraClient client = KeyraClient.builder()
        .baseUrl(baseUrl)
        .credentials(secretClientId, clientSecret)  // secret row from portal
        .autoValidateCredentials(true)
        .build();

// You must pass publishable client id on each verify call:
client.verification().createVerification(request);  // request.setClientId(publishable)
client.auth().exchangeAuthorizationCode(code, verifier, redirectUri, publishableClientId);
client.verification().validateVerification(token, publishableClientId);
```

| Use `KeyraSdk` / `KeyraOAuthServer` | Use `KeyraClient.builder()` |
|-------------------------------------|-----------------------------|
| New integrations; parity with Node docs | Existing apps already on builder |
| Want publishable id bound once | Need credential probe, custom `KeyraHttpTransport`, strict env validation |
| OAuth + optional `auth()` / `verification()` split not needed | Inject test doubles via builder |

**Important:** For OAuth verify, verify-flow JSON always uses **publishable** `client_id`. The builder's `.credentials(secretClientId, sk_*)` is for Bearer on optional probe endpoints — do not put secret client id into `VerificationStartRequest.setClientId()` unless you intend Partner-style APIs.

### Partner 2FA: no builder

`KeyraPartner2FA` is constructed via factory or `new KeyraPartner2FA(baseUrl, projectId, clientId, clientSecret)`. There is no `KeyraClient` involvement for Partner routes.

## Naming differences

| TypeScript | Java |
|------------|------|
| `status.enabled` | `isEnrolled()` / `isEnabled()` |
| `enrollment.qrCode` | `getQrCode()` |
| `waitForEnrollment(id, { timeoutMs })` | `waitForEnrollment(id, Duration, Duration)` |
| Async `Promise` | Blocking calls + `IOException` |
| `KeyraServerError` (`code`, `message`) | `KeyraApiException` (`getError()`, `getErrorDescription()`) |
| `KeyraAuthenticationError` | `KeyraAuthenticationException` |
| `KeyraNetworkError` | `KeyraNetworkException` |
| `KeyraIdentityError` | `KeyraIdentityException` |

## Web SDK

Browser OAuth: [@keyra/web-sdk](../../keyra-web-sdk/docs/sdk-parity.md). Partner 2FA in the browser uses a **proxy** to your JVM or Node API — never the Java SDK in the SPA bundle.

## Related

- [API reference parity table](./api-reference/index.md#method-parity-vs-keyraserver-sdk)
- [server-sdk README](../../keyra-server-sdk/README.md)
