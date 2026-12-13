package bot.application;

import bot.application.repository.ReviewRepository;
import bot.domain.Card;
import bot.domain.Deck;
import bot.domain.Review;
import bot.infrastructure.memory.InMemoryCardRepository;

import org.junit.jupiter.api.Test;

import java.time.Duration;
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

    private static class RecordingCardRepository extends InMemoryCardRepository {

        private final List<Card> updatedCards = new ArrayList<>();

        public RecordingCardRepository(List<Card> cards) {
            super(cards);
        }

        @Override
        public void update(Card card) {
            updatedCards.add(card);
            super.update(card);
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
        InMemoryCardRepository cardRepository =
                new InMemoryCardRepository(cards);

        return createDialogue(cardRepository, reviewRepository);
    }

    private Dialogue createDialogue(
            InMemoryCardRepository cardRepository,
            RecordingReviewRepository reviewRepository
    ) {
        Deck deck = new Deck(
                deckId,
                "English",
                UUID.randomUUID()
        );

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

    @Test
    void shouldSaveCardProgressAndReviewAfterGrade() {
        Card card = createCards().get(0);

        RecordingCardRepository cardRepository =
                new RecordingCardRepository(List.of(card));

        RecordingReviewRepository reviewRepository =
                new RecordingReviewRepository();

        Dialogue dialogue = createDialogue(cardRepository, reviewRepository);

        dialogue.start();
        dialogue.flipCard();

        Instant beforeReview = Instant.now();

        dialogue.processGrade(Review.ReviewResult.GOOD);

        Instant afterReview = Instant.now();

        assertEquals(1, cardRepository.updatedCards.size());
        assertEquals(1, reviewRepository.savedReviews.size());

        Card updatedCard = cardRepository.findById(card.getId()).orElseThrow();

        assertEquals(Card.CardState.LEARNING, updatedCard.getCardState());
        assertEquals(Card.LearningStep.SECOND, updatedCard.getLearningStep());

        assertEquals(0, updatedCard.getIntervalDays());
        assertEquals(0, updatedCard.getRepetitions());

        assertScheduledAt(
                updatedCard.getNextReviewAt(),
                beforeReview,
                afterReview,
                Duration.ofMinutes(10)
        );

        Review savedReview = reviewRepository.savedReviews.get(0);

        assertEquals(card.getId(), savedReview.getCardId());
        assertEquals(Review.ReviewResult.GOOD, savedReview.getResult());
    }

    @Test
    void shouldScheduleNewCardForAgainAfterFiveMinutes() {
        Card card = createCards().get(0);

        RecordingCardRepository cardRepository =
                new RecordingCardRepository(List.of(card));

        RecordingReviewRepository reviewRepository =
                new RecordingReviewRepository();

        Dialogue dialogue = createDialogue(cardRepository, reviewRepository);

        dialogue.start();
        dialogue.flipCard();

        Instant beforeReview = Instant.now();

        dialogue.processGrade(Review.ReviewResult.AGAIN);

        Instant afterReview = Instant.now();

        assertEquals(Card.CardState.LEARNING, card.getCardState());
        assertEquals(Card.LearningStep.FIRST, card.getLearningStep());

        assertScheduledAt(
                card.getNextReviewAt(),
                beforeReview,
                afterReview,
                Duration.ofMinutes(5)
        );

        assertEquals(1, cardRepository.updatedCards.size());
    }

    @Test
    void shouldKeepFirstLearningStepAfterHard() {
        Card card = createCards().get(0);

        RecordingCardRepository cardRepository =
                new RecordingCardRepository(List.of(card));

        RecordingReviewRepository reviewRepository =
                new RecordingReviewRepository();

        Dialogue dialogue = createDialogue(cardRepository, reviewRepository);

        dialogue.start();
        dialogue.flipCard();

        Instant beforeReview = Instant.now();

        dialogue.processGrade(Review.ReviewResult.HARD);

        Instant afterReview = Instant.now();

        assertEquals(Card.CardState.LEARNING, card.getCardState());
        assertEquals(Card.LearningStep.FIRST, card.getLearningStep());

        assertScheduledAt(
                card.getNextReviewAt(),
                beforeReview,
                afterReview,
                Duration.ofMinutes(5)
        );
    }

    @Test
    void shouldGraduateNewCardAfterEasy() {
        Card card = createCards().get(0);

        RecordingCardRepository cardRepository =
                new RecordingCardRepository(List.of(card));

        RecordingReviewRepository reviewRepository =
                new RecordingReviewRepository();

        Dialogue dialogue = createDialogue(cardRepository, reviewRepository);

        dialogue.start();
        dialogue.flipCard();

        Instant beforeReview = Instant.now();

        dialogue.processGrade(Review.ReviewResult.EASY);

        Instant afterReview = Instant.now();

        assertEquals(Card.CardState.REVIEW, card.getCardState());
        assertEquals(4, card.getIntervalDays());
        assertEquals(1, card.getRepetitions());

        assertScheduledAt(
                card.getNextReviewAt(),
                beforeReview,
                afterReview,
                Duration.ofDays(4)
        );
    }

    @Test
    void shouldMoveReviewCardToRelearningAfterAgain() {
        Card card = createCards().get(0);

        card.setCardState(Card.CardState.REVIEW);
        card.setIntervalDays(10);
        card.setRepetitions(2);
        card.setNextReviewAt(Instant.now().minusSeconds(60));

        RecordingCardRepository cardRepository =
                new RecordingCardRepository(List.of(card));

        RecordingReviewRepository reviewRepository =
                new RecordingReviewRepository();

        Dialogue dialogue = createDialogue(cardRepository, reviewRepository);

        dialogue.start();
        dialogue.flipCard();

        Instant beforeReview = Instant.now();

        dialogue.processGrade(Review.ReviewResult.AGAIN);

        Instant afterReview = Instant.now();

        assertEquals(Card.CardState.RELEARNING, card.getCardState());
        assertEquals(Card.LearningStep.FIRST, card.getLearningStep());

        assertEquals(0, card.getIntervalDays());
        assertEquals(0, card.getRepetitions());

        assertScheduledAt(
                card.getNextReviewAt(),
                beforeReview,
                afterReview,
                Duration.ofMinutes(5)
        );
    }

    private void assertScheduledAt(
            Instant scheduledAt,
            Instant beforeReview,
            Instant afterReview,
            Duration expectedDelay
    ) {
        assertNotNull(scheduledAt);

        assertFalse(
                scheduledAt.isBefore(beforeReview.plus(expectedDelay))
        );

        assertFalse(
                scheduledAt.isAfter(afterReview.plus(expectedDelay))
        );
    }
}