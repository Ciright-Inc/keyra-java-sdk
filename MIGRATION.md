# Migration

## From `org.simsecure:sdk`

The developer portal previously listed placeholder coordinates:

```gradle
implementation 'org.simsecure:sdk:0.1.0'
```

Replace with:

```kotlin
implementation("ie.keyra:keyra-java-sdk:0.1.0")
```

## Authentication change

| Before (placeholder) | Keyra Java SDK |
|---------------------|----------------|
| `Bearer sk_test_xxx` alone | `Bearer {clientId}:{clientSecret}` |
| Single API key string | Pair from portal: `cp_test_*` + `sk_test_*` |

## Token exchange body

Only `{ "code": "<authorization_code>" }` is sent. **Redirect URI** comes from your project’s callback URL in the developer portal — not from the SDK request.
