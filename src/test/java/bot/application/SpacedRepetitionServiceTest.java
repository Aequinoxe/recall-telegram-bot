
package bot.application;

import bot.domain.Card;
import bot.domain.Review;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class SpacedRepetitionServiceTest {

    private final SpacedRepetitionService service =
            new SpacedRepetitionService();

    private final Instant reviewTime =
            Instant.parse("2026-12-01T10:00:00Z");

    private Card createCard() {
        return new Card(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "apple",
                "яблоко"
        );
    }

    private Card createReviewCard(int intervalDays) {
        Card card = createCard();

        card.setCardState(Card.CardState.REVIEW);
        card.setIntervalDays(intervalDays);
        card.setRepetitions(2);

        return card;
    }

    private void graduateWithGood(Card card) {
        service.processReview(
                card,
                Review.ReviewResult.GOOD,
                reviewTime
        );

        service.processReview(
                card,
                Review.ReviewResult.GOOD,
                reviewTime.plus(Duration.ofMinutes(10))
        );
    }

    @Test
    void shouldStartLearningAfterAgain() {
        Card card = createCard();

        service.processReview(
                card,
                Review.ReviewResult.AGAIN,
                reviewTime
        );

        assertEquals(Card.CardState.LEARNING, card.getCardState());
        assertEquals(
                Card.LearningStep.FIRST,
                card.getLearningStep()
        );
        assertEquals(
                reviewTime.plus(Duration.ofMinutes(5)),
                card.getNextReviewAt()
        );
    }

    @Test
    void shouldAdvanceToSecondLearningStepAfterGood() {
        Card card = createCard();

        service.processReview(
                card,
                Review.ReviewResult.GOOD,
                reviewTime
        );

        assertEquals(Card.CardState.LEARNING, card.getCardState());
        assertEquals(
                Card.LearningStep.SECOND,
                card.getLearningStep()
        );
        assertEquals(
                reviewTime.plus(Duration.ofMinutes(10)),
                card.getNextReviewAt()
        );
    }

    @Test
    void shouldGraduateAfterTwoGoodAnswers() {
        Card card = createCard();

        graduateWithGood(card);

        assertEquals(Card.CardState.REVIEW, card.getCardState());
        assertEquals(
                Card.LearningStep.FIRST,
                card.getLearningStep()
        );
        assertEquals(1, card.getIntervalDays());
        assertEquals(1, card.getRepetitions());

        assertEquals(
                reviewTime.plus(Duration.ofMinutes(10))
                        .plus(Duration.ofDays(1)),
                card.getNextReviewAt()
        );
    }

    @Test
    void shouldRepeatCurrentStepAfterHard() {
        Card card = createCard();

        service.processReview(
                card,
                Review.ReviewResult.HARD,
                reviewTime
        );

        assertEquals(Card.CardState.LEARNING, card.getCardState());
        assertEquals(
                Card.LearningStep.FIRST,
                card.getLearningStep()
        );
        assertEquals(
                reviewTime.plus(Duration.ofMinutes(5)),
                card.getNextReviewAt()
        );
    }

    @Test
    void shouldGraduateImmediatelyAfterEasy() {
        Card card = createCard();

        service.processReview(
                card,
                Review.ReviewResult.EASY,
                reviewTime
        );

        assertEquals(Card.CardState.REVIEW, card.getCardState());
        assertEquals(
                Card.LearningStep.FIRST,
                card.getLearningStep()
        );
        assertEquals(4, card.getIntervalDays());
        assertEquals(1, card.getRepetitions());

        assertEquals(
                reviewTime.plus(Duration.ofDays(4)),
                card.getNextReviewAt()
        );
    }

    @Test
    void shouldEnterRelearningAfterAgainInReview() {
        Card card = createReviewCard(10);
        card.setRepetitions(4);

        service.processReview(
                card,
                Review.ReviewResult.AGAIN,
                reviewTime
        );

        assertEquals(
                Card.CardState.RELEARNING,
                card.getCardState()
        );
        assertEquals(
                Card.LearningStep.FIRST,
                card.getLearningStep()
        );
        assertEquals(0, card.getIntervalDays());
        assertEquals(0, card.getRepetitions());

        assertEquals(1.7, card.getEaseFactor(), 0.0001);

        assertEquals(
                reviewTime.plus(Duration.ofMinutes(5)),
                card.getNextReviewAt()
        );
    }

    @Test
    void shouldGraduateFromRelearningAfterTwoGoodAnswers() {
        Card card = createReviewCard(10);

        service.processReview(
                card,
                Review.ReviewResult.AGAIN,
                reviewTime
        );

        service.processReview(
                card,
                Review.ReviewResult.GOOD,
                reviewTime.plus(Duration.ofMinutes(5))
        );

        service.processReview(
                card,
                Review.ReviewResult.GOOD,
                reviewTime.plus(Duration.ofMinutes(15))
        );

        assertEquals(Card.CardState.REVIEW, card.getCardState());
        assertEquals(1, card.getIntervalDays());
        assertEquals(1, card.getRepetitions());
    }

    @Test
    void shouldUseDifferentIntervalsForLongTermGrades() {
        Card hardCard = createReviewCard(3);
        Card goodCard = createReviewCard(3);
        Card easyCard = createReviewCard(3);

        service.processReview(
                hardCard,
                Review.ReviewResult.HARD,
                reviewTime
        );

        service.processReview(
                goodCard,
                Review.ReviewResult.GOOD,
                reviewTime
        );

        service.processReview(
                easyCard,
                Review.ReviewResult.EASY,
                reviewTime
        );

        assertEquals(4, hardCard.getIntervalDays());
        assertEquals(8, goodCard.getIntervalDays());
        assertEquals(9, easyCard.getIntervalDays());

        assertEquals(2.36, hardCard.getEaseFactor(), 0.0001);
        assertEquals(2.5, goodCard.getEaseFactor(), 0.0001);
        assertEquals(2.6, easyCard.getEaseFactor(), 0.0001);
    }

    @Test
    void shouldUseSpecialIntervalsForFirstLongTermReview() {
        Card hardCard = createReviewCard(1);
        Card goodCard = createReviewCard(1);
        Card easyCard = createReviewCard(1);

        service.processReview(
                hardCard,
                Review.ReviewResult.HARD,
                reviewTime
        );

        service.processReview(
                goodCard,
                Review.ReviewResult.GOOD,
                reviewTime
        );

        service.processReview(
                easyCard,
                Review.ReviewResult.EASY,
                reviewTime
        );

        assertEquals(2, hardCard.getIntervalDays());
        assertEquals(3, goodCard.getIntervalDays());
        assertEquals(4, easyCard.getIntervalDays());
    }

    @Test
    void shouldNotAllowEaseFactorBelowMinimum() {
        Card card = createReviewCard(10);
        card.setEaseFactor(1.35);

        service.processReview(
                card,
                Review.ReviewResult.AGAIN,
                reviewTime
        );

        assertEquals(1.3, card.getEaseFactor(), 0.0001);
    }

    @Test
    void shouldRejectNullArguments() {
        Card card = createCard();

        assertNullArgumentRejected(
                null,
                Review.ReviewResult.GOOD,
                reviewTime
        );

        assertNullArgumentRejected(
                card,
                null,
                reviewTime
        );

        assertNullArgumentRejected(
                card,
                Review.ReviewResult.GOOD,
                null
        );
    }

    private void assertNullArgumentRejected(
            Card card,
            Review.ReviewResult result,
            Instant time
    ) {
        try {
            service.processReview(card, result, time);
        } catch (NullPointerException expected) {
            return;
        }

        fail("Expected NullPointerException");
    }
}
