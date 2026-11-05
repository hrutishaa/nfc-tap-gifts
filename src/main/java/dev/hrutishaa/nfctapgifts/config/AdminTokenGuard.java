package dev.hrutishaa.nfctapgifts.config;

import dev.hrutishaa.nfctapgifts.gift.GiftException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.stereotype.Component;

@Component
public class AdminTokenGuard {

    private final AppProperties properties;

    public AdminTokenGuard(AppProperties properties) {
        this.properties = properties;
    }

    public boolean isRequired() {
        return properties.adminTokenRequired();
    }

    public void check(String presented) {
        if (!isRequired()) {
            return;
        }
        String expected = properties.adminToken();
        String actual = presented == null ? "" : presented;
        byte[] expectedBytes = expected.getBytes(StandardCharsets.UTF_8);
        byte[] actualBytes = actual.getBytes(StandardCharsets.UTF_8);
        if (!MessageDigest.isEqual(expectedBytes, actualBytes)) {
            throw new GiftException(
                    GiftException.Reason.UNAUTHORIZED,
                    "An admin token is required to create or bind a gift.");
        }
    }
}
