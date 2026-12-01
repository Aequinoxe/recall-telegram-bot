package bot.application;

import bot.application.repository.ReviewRepository;
import bot.domain.Card;
import bot.domain.Deck;
import bot.domain.Review;
import bot.infrastructure.repository.InMemoryCardRepository;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class DialogueTest {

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
                new Card(1L, 1L, "apple", "яблоко"),
                new Card(2L, 1L, "book", "книга"),
                new Card(3L, 1L, "house", "дом")
        );
    }

    private Dialogue createDialogue(
            List<Card> cards,
            RecordingReviewRepository reviewRepository
    ) {
        Deck deck = new Deck(1L, "English", 1L);

        InMemoryCardRepository cardRepository =
                new InMemoryCardRepository(cards);

        AtomicLong idGenerator = new AtomicLong(1);

        return new Dialogue(
                deck,
                cardRepository,
                reviewRepository,
                (card, grade, now) -> {},
                idGenerator::getAndIncrement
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

        assertEquals(1L, firstCard.getId());
        assertEquals(1L, dialogue.getCurrentCard().orElseThrow().getId());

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
                new Card(101L, 1L, "apple", "яблоко"),
                new Card(202L, 1L, "book", "книга"),
                new Card(303L, 1L, "house", "дом"),
                new Card(404L, 1L, "water", "вода")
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

        assertEquals(101L, dialogue.start().orElseThrow().getId());

        for (int i = 0; i < grades.size(); i++) {
            assertEquals(cards.get(i).getBack(), dialogue.flipCard());

            Instant beforeReview = Instant.now();

            Optional<Card> nextCard =
                    dialogue.processGrade(grades.get(i));

            Instant afterReview = Instant.now();

            assertEquals(i + 1, repository.savedReviews.size());

            Review savedReview = repository.savedReviews.get(i);

            assertEquals(i + 1, savedReview.getId());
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
    void shouldSelectOnlyDueCardsForTraining() {
        Instant now = Instant.now();

        // Новая карточка должна попасть в тренировку
        Card newCard = new Card(1L, 1L, "apple", "яблоко");

        // Карточка(вчера) должна попасть в тренировку
        Card dueCard = new Card(2L, 1L, "book", "книга");
        dueCard.setNextReviewAt(now.minus(java.time.Duration.ofDays(1)));

        // Карточка, которую нужно повторить завтра, не должна попасть в тренировку
        Card futureCard = new Card(3L, 1L, "house", "дом");
        futureCard.setNextReviewAt(now.plus(java.time.Duration.ofDays(1)));

        Dialogue dialogue = createDialogue(
                List.of(newCard, dueCard, futureCard),
                new RecordingReviewRepository()
        );

        // Проверка, что выдались только 1-я и 2-я карточки
        assertEquals(1L, dialogue.start().orElseThrow().getId());

        dialogue.flipCard();
        assertEquals(2L, dialogue.processGrade(Review.ReviewResult.GOOD).orElseThrow().getId());

        dialogue.flipCard();
        assertTrue(dialogue.processGrade(Review.ReviewResult.GOOD).isEmpty());
    }

    @Test
    void shouldUpdateCardScheduleAndSaveProgressAfterGrade() {
        Card card = new Card(1L, 1L, "apple", "яблоко");
        Deck deck = new Deck(1L, "English", 1L);
        InMemoryCardRepository cardRepository = new InMemoryCardRepository(List.of(card));
        RecordingReviewRepository reviewRepository = new RecordingReviewRepository();

        // перенос показа карточки на +1 день
        SpacedRepetitionAlgorithm testAlgorithm = (c, grade, now) ->
                c.setNextReviewAt(now.plus(java.time.Duration.ofDays(1)));

        Dialogue dialogue = new Dialogue(
                deck,
                cardRepository,
                reviewRepository,
                testAlgorithm,
                new AtomicLong(1)::getAndIncrement
        );

        dialogue.start();
        dialogue.flipCard();
        dialogue.processGrade(Review.ReviewResult.GOOD);

        // Проверяем, что дата обновилась и карточка больше не попадает в выборку на сегодня
        assertNotNull(card.getNextReviewAt());
        assertTrue(cardRepository.findDueCardsByDeckId(1L, Instant.now()).isEmpty());
    }

}