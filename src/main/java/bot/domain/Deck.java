
package bot.domain;

import java.util.UUID;

public class Deck {
    private final UUID id;
    private String name;
    private final UUID userId;

    public Deck(UUID id, String name, UUID userId) {
        if (id == null) {
            throw new IllegalArgumentException("Deck ID cannot be null");
        }
        if (userId == null) {
            throw new IllegalArgumentException("User ID cannot be null");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Deck name cannot be empty");
        }

        this.id = id;
        this.name = name;
        this.userId = userId;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public UUID getUserId() {
        return userId;
    }

    public void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Deck name cannot be empty");
        }
        this.name = name;
    }
}
