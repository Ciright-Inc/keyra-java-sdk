package ie.keyra.sdk.http;

import ie.keyra.sdk.KeyraSdkVersion;
import ie.keyra.sdk.exception.KeyraNetworkException;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public final class JdkHttpTransport implements KeyraHttpTransport {
    private final String baseUrl;
    private final HttpClient httpClient;
    private final String userAgent;
    private final Duration requestTimeout;

    public JdkHttpTransport(String baseUrl) {
        this(baseUrl, Duration.ofSeconds(10), Duration.ofSeconds(30));
    }

    public JdkHttpTransport(String baseUrl, Duration connectTimeout, Duration requestTimeout) {
        this.baseUrl = KeyraUrls.normalizeBaseUrl(Objects.requireNonNull(baseUrl, "baseUrl"));
        this.userAgent = "keyra-java-sdk/" + KeyraSdkVersion.VERSION;
        this.httpClient =
                HttpClient.newBuilder()
                        .connectTimeout(connectTimeout)
                        .followRedirects(HttpClient.Redirect.NORMAL)
                        .build();
        this.requestTimeout = requestTimeout;
    }

    @Override
    public KeyraHttpResponse execute(KeyraHttpRequest request) throws IOException {
        String url = baseUrl + KeyraUrls.ensureLeadingSlash(request.path());
        java.net.http.HttpRequest.Builder jdkBuilder =
                java.net.http.HttpRequest.newBuilder(URI.create(url))
                        .timeout(requestTimeout)
                        .header("User-Agent", userAgent);

        for (Map.Entry<String, String> h : request.headers().entrySet()) {
            jdkBuilder.header(h.getKey(), h.getValue());
        }

        String body = request.body();
        switch (request.method().toUpperCase()) {
            case "GET":
                jdkBuilder.GET();
                break;
            case "POST":
                jdkBuilder.POST(body != null ? BodyPublishers.ofString(body) : BodyPublishers.noBody());
                break;
            default:
                throw new IllegalArgumentException("Unsupported method: " + request.method());
        }

        try {
            java.net.http.HttpResponse<String> res =
                    httpClient.send(jdkBuilder.build(), BodyHandlers.ofString());
            Map<String, String> headers = new LinkedHashMap<>();
            res.headers()
                    .map()
                    .forEach(
                            (k, values) -> {
                                if (!values.isEmpty()) {
                                    headers.put(k, String.join(", ", values));
                                }
                            });
            String contentType = res.headers().firstValue("Content-Type").orElse(null);
            return new KeyraHttpResponse(res.statusCode(), res.body(), contentType, headers);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new KeyraNetworkException("Keyra request interrupted", e);
        } catch (IOException e) {
            throw new KeyraNetworkException("Keyra network error", e);
        }
    }
}
