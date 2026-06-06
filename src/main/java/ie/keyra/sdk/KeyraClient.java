package ie.keyra.sdk;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import ie.keyra.sdk.auth.AuthApi;
import ie.keyra.sdk.auth.CredentialValidationResult;
import ie.keyra.sdk.auth.CredentialValidator;
import ie.keyra.sdk.exception.InvalidKeyraCredentialsException;
import ie.keyra.sdk.http.BearerClientCredentials;
import ie.keyra.sdk.http.JdkHttpTransport;
import ie.keyra.sdk.http.KeyraHttpClient;
import ie.keyra.sdk.http.KeyraHttpTransport;
import ie.keyra.sdk.http.KeyraUrls;
import ie.keyra.sdk.verification.VerificationApi;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/** Facade for Keyra server-side verification APIs (authorize/verify flow). */
public final class KeyraClient {
    private final String baseUrl;
    private final BearerClientCredentials credentials;
    private final KeyraHttpTransport transport;
    private final KeyraHttpClient http;
    private final AuthApi auth;
    private final VerificationApi verification;
    private final CredentialValidator credentialValidator;
    private final boolean autoValidateCredentials;
    private final boolean strictValidation;
    private final Duration validationCacheTtl;

    private volatile CredentialValidationResult cachedValidation;
    private final Object validationLock = new Object();

    KeyraClient(Builder builder) {
        this.baseUrl = builder.baseUrl;
        this.credentials = builder.credentials;
        this.transport =
                builder.transport != null
                        ? builder.transport
                        : new JdkHttpTransport(builder.baseUrl);
        ObjectMapper mapper = builder.objectMapper != null ? builder.objectMapper : defaultObjectMapper();
        this.http = new KeyraHttpClient(transport, credentials, mapper);
        this.credentialValidator = new CredentialValidator(http);
        this.autoValidateCredentials = builder.autoValidateCredentials;
        this.strictValidation = builder.strictValidation;
        this.validationCacheTtl = builder.validationCacheTtl;
        this.auth = new AuthApi(http, this::ensureCredentialsAllowedBeforeCall);
        this.verification = new VerificationApi(http, this::ensureCredentialsAllowedBeforeCall);
        if (builder.environment != null && builder.validateCredentialPrefixes) {
            String warning =
                    builder.environment.validateCredentialPrefixes(
                            credentials.clientId(), credentials.clientSecret());
            if (warning != null && builder.strictEnvironmentValidation) {
                throw new IllegalArgumentException(warning);
            }
        }
        if (builder.validateCredentialsOnBuild) {
            CredentialValidationResult result = validateCredentials();
            if (!callsAllowed(result)) {
                throw rejectionException(result);
            }
        }
    }

    private boolean callsAllowed(CredentialValidationResult r) {
        return strictValidation ? r.allowsSdkCallsStrict() : r.allowsSdkCalls();
    }

    private InvalidKeyraCredentialsException rejectionException(CredentialValidationResult r) {
        String prefix = strictValidation
                ? "Keyra credential check did not return VALID (strict mode). "
                : "";
        return new InvalidKeyraCredentialsException(
                r.httpStatus().orElse(0),
                r.error().orElse(null),
                r.errorDescription().orElse(null),
                r.rawBody().orElse(null),
                prefix + r.message());
    }

    public static Builder builder() {
        return new Builder();
    }

    public String baseUrl() {
        return baseUrl;
    }

    public BearerClientCredentials credentials() {
        return credentials;
    }

    public AuthApi auth() {
        return auth;
    }

    public VerificationApi verification() {
        return verification;
    }

    /** Exposed for advanced/testing use. */
    public KeyraHttpClient http() {
        return http;
    }

    public CredentialValidationResult validateCredentials() {
        CredentialValidationResult cached = cachedValidation;
        if (cached != null && !isExpired(cached)) {
            return cached;
        }
        synchronized (validationLock) {
            cached = cachedValidation;
            if (cached != null && !isExpired(cached)) {
                return cached;
            }
            CredentialValidationResult fresh = credentialValidator.probe();
            cachedValidation = fresh;
            return fresh;
        }
    }

    public void invalidateCachedCredentialCheck() {
        synchronized (validationLock) {
            cachedValidation = null;
        }
    }

    private boolean isExpired(CredentialValidationResult result) {
        return result.checkedAt().plus(validationCacheTtl).isBefore(Instant.now());
    }

    private void ensureCredentialsAllowedBeforeCall() {
        if (!autoValidateCredentials) {
            return;
        }
        CredentialValidationResult result = validateCredentials();
        if (!callsAllowed(result)) {
            throw rejectionException(result);
        }
    }

    public void requireValidCredentials() {
        CredentialValidationResult result = validateCredentials();
        if (!callsAllowed(result)) {
            throw rejectionException(result);
        }
    }

    public boolean credentialsCurrentlyUsable() {
        return callsAllowed(validateCredentials());
    }

    public boolean isStrictValidationEnabled() {
        return strictValidation;
    }

    private static ObjectMapper defaultObjectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        return mapper;
    }

    public static final class Builder {
        private String baseUrl = KeyraEnvironment.SANDBOX.defaultBaseUrl();
        private BearerClientCredentials credentials;
        private KeyraHttpTransport transport;
        private ObjectMapper objectMapper;
        private KeyraEnvironment environment;
        private boolean validateCredentialPrefixes = true;
        private boolean strictEnvironmentValidation = false;
        private boolean validateCredentialsOnBuild = false;
        private boolean autoValidateCredentials = false;
        private boolean strictValidation = false;
        private Duration validationCacheTtl = Duration.ofMinutes(5);

        public Builder baseUrl(String baseUrl) {
            this.baseUrl = KeyraUrls.normalizeBaseUrl(baseUrl);
            return this;
        }

        public Builder environment(KeyraEnvironment environment) {
            this.environment = Objects.requireNonNull(environment, "environment");
            this.baseUrl = environment.defaultBaseUrl();
            return this;
        }

        public Builder credentials(String clientId, String clientSecret) {
            this.credentials = new BearerClientCredentials(clientId, clientSecret);
            return this;
        }

        public Builder credentials(BearerClientCredentials credentials) {
            this.credentials = Objects.requireNonNull(credentials, "credentials");
            return this;
        }

        public Builder transport(KeyraHttpTransport transport) {
            this.transport = transport;
            return this;
        }

        public Builder objectMapper(ObjectMapper objectMapper) {
            this.objectMapper = objectMapper;
            return this;
        }

        public Builder strictEnvironmentValidation(boolean strict) {
            this.strictEnvironmentValidation = strict;
            return this;
        }

        public Builder validateCredentialsOnBuild(boolean enabled) {
            this.validateCredentialsOnBuild = enabled;
            if (enabled) {
                this.autoValidateCredentials = true;
            }
            return this;
        }

        public Builder autoValidateCredentials(boolean enabled) {
            this.autoValidateCredentials = enabled;
            return this;
        }

        public Builder validationCacheTtl(Duration ttl) {
            this.validationCacheTtl = Objects.requireNonNull(ttl, "ttl");
            return this;
        }

        public Builder strictValidation(boolean strict) {
            this.strictValidation = strict;
            if (strict) {
                this.autoValidateCredentials = true;
            }
            return this;
        }

        public KeyraClient build() {
            if (credentials == null) {
                throw new IllegalStateException("credentials(clientId, clientSecret) is required");
            }
            return new KeyraClient(this);
        }
    }
}
