package bot.domain;

import java.util.UUID;

public class Deck {
    private final UUID id;
    private String name;
    private final UUID userId;

    public Deck(UUID id, String name, UUID userId) {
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
        this.name = name;
    }
}
