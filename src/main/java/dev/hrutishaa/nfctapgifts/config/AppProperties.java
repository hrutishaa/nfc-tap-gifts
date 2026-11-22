package dev.hrutishaa.nfctapgifts.config;

import java.net.URI;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppProperties(
        String publicBaseUrl,
        String adminToken,
        int codeLength,
        boolean seedSample,
        int bcryptStrength) {

    public AppProperties {
        if (publicBaseUrl == null || publicBaseUrl.isBlank()) {
            publicBaseUrl = "http://localhost:8080";
        } else {
            publicBaseUrl = publicBaseUrl.trim();
        }
        while (publicBaseUrl.endsWith("/")) {
            publicBaseUrl = publicBaseUrl.substring(0, publicBaseUrl.length() - 1);
        }
        if (publicBaseUrl.chars().anyMatch(ch -> ch <= ' ')
                || publicBaseUrl.indexOf('?') >= 0
                || publicBaseUrl.indexOf('#') >= 0) {
            throw new IllegalArgumentException(
                    "PUBLIC_BASE_URL must be an absolute http(s) URL without a query or fragment.");
        }
        URI uri = URI.create(publicBaseUrl);
        String scheme = uri.getScheme();
        if (scheme == null
                || uri.getHost() == null
                || !(scheme.equals("http") || scheme.equals("https"))) {
            throw new IllegalArgumentException("PUBLIC_BASE_URL must be an absolute http(s) URL.");
        }
        if (adminToken != null && adminToken.isBlank()) {
            adminToken = null;
        }
        if (codeLength == 0) {
            codeLength = 8;
        }
        if (codeLength < 6 || codeLength > 12) {
            throw new IllegalArgumentException("app.code-length must be between 6 and 12.");
        }
        if (bcryptStrength == 0) {
            bcryptStrength = 10;
        }
        if (bcryptStrength < 4 || bcryptStrength > 12) {
            throw new IllegalArgumentException("app.bcrypt-strength must be between 4 and 12.");
        }
    }

    public boolean adminTokenRequired() {
        return adminToken != null;
    }
}
