# Publishing to Maven Central

This guide covers the **manual steps** you must complete. The Gradle build is already configured; credentials and Central portal actions stay on your machine.

**Coordinates:**

| Field | Value |
|-------|-------|
| `groupId` | `ie.keyra` |
| `artifactId` | `keyra-java-sdk` |
| `version` | `1.0.0` |

---

## 1. One-time: Maven Central (Sonatype) setup

1. Create an account at [central.sonatype.com](https://central.sonatype.com).
2. Register the namespace **`ie.keyra`**:
   - **DNS verification:** add the TXT record Sonatype gives you for your domain, or
   - **GitHub verification:** link org `Ciright-Inc` if that matches your publishing identity.
3. Wait until the namespace shows as **approved** (can take hours to a few days).

Generate a **Central User Token** in the portal (Profile → User Token). Use that for deploy credentials—not your login password.

---

## 2. One-time: GPG signing key

Maven Central requires signed artifacts. The build uses in-memory PGP keys from env vars or `~/.gradle/gradle.properties`.

```bash
# Create a key (RSA, 4096 bits is fine)
gpg --full-generate-key

# List keys and note the key ID
gpg --list-secret-keys --keyid-format=long

# Export armored private key (for SIGNING_KEY / signingKey property)
gpg --armor --export-secret-keys YOUR_KEY_ID

# Publish public key to a keyserver (Central validates signatures)
gpg --keyserver keyserver.ubuntu.com --send-keys YOUR_KEY_ID
```

---

## 3. Configure credentials locally (never commit)

Add to **`~/.gradle/gradle.properties`** (recommended) or export as environment variables:

```properties
sonatypeUsername=YOUR_CENTRAL_TOKEN_USERNAME
sonatypePassword=YOUR_CENTRAL_TOKEN_PASSWORD

# Paste the armored private key on one line with \n for newlines, OR use env var multiline
signingKey=-----BEGIN PGP PRIVATE KEY BLOCK-----\n...\n-----END PGP PRIVATE KEY BLOCK-----
signingPassword=YOUR_GPG_PASSPHRASE
```

Environment variable equivalents:

| Property | Env var |
|----------|---------|
| `sonatypeUsername` | `SONATYPE_USERNAME` |
| `sonatypePassword` | `SONATYPE_PASSWORD` |
| `signingKey` | `SIGNING_KEY` |
| `signingPassword` | `SIGNING_PASSWORD` |

---

## 4. Verify locally before publishing

```bash
cd /path/to/keyra-java-sdk

# Run tests
./gradlew test

# Publish to local ~/.m2 (no Central credentials needed)
./gradlew publishToMavenLocal
```

In another project, depend on `ie.keyra:keyra-java-sdk:1.0.0` and confirm imports resolve.

Optional dry-run of the full publication (requires signing + Sonatype creds):

```bash
./gradlew publish
```

---

## 5. Publish release 1.0.0 to Maven Central

When namespace is approved and credentials are set:

```bash
./gradlew clean test publish
```

Gradle's built-in `maven-publish` uploads files via PUT, but **does not** send them to the Central Portal UI by itself. The build runs a `finalizeSonatypeDeployment` task automatically after upload (POST to Sonatype's manual endpoint). If you ever publish without Gradle, you must call that endpoint yourself from the same machine/IP.

Then in [central.sonatype.com](https://central.sonatype.com):

1. Open **Deployments** (or Publishing → your namespace).
2. Find the staging bundle for `ie.keyra:keyra-java-sdk:1.0.0`.
3. Click **Release** (or enable auto-release in namespace settings).
4. Wait for sync to [Maven Central](https://central.sonatype.com/artifact/ie.keyra/keyra-java-sdk) — often 15–60 minutes.

---

## 6. Snapshots (optional)

For pre-release builds, set in `gradle.properties`:

```properties
version=1.0.1-SNAPSHOT
```

Then `./gradlew publish` deploys to the snapshot repository automatically.

---

## 7. What consumers add after release

**Gradle:**

```kotlin
repositories { mavenCentral() }
dependencies { implementation("ie.keyra:keyra-java-sdk:1.0.0") }
```

**Maven:**

```xml
<dependency>
  <groupId>ie.keyra</groupId>
  <artifactId>keyra-java-sdk</artifactId>
  <version>1.0.0</version>
</dependency>
```

Requires **Java 11+**. Transitive deps: Jackson databind + JSR310.

---

## Troubleshooting

| Problem | Fix |
|---------|-----|
| `401 Unauthorized` on publish | Regenerate Central User Token; check username/password |
| Signing skipped / unsigned upload rejected | Set `signingKey` + `signingPassword`; confirm public key on keyserver |
| Namespace not found | Finish `ie.keyra` verification in Central portal |
| `invalid_grant` / wrong repo URL | Release versions must not end in `-SNAPSHOT` |
| Artifact not visible on Central yet | Release the staging bundle; wait for sync |

---

## GitHub Actions (optional, later)

If you push `.github/workflows/publish.yml`, you can publish from a tagged release using repository secrets:

- `SONATYPE_USERNAME`
- `SONATYPE_PASSWORD`
- `SIGNING_KEY`
- `SIGNING_PASSWORD`

Trigger manually or on tag `v*` (e.g. `v1.0.0`). You still release the staging bundle in the Central portal unless auto-release is enabled.
