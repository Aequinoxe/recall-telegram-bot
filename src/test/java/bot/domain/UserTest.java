
package bot.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class UserTest {

    @Test
    @DisplayName("Should successfully create a user and initialize default values")
    void shouldCreateUserWithDefaultValues() {

        UUID id = UUID.randomUUID();

        User user = new User(id, "Alexander");

        assertEquals(id, user.getId());
        assertEquals("Alexander", user.getName());

        assertNull(user.getLastReviewAt());
        assertEquals(0, user.getStreakDays());
        assertTrue(user.isNotificationsEnabled());
    }

    @Test
    @DisplayName("Should successfully change user name")
    void shouldChangeName() {

        User user = new User(UUID.randomUUID(), "Alexander");

        user.setName("Alex");

        assertEquals("Alex", user.getName());
    }

    @Test
    @DisplayName("Should successfully change last review date")
    void shouldChangeLastReviewAt() {

        User user = new User(UUID.randomUUID(), "Alexander");

        Instant reviewDate = Instant.parse("2026-11-29T12:00:00Z");

        user.setLastReviewAt(reviewDate);

        assertEquals(reviewDate, user.getLastReviewAt());
    }

    @Test
    @DisplayName("Should successfully change streak days")
    void shouldChangeStreakDays() {

        User user = new User(UUID.randomUUID(), "Alexander");

        user.setStreakDays(7);

        assertEquals(7, user.getStreakDays());
    }

    @Test
    @DisplayName("Should successfully enable and disable notifications")
    void shouldChangeNotificationsEnabled() {

        User user = new User(UUID.randomUUID(), "Alexander");

        assertTrue(user.isNotificationsEnabled());

        user.setNotificationsEnabled(false);

        assertFalse(user.isNotificationsEnabled());

        user.setNotificationsEnabled(true);

        assertTrue(user.isNotificationsEnabled());
    }

    @Test
    @DisplayName("Changing user properties should not affect user ID")
    void shouldPreserveIdWhenChangingProperties() {

        UUID id = UUID.randomUUID();

        User user = new User(id, "Alexander");

        user.setName("Alex");
        user.setLastReviewAt(Instant.now());
        user.setStreakDays(5);
        user.setNotificationsEnabled(false);

        assertEquals(id, user.getId());
    }
}
