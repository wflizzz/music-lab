package musicservice.service;

import java.util.UUID;
import musicservice.model.User;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AccountSettingsServiceTest {
    @Test
    void onlyCorrectTokenChangesSettings() {
        String generatedToken = UUID.randomUUID().toString();
        AccountSettingsService service = new AccountSettingsService(generatedToken);
        User user = new User(1, "User");
        assertThrows(SecurityException.class, () -> service.changeNotifications(user, false, null));
        assertThrows(SecurityException.class, () -> service.changeNotifications(user, false, "wrong"));
        assertTrue(user.isEmailNotificationsEnabled());
        service.changeNotifications(user, false, generatedToken);
        assertFalse(user.isEmailNotificationsEnabled());
    }

    @Test
    void missingConfiguredTokenDeniesAccess() {
        AccountSettingsService service = new AccountSettingsService(null);
        User user = new User(1, "User");
        assertThrows(SecurityException.class, () -> service.changeNotifications(user, false, "wrong"));
        assertTrue(user.isEmailNotificationsEnabled());
    }
}
