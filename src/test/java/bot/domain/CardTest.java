package bot.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;


class CardTest {
    @Test
    @DisplayName("Should successfully create a card and verify its fields via getters")
    void checkCardCreation()
    {
        UUID id = UUID.randomUUID();
        UUID deckId = UUID.randomUUID();
        String front = "Apple";
        String back= "Яблоко";

        Card myCard = new Card(id, deckId, front, back);

        assertEquals(id, myCard.getId(), "Card id does not match");
        assertEquals(deckId, myCard.getDeckId(), "Deck id does not match");
        assertEquals(front, myCard.getFront(), "Front side text does not match");
        assertEquals(back, myCard.getBack(), "Back side text does not match");
    }

    @Test
    @DisplayName("Should automatically set the initial state to NEW upon creation")
    void checkDefaultCardState() {
        Card myCard = new Card(UUID.randomUUID(), UUID.randomUUID(), "Apple", "Яблоко");

        assertEquals(Card.CardState.NEW, myCard.getCardState(), "Initial card state must be NEW");
    }

    @Test
    @DisplayName("Should have different IDs for two different cards")
    void checkUniqueIdsForMultipleCards() {

        Card firstCard = new Card(UUID.randomUUID(), UUID.randomUUID(),"Apple", "Яблоко");
        Card secondCard = new Card(UUID.randomUUID(), UUID.randomUUID(), "Banana", "Банан");

        assertNotEquals(firstCard.getId(), secondCard.getId(), "Each card must have a unique auto-generated ID");
    }

    @Test
    @DisplayName("Should throw IllegalArgumentException when front text is empty or blank")
    void shouldThrowExceptionWhenFrontIsEmpty() {

        assertThrows(IllegalArgumentException.class, () -> {
            new Card(UUID.randomUUID(), UUID.randomUUID(), "", "Яблоко"); // Empty string
        }, "Should fail because front text is an empty string");

        assertThrows(IllegalArgumentException.class, () -> {
            new Card(UUID.randomUUID(), UUID.randomUUID(), "   ", "Яблоко"); // Only spaces
        }, "Should fail because front text contains only spaces");
    }

    @Test
    @DisplayName("Should throw IllegalArgumentException when back text is null")
    void shouldThrowExceptionWhenBackIsNull() {

        assertThrows(IllegalArgumentException.class, () -> {
            new Card(UUID.randomUUID(), UUID.randomUUID(), "Apple", null); // Null value
        }, "Should fail because back text is null");
    }
}