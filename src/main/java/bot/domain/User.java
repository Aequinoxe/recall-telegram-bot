
package bot.domain;

import java.time.Instant;
import java.util.UUID;

public class User {
    private final UUID id;
    private String name;
    private Instant lastReviewAt;
    private int streakDays;
    private boolean notificationsEnabled;
    private final Long telegramId;

    public User(UUID id, Long telegramId, String name) {
        if (id == null) {
            throw new IllegalArgumentException("User ID cannot be null");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("User name cannot be empty");
        }

        this.id = id;
        this.telegramId = telegramId;
        this.name = name;
        this.notificationsEnabled = true;
    }

    public User(UUID id, String name) {
        this(id, null, name); //вызывает конструктор выше
    }

    public UUID getId() {
        return id;
    }

    public Long getTelegramId() {
        return telegramId;
    }

    public String getName() {
        return name;
    }

    public Instant getLastReviewAt() {
        return lastReviewAt;
    }

    public int getStreakDays() {
        return streakDays;
    }

    public boolean isNotificationsEnabled() {
        return notificationsEnabled;
    }

    public void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("User name cannot be empty");
        }
        this.name = name;
    }

    public void setLastReviewAt(Instant lastReviewAt) {
        this.lastReviewAt = lastReviewAt;
    }

    public void setStreakDays(int streakDays) {
        if (streakDays < 0) {
            throw new IllegalArgumentException("Streak days cannot be negative");
        }
        this.streakDays = streakDays;
    }

    public void setNotificationsEnabled(boolean notificationsEnabled) {
        this.notificationsEnabled = notificationsEnabled;
    }
}