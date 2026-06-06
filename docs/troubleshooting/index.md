# Troubleshooting (Java SDK)

| Category | Common issues |
|----------|----------------|
| Build | Maven/Gradle cannot resolve `ie.keyra:keyra-java-sdk` — use composite build or publish locally |
| Credentials | Mixing publishable vs secret `cp_*` rows |
| Partner 2FA | QR localhost, return URL origin, blocking `waitFor*` |
| OAuth | `invalid_grant`, redirect URI mismatch |

## Quick matrix

| Symptom | Likely cause | Fix |
|---------|--------------|-----|
| `401 invalid_client` (Partner) | Wrong secret or client id | Portal secret row; Bearer `clientId:clientSecret` |
| `KeyraApiException` 401 on OAuth token | Secret client id used as `client_id` | Use publishable on `VerificationStartRequest` |
| `invalid_grant` | Wrong verifier, reused code, or client id mismatch | Same publishable as `/verify/start`; store verifier in session |
| `invalid_redirect_uri` | Portal mismatch | Match scheme, host, port, path exactly |
| QR opens localhost on phone | LAN URL not configured on auth server | Set `KEYRA_CHALLENGE_BASE_URL` / `KEYRA_ENROLL_BASE_URL` to machine IP |
| No redirect to `returnUrl` | Origin ≠ callback URL | Align portal callback + `returnUrl` origin |
| `verificationToken` null when polling | Polled too late | Poll faster; token TTL ~60s |
| Request hangs 2+ min | `waitForEnrollment` in servlet thread | Use SPA poll + `pollEnrollment` |
| Challenge always OTP | No `simsecure_session` on phone | Complete enrollment on same host first |
| `InvalidKeyraCredentialsException` on startup | `validateCredentialsOnBuild(true)` against wrong env | Disable for local verify-only dev or fix secret pair |
| `IOException` wrapping HTTP errors | Check `KeyraApiException` cause / status | Log response body from auth backend |

## Java-specific

### Checked exceptions

Partner and OAuth methods declare `IOException`. Wrap at your REST boundary:

```java
try {
    keyra.get2FAStatus(userId);
} catch (KeyraEnrollmentExpiredException e) {
    return Response.status(410).build();
} catch (IOException e) {
    if (e.getCause() instanceof KeyraApiException api) {
        return Response.status(api.getStatusCode()).entity(api.getError()).build();
    }
    throw new RuntimeException(e);
}
```

### Spring Boot session loss

If `codeVerifier` or `state` is missing on `/verify/complete`, the HTTP session expired between start and callback. Increase session TTL or persist verify state in Redis keyed by `state`.

### Gradle composite build

When using `includeBuild("../keyra-java-sdk")`, ensure the included build publishes the same module coordinates your app imports.

## Related

- [FAQ](../faq.md)
- [server-sdk troubleshooting](../../keyra-server-sdk/docs/troubleshooting/index.md)
- [OAuth credentials](../oauth/index.md#credentials-three-portal-values)
