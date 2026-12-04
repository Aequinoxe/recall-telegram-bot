
package bot.application;

import bot.application.repository.ReviewRepository;
import bot.domain.Card;
import bot.domain.Deck;
import bot.domain.Review;
import bot.infrastructure.memory.tests.InMemoryCardRepository;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class DialogueTest {

    private final UUID deckId = UUID.randomUUID();

    private static class RecordingReviewRepository
            implements ReviewRepository {

        private final List<Review> savedReviews = new ArrayList<>();

        @Override
        public void save(Review review) {
            savedReviews.add(review);
        }
    }

    private List<Card> createCards() {
        return List.of(
                new Card(UUID.randomUUID(), deckId, "apple", "яблоко"),
                new Card(UUID.randomUUID(), deckId, "book", "книга"),
                new Card(UUID.randomUUID(), deckId, "house", "дом")
        );
    }

    private Dialogue createDialogue(
            List<Card> cards,
            RecordingReviewRepository reviewRepository
    ) {
        Deck deck = new Deck(
                deckId,
                "English",
                UUID.randomUUID()
        );

        InMemoryCardRepository cardRepository =
                new InMemoryCardRepository(cards);

        IdGenerator idGenerator = new IdGenerator();

        return new Dialogue(
                deck,
                cardRepository,
                reviewRepository,
                idGenerator::generate
        );
    }

    @Test
    void shouldHaveCorrectInitialState() {
        Dialogue dialogue = createDialogue(
                createCards(),
                new RecordingReviewRepository()
        );

        assertEquals(
                Dialogue.DialogueState.NOT_STARTED,
                dialogue.getCurrentState()
        );

        assertFalse(dialogue.isActive());
        assertTrue(dialogue.getCurrentCard().isEmpty());
    }

    @Test
    void shouldStartDialogueWithFirstCard() {
        List<Card> cards = createCards();

        Dialogue dialogue = createDialogue(
                cards,
                new RecordingReviewRepository()
        );

        Card firstCard = dialogue.start().orElseThrow();

        assertEquals(cards.get(0).getId(), firstCard.getId());
        assertEquals(
                cards.get(0).getId(),
                dialogue.getCurrentCard().orElseThrow().getId()
        );

        assertEquals(
                Dialogue.DialogueState.WAITING_FOR_FLIP,
                dialogue.getCurrentState()
        );

        assertTrue(dialogue.isActive());
    }

    @Test
    void shouldNotStartDialogueTwice() {
        Dialogue dialogue = createDialogue(
                createCards(),
                new RecordingReviewRepository()
        );

        dialogue.start();

        assertThrows(
                IllegalStateException.class,
                dialogue::start
        );
    }

    @Test
    void shouldFinishImmediatelyWhenDeckIsEmpty() {
        Dialogue dialogue = createDialogue(
                List.of(),
                new RecordingReviewRepository()
        );

        Optional<Card> result = dialogue.start();

        assertTrue(result.isEmpty());

        assertEquals(
                Dialogue.DialogueState.FINISHED,
                dialogue.getCurrentState()
        );

        assertFalse(dialogue.isActive());
        assertTrue(dialogue.getCurrentCard().isEmpty());
    }

    @Test
    void shouldNotFlipCardBeforeStarting() {
        Dialogue dialogue = createDialogue(
                createCards(),
                new RecordingReviewRepository()
        );

        assertThrows(
                IllegalStateException.class,
                dialogue::flipCard
        );
    }

    @Test
    void shouldFlipCardAndReturnCorrectAnswer() {
        Dialogue dialogue = createDialogue(
                createCards(),
                new RecordingReviewRepository()
        );

        dialogue.start();

        String answer = dialogue.flipCard();

        assertEquals("яблоко", answer);

        assertEquals(
                Dialogue.DialogueState.WAITING_FOR_GRADE,
                dialogue.getCurrentState()
        );

        assertTrue(dialogue.isActive());

        assertEquals(
                "apple",
                dialogue.getCurrentCard().orElseThrow().getFront()
        );
    }

    @Test
    void shouldNotFlipCardTwice() {
        Dialogue dialogue = createDialogue(
                createCards(),
                new RecordingReviewRepository()
        );

        dialogue.start();
        dialogue.flipCard();

        assertThrows(
                IllegalStateException.class,
                dialogue::flipCard
        );
    }

    @Test
    void shouldNotProcessGradeBeforeFlip() {
        RecordingReviewRepository repository =
                new RecordingReviewRepository();

        Dialogue dialogue = createDialogue(createCards(), repository);

        dialogue.start();

        assertThrows(
                IllegalStateException.class,
                () -> dialogue.processGrade(Review.ReviewResult.GOOD)
        );

        assertTrue(repository.savedReviews.isEmpty());
    }

    @Test
    void shouldNotAcceptNullGrade() {
        RecordingReviewRepository repository =
                new RecordingReviewRepository();

        Dialogue dialogue = createDialogue(createCards(), repository);

        dialogue.start();
        dialogue.flipCard();

        assertThrows(
                IllegalArgumentException.class,
                () -> dialogue.processGrade(null)
        );

        assertEquals(
                Dialogue.DialogueState.WAITING_FOR_GRADE,
                dialogue.getCurrentState()
        );

        assertTrue(repository.savedReviews.isEmpty());
    }

    @Test
    void shouldProcessAllGradesAndFinishDialogue() {
        List<Card> cards = List.of(
                new Card(UUID.randomUUID(), deckId, "apple", "яблоко"),
                new Card(UUID.randomUUID(), deckId, "book", "книга"),
                new Card(UUID.randomUUID(), deckId, "house", "дом"),
                new Card(UUID.randomUUID(), deckId, "water", "вода")
        );

        List<Review.ReviewResult> grades = List.of(
                Review.ReviewResult.AGAIN,
                Review.ReviewResult.HARD,
                Review.ReviewResult.GOOD,
                Review.ReviewResult.EASY
        );

        RecordingReviewRepository repository =
                new RecordingReviewRepository();

        Dialogue dialogue = createDialogue(cards, repository);

        assertEquals(
                cards.get(0).getId(),
                dialogue.start().orElseThrow().getId()
        );

        for (int i = 0; i < grades.size(); i++) {

            assertEquals(
                    cards.get(i).getBack(),
                    dialogue.flipCard()
            );

            Instant beforeReview = Instant.now();

            Optional<Card> nextCard =
                    dialogue.processGrade(grades.get(i));

            Instant afterReview = Instant.now();

            assertEquals(i + 1, repository.savedReviews.size());

            Review savedReview = repository.savedReviews.get(i);

            assertNotNull(savedReview.getId());
            assertEquals(cards.get(i).getId(), savedReview.getCardId());
            assertEquals(grades.get(i), savedReview.getResult());

            assertNotNull(savedReview.getReviewedAt());
            assertFalse(savedReview.getReviewedAt().isBefore(beforeReview));
            assertFalse(savedReview.getReviewedAt().isAfter(afterReview));

            if (i < grades.size() - 1) {
                assertTrue(nextCard.isPresent());

                assertEquals(
                        cards.get(i + 1).getId(),
                        nextCard.orElseThrow().getId()
                );

                assertEquals(
                        Dialogue.DialogueState.WAITING_FOR_FLIP,
                        dialogue.getCurrentState()
                );
            } else {
                assertTrue(nextCard.isEmpty());

                assertEquals(
                        Dialogue.DialogueState.FINISHED,
                        dialogue.getCurrentState()
                );

                assertFalse(dialogue.isActive());
                assertTrue(dialogue.getCurrentCard().isEmpty());
            }
        }

        assertEquals(4, repository.savedReviews.size());
    }
}
