package bot.infrastructure.repository;

import bot.domain.User;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JdbcUserRepositoryTest extends JdbcRepositoryTestSupport {

    private final JdbcUserRepository repository =
            new JdbcUserRepository(connectionFactory);

    @Test
    void saveAndFindByIdShouldWork() {
        UUID id = UUID.randomUUID();
        User user = new User(id, "Alice");

        user.setStreakDays(5);
        user.setNotificationsEnabled(false);

        Instant reviewTime =
                Instant.parse("2026-12-01T10:15:30.123456Z");
        user.setLastReviewAt(reviewTime);

        repository.save(user);

        Optional<User> result = repository.findById(id);

        assertTrue(result.isPresent());
        assertEquals(id, result.get().getId());
        assertEquals("Alice", result.get().getName());
        assertEquals(5, result.get().getStreakDays());
        assertFalse(result.get().isNotificationsEnabled());
        assertEquals(reviewTime, result.get().getLastReviewAt());
    }

    @Test
    void saveShouldUpdateExistingUser() {
        UUID id = UUID.randomUUID();

        User user = new User(id, "Alice");
        repository.save(user);

        user.setName("Bob");
        user.setStreakDays(10);
        user.setNotificationsEnabled(false);

        repository.save(user);

        User updated = repository.findById(id).orElseThrow();

        assertEquals(id, updated.getId());
        assertEquals("Bob", updated.getName());
        assertEquals(10, updated.getStreakDays());
        assertFalse(updated.isNotificationsEnabled());
    }

    @Test
    void findByIdShouldReturnEmptyWhenUserDoesNotExist() {
        assertTrue(repository.findById(UUID.randomUUID()).isEmpty());
    }

    @Test
    void updateShouldChangeUserData() {
        UUID id = UUID.randomUUID();
        User user = new User(id, "Alice");

        repository.save(user);

        user.setName("Bob");
        user.setStreakDays(10);
        user.setNotificationsEnabled(false);

        repository.update(user);

        User updated = repository.findById(id).orElseThrow();

        assertEquals("Bob", updated.getName());
        assertEquals(10, updated.getStreakDays());
        assertFalse(updated.isNotificationsEnabled());
    }

    @Test
    void existsByIdShouldReturnCorrectResult() {
        UUID id = UUID.randomUUID();

        assertFalse(repository.existsById(id));

        repository.save(new User(id, "Alice"));

        assertTrue(repository.existsById(id));
    }

    @Test
    void saveAndFindByTelegramIdShouldWork() {
        UUID id = UUID.randomUUID();
        Long telegramId = 123456789L;
        User user = new User(id, telegramId, "Alice");

        repository.save(user);

        Optional<User> result =
                repository.findByTelegramId(telegramId);

        assertTrue(result.isPresent());
        assertEquals(id, result.get().getId());
        assertEquals(telegramId, result.get().getTelegramId());
        assertEquals("Alice", result.get().getName());
    }

    @Test
    void findByTelegramIdShouldReturnEmptyWhenUserDoesNotExist() {
        assertTrue(repository.findByTelegramId(999999999L).isEmpty());
    }
}