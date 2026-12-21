package musicservice.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import musicservice.model.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Demonstration of a protected account settings operation, not production authentication. */
public class AccountSettingsService {
    private static final Logger log = LoggerFactory.getLogger(AccountSettingsService.class);
    private final String adminToken;

    public AccountSettingsService(String adminToken) {
        this.adminToken = adminToken;
    }

    public void changeNotifications(User user, boolean enabled, String suppliedToken) {
        if (adminToken == null || adminToken.isBlank() || suppliedToken == null || suppliedToken.isBlank()
                || !MessageDigest.isEqual(adminToken.getBytes(StandardCharsets.UTF_8),
                suppliedToken.getBytes(StandardCharsets.UTF_8))) {
            log.warn("Account settings change denied: missing or invalid token");
            throw new SecurityException("Access denied");
        }

        user.setEmailNotificationsEnabled(enabled);
        log.info("Account settings changed for user id {}: notifications={}", user.getId(), enabled);
    }
}
