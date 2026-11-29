package bot.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DeckTest {

    @Test
    @DisplayName("Should successfully create a deck and return its fields")
    void shouldCreateDeck() {

        long id = 1L;
        String name = "English";
        long userId = 100L;

        Deck deck = new Deck(id, name, userId);

        assertEquals(id, deck.getId());
        assertEquals(name, deck.getName());
        assertEquals(userId, deck.getUserId());
    }

    @Test
    @DisplayName("Should successfully change deck name")
    void shouldChangeDeckName() {

        Deck deck = new Deck(1L, "English", 100L);

        deck.setName("Mathematics");

        assertEquals("Mathematics", deck.getName());
    }

    @Test
    @DisplayName("Changing deck name should not affect its ID or user ID")
    void shouldPreserveIdsWhenChangingName() {

        Deck deck = new Deck(1L, "English", 100L);

        deck.setName("Mathematics");

        assertEquals(1L, deck.getId());
        assertEquals(100L, deck.getUserId());
    }
}