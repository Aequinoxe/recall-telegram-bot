package bot.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;


class CardTest {

    private Card createCard() {
        return new Card(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Apple",
                "Яблоко"
        );
    }

    private void assertCardCreationFails(
            UUID id,
            UUID deckId,
            String front,
            String back
    ) {
        try {
            new Card(id, deckId, front, back);
        } catch (IllegalArgumentException expected) {
            return;
        }

        fail("Expected IllegalArgumentException");
    }

    private void assertNullLearningStepRejected(Card card) {
        try {
            card.setLearningStep(null);
        } catch (IllegalArgumentException expected) {
            return;
        }

        fail("Expected IllegalArgumentException");
    }

    @Test
    @DisplayName("Should successfully create a card and preserve its fields")
    void shouldCreateCard() {
        UUID id = UUID.randomUUID();
        UUID deckId = UUID.randomUUID();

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
        Card card = createCard();

        assertEquals(Card.CardState.NEW, card.getCardState());
    }

    @Test
    @DisplayName("Should preserve provided IDs for different cards")
    void shouldPreserveProvidedIds() {
        UUID deckId = UUID.randomUUID();

        UUID firstId = UUID.randomUUID();
        UUID secondId = UUID.randomUUID();

        Card firstCard = new Card(
                firstId,
                deckId,
                "Apple",
                "Яблоко"
        );

        Card secondCard = new Card(
                secondId,
                deckId,
                "Banana",
                "Банан"
        );

        assertEquals(firstId, firstCard.getId());
        assertEquals(secondId, secondCard.getId());
        assertNotEquals(firstCard.getId(), secondCard.getId());
    }

    @Test
    @DisplayName("Should reject null IDs")
    void shouldRejectNullIds() {
        UUID id = UUID.randomUUID();
        UUID deckId = UUID.randomUUID();

        assertCardCreationFails(
                null,
                deckId,
                "Apple",
                "Яблоко"
        );

        assertCardCreationFails(
                id,
                null,
                "Apple",
                "Яблоко"
        );
    }

    @Test
    @DisplayName("Should throw IllegalArgumentException when front text is empty or blank")
    void shouldRejectInvalidFrontText() {
        UUID deckId = UUID.randomUUID();

        assertCardCreationFails(
                UUID.randomUUID(),
                deckId,
                "",
                "Яблоко"
        );

        assertCardCreationFails(
                UUID.randomUUID(),
                deckId,
                "   ",
                "Яблоко"
        );

        assertCardCreationFails(
                UUID.randomUUID(),
                deckId,
                null,
                "Яблоко"
        );
    }

    @Test
    @DisplayName("Should throw IllegalArgumentException when back text is empty or blank")
    void shouldRejectInvalidBackText() {
        UUID deckId = UUID.randomUUID();

        assertCardCreationFails(
                UUID.randomUUID(),
                deckId,
                "Apple",
                ""
        );

        assertCardCreationFails(
                UUID.randomUUID(),
                deckId,
                "Apple",
                "   "
        );

        assertCardCreationFails(
                UUID.randomUUID(),
                deckId,
                "Apple",
                null
        );
    }

    @Test
    @DisplayName("Should initialize spaced repetition fields")
    void shouldInitializeSpacedRepetitionFields() {
        Card card = createCard();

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
        Card card = createCard();

        assertNullLearningStepRejected(card);
    }
}
