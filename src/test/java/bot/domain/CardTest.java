package bot.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class CardTest {

    @Test
    @DisplayName("Should successfully create a card and preserve its fields")
    void shouldCreateCard() {
        long id = 1L;
        long deckId = 5L;
        String front = "Apple";
        String back = "Яблоко";

        Card card = new Card(id, deckId, front, back);

        assertEquals(id, card.getId());
        assertEquals(deckId, card.getDeckId());
        assertEquals(front, card.getFront());
        assertEquals(back, card.getBack());
    }

    @Test
    @DisplayName("Should automatically set the initial state to NEW")
    void shouldInitializeDefaultCardState() {
        Card card = new Card(1L, 5L, "Apple", "Яблоко");

        assertEquals(Card.CardState.NEW, card.getCardState());
    }

    @Test
    @DisplayName("Should preserve provided IDs for different cards")
    void shouldPreserveProvidedIds() {
        Card firstCard = new Card(1L, 5L, "Apple", "Яблоко");
        Card secondCard = new Card(2L, 5L, "Banana", "Банан");

        assertEquals(1L, firstCard.getId());
        assertEquals(2L, secondCard.getId());
        assertNotEquals(firstCard.getId(), secondCard.getId());
    }

    @Test
    @DisplayName("Should throw IllegalArgumentException when front text is empty or blank")
    void shouldRejectInvalidFrontText() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new Card(1L, 10L, "", "Яблоко")
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> new Card(1L, 10L, "   ", "Яблоко")
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> new Card(1L, 10L, null, "Яблоко")
        );
    }

    @Test
    @DisplayName("Should throw IllegalArgumentException when back text is empty or blank")
    void shouldRejectInvalidBackText() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new Card(1L, 10L, "Apple", "")
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> new Card(1L, 10L, "Apple", "   ")
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> new Card(1L, 10L, "Apple", null)
        );
    }

    @Test
    @DisplayName("Should initialize spaced repetition fields")
    void shouldInitializeSpacedRepetitionFields() {
        Card card = new Card(1L, 10L, "Apple", "Яблоко");

        assertEquals(0, card.getIntervalDays());
        assertEquals(0, card.getRepetitions());
        assertEquals(2.5, card.getEaseFactor(), 0.0001);
        assertEquals(
                Card.LearningStep.FIRST,
                card.getLearningStep()
        );
        assertNull(card.getNextReviewAt());
    }

    @Test
    @DisplayName("Should define correct durations for learning steps")
    void shouldHaveCorrectLearningStepDurations() {
        assertEquals(
                Duration.ofMinutes(5),
                Card.LearningStep.FIRST.getDuration()
        );

        assertEquals(
                Duration.ofMinutes(10),
                Card.LearningStep.SECOND.getDuration()
        );
    }

    @Test
    @DisplayName("Should not allow null learning step")
    void shouldRejectNullLearningStep() {
        Card card = new Card(1L, 10L, "Apple", "Яблоко");

        assertThrows(
                IllegalArgumentException.class,
                () -> card.setLearningStep(null)
        );
    }
}