package ie.keyra.sdk.http;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public final class KeyraHttpRequest {
    private final String method;
    private final String path;
    private final String body;
    private final Map<String, String> headers;

    private KeyraHttpRequest(String method, String path, String body, Map<String, String> headers) {
        this.method = Objects.requireNonNull(method, "method");
        this.path = Objects.requireNonNull(path, "path");
        this.body = body;
        this.headers = Collections.unmodifiableMap(new LinkedHashMap<>(headers));
    }

    public static Builder builder(String method, String path) {
        return new Builder(method, path);
    }

    public String method() {
        return method;
    }

    public String path() {
        return path;
    }

    public String body() {
        return body;
    }

    public Map<String, String> headers() {
        return headers;
    }

    public static final class Builder {
        private final String method;
        private final String path;
        private String body;
        private final Map<String, String> headers = new LinkedHashMap<>();

        private Builder(String method, String path) {
            this.method = method;
            this.path = path;
        }

        public Builder header(String name, String value) {
            headers.put(name, value);
            return this;
        }

        public Builder jsonBody(String json) {
            this.body = json;
            headers.put("Content-Type", "application/json");
            headers.putIfAbsent("Accept", "application/json");
            return this;
        }

        public KeyraHttpRequest build() {
            return new KeyraHttpRequest(method, path, body, headers);
        }
    }
}
