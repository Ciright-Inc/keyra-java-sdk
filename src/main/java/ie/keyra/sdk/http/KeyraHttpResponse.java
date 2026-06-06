package ie.keyra.sdk.http;

import java.util.Collections;
import java.util.Map;

public final class KeyraHttpResponse {
    private final int statusCode;
    private final String body;
    private final String contentType;
    private final Map<String, String> headers;

    public KeyraHttpResponse(int statusCode, String body, String contentType, Map<String, String> headers) {
        this.statusCode = statusCode;
        this.body = body != null ? body : "";
        this.contentType = contentType;
        this.headers = headers != null ? Map.copyOf(headers) : Collections.emptyMap();
    }

    public int statusCode() {
        return statusCode;
    }

    public String body() {
        return body;
    }

    public String contentType() {
        return contentType;
    }

    public Map<String, String> headers() {
        return headers;
    }

    public boolean isJson() {
        if (contentType == null) {
            return body.trim().startsWith("{") || body.trim().startsWith("[");
        }
        return contentType.toLowerCase().contains("application/json")
                || contentType.toLowerCase().contains("+json");
    }

    public boolean isSuccess() {
        return statusCode >= 200 && statusCode < 300;
    }
}
