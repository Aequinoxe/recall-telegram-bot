
package bot.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class DeckTest {

    @Test
    @DisplayName("Should successfully create a deck and return its fields")
    void shouldCreateDeck() {

        UUID id = UUID.randomUUID();
        String name = "English";
        UUID userId = UUID.randomUUID();

        Deck deck = new Deck(id, name, userId);

        assertEquals(id, deck.getId());
        assertEquals(name, deck.getName());
        assertEquals(userId, deck.getUserId());
    }

    @Test
    @DisplayName("Should successfully change deck name")
    void shouldChangeDeckName() {

        Deck deck = new Deck(
                UUID.randomUUID(),
                "English",
                UUID.randomUUID()
        );

        deck.setName("Mathematics");

        assertEquals("Mathematics", deck.getName());
    }

    @Test
    @DisplayName("Changing deck name should not affect its ID or user ID")
    void shouldPreserveIdsWhenChangingName() {

        UUID id = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        Deck deck = new Deck(id, "English", userId);

        deck.setName("Mathematics");

        assertEquals(id, deck.getId());
        assertEquals(userId, deck.getUserId());
    }
}
