package com.example.catching_proxy;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.net.URI;
import java.util.*;

@RestController
public class ProxyController {

    private static final Set<String> SKIP_REQUEST = Set.of(
            "host", "connection", "content-length", "expect", "upgrade", "accept-encoding");
    private static final Set<String> SKIP_RESPONSE = Set.of(
            "transfer-encoding", "content-length", "connection", "keep-alive");

    private final String origin;
    private final CacheService cache;
    private final RestClient client = RestClient.create();

    public ProxyController(@Value("${proxy.origin}") String origin, CacheService cache) {
        this.origin = origin.endsWith("/") ? origin.substring(0, origin.length() - 1) : origin;
        this.cache = cache;
    }

    @RequestMapping("/**")
    public ResponseEntity<byte[]> proxy(HttpServletRequest request,
                                        @RequestBody(required = false) byte[] body) throws IOException {
        String method = request.getMethod();
        String query = request.getQueryString();
        String target = origin + request.getRequestURI() + (query != null ? "?" + query : "");

        boolean cacheable = method.equals("GET");
        String key = CacheService.keyFor(method, target);

        if (cacheable) {
            Optional<CachedResponse> hit = cache.get(key);
            if (hit.isPresent()) {
                return toEntity(hit.get(), "HIT");
            }
        }

        CachedResponse fresh = forward(request, method, target, body);
        if (cacheable && fresh.status() == 200) {
            cache.put(key, fresh);
        }
        return toEntity(fresh, "MISS");
    }

    private CachedResponse forward(HttpServletRequest request, String method, String target, byte[] body) {
        RestClient.RequestBodySpec spec = client
                .method(HttpMethod.valueOf(method))
                .uri(URI.create(target))
                .headers(h -> Collections.list(request.getHeaderNames()).forEach(name -> {
                    if (!SKIP_REQUEST.contains(name.toLowerCase())) {
                        h.addAll(name, Collections.list(request.getHeaders(name)));
                    }
                }));

        if (body != null && body.length > 0) {
            spec.body(body);
        }

        return spec.exchange((req, res) -> {
            Map<String, List<String>> headers = new LinkedHashMap<>();
            res.getHeaders().forEach((name, values) -> {
                if (!SKIP_RESPONSE.contains(name.toLowerCase())) {
                    headers.put(name, new ArrayList<>(values));
                }
            });
            return new CachedResponse(res.getStatusCode().value(), headers, res.getBody().readAllBytes());
        });
    }

    private ResponseEntity<byte[]> toEntity(CachedResponse r, String cacheStatus) {
        HttpHeaders headers = new HttpHeaders();
        r.headers().forEach(headers::addAll);
        headers.set("X-Cache", cacheStatus);
        return ResponseEntity.status(r.status()).headers(headers).body(r.body());
    }
}