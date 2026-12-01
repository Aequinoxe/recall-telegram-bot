package bot.application;

import bot.domain.Card;
import bot.domain.Review;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

public class SpacedRepetitionService {

    private static final int FIRST_INTERVAL_DAYS = 1;
    private static final int SECOND_INTERVAL_DAYS = 3;
    private static final int EASY_GRADUATING_INTERVAL_DAYS = 4;

    private static final int MAX_INTERVAL_DAYS = 1825;

    private static final double MIN_EASE_FACTOR = 1.3;
    private static final double HARD_INTERVAL_MULTIPLIER = 1.2;
    private static final double EASY_INTERVAL_BONUS = 0.3;

    public void processReview(
            Card card,
            Review.ReviewResult result,
            Instant reviewedAt
    ) {
        // Syntactic sugar for exceptions: if (obj == null) throw new NullPointerException; else return obj;
        Objects.requireNonNull(card, "Card cannot be null");
        Objects.requireNonNull(result, "Review result cannot be null");
        Objects.requireNonNull(reviewedAt, "Review time cannot be null");

        switch (card.getCardState()) {
            case NEW, LEARNING, RELEARNING ->
                    processLearning(card, result, reviewedAt);

            case REVIEW ->
                    processLongTermReview(card, result, reviewedAt);
        }
    }

    private void processLearning(
            Card card,
            Review.ReviewResult result,
            Instant reviewedAt
    ) {
        switch (result) {
            case AGAIN -> {
                enterLearningIfNew(card);

                card.setLearningStep(Card.LearningStep.FIRST);

                schedule(
                        card,
                        reviewedAt,
                        Card.LearningStep.FIRST.getDuration()
                );
            }

            case HARD -> {
                enterLearningIfNew(card);

                // Stay on the current step and retry after its duration. (basically, do nothing)
                schedule(
                        card,
                        reviewedAt,
                        card.getLearningStep().getDuration()
                );
            }

            case GOOD -> {
                enterLearningIfNew(card);

                if (card.getLearningStep() == Card.LearningStep.FIRST) {
                    card.setLearningStep(Card.LearningStep.SECOND);

                    schedule(
                            card,
                            reviewedAt,
                            Card.LearningStep.SECOND.getDuration()
                    );
                } else {
                    graduate(
                            card,
                            FIRST_INTERVAL_DAYS,
                            reviewedAt
                    );
                }
            }

            case EASY -> graduate(
                    card,
                    EASY_GRADUATING_INTERVAL_DAYS,
                    reviewedAt
            );
        }
    }

    private void processLongTermReview(
            Card card,
            Review.ReviewResult result,
            Instant reviewedAt
    ) {
        if (result == Review.ReviewResult.AGAIN) {
            updateEaseFactor(card, result);

            card.setCardState(Card.CardState.RELEARNING);
            card.setLearningStep(Card.LearningStep.FIRST);
            card.setRepetitions(0);
            card.setIntervalDays(0);

            schedule(
                    card,
                    reviewedAt,
                    Card.LearningStep.FIRST.getDuration()
            );

            return;
        }

        updateEaseFactor(card, result);

        int nextInterval = calculateNextInterval(card, result);

        card.setIntervalDays(nextInterval);
        card.setRepetitions(card.getRepetitions() + 1);

        card.setNextReviewAt(
                reviewedAt.plus(Duration.ofDays(nextInterval))
        );
    }

    private int calculateNextInterval(
            Card card,
            Review.ReviewResult result
    ) {
        int currentInterval = card.getIntervalDays();

        // The first long-term review has specific interval
        if (currentInterval <= FIRST_INTERVAL_DAYS) {   // '<=' might be a little sloppy here
            return switch (result) {
                case HARD -> 2;
                case GOOD -> SECOND_INTERVAL_DAYS;
                case EASY -> EASY_GRADUATING_INTERVAL_DAYS;
                case AGAIN -> throw new IllegalArgumentException(
                        "AGAIN is handled separately"
                );
            };
        }

        double multiplier = switch (result) {
            case HARD -> HARD_INTERVAL_MULTIPLIER;
            case GOOD -> card.getEaseFactor();
            case EASY -> card.getEaseFactor() + EASY_INTERVAL_BONUS;
            case AGAIN -> throw new IllegalArgumentException(
                    "AGAIN is handled separately"
            );
        };

        int calculatedInterval = (int) Math.ceil(
                currentInterval * multiplier
        );

        return Math.min(calculatedInterval, MAX_INTERVAL_DAYS);  //  in order to avoid repetitions after 250 years...
    }

    private void updateEaseFactor(
            Card card,
            Review.ReviewResult result
    ) {
        int quality = switch (result) {
            case AGAIN -> 0;
            case HARD -> 3;
            case GOOD -> 4;
            case EASY -> 5;
        };

        int difference = 5 - quality;  //easy = +0.1; good = same; hard = - 0.14; again = - 0.32

        double newEaseFactor = card.getEaseFactor()
                + 0.1
                - difference * (0.08 + difference * 0.02);

        card.setEaseFactor(
                Math.max(MIN_EASE_FACTOR, newEaseFactor)  //  EF cannot be less then 1.3!
        );
    }

    private void enterLearningIfNew(Card card) {
        if (card.getCardState() == Card.CardState.NEW) {
            card.setCardState(Card.CardState.LEARNING);
        }
    }

    private void graduate(
            Card card,
            int intervalDays,
            Instant reviewedAt
    ) {
        card.setCardState(Card.CardState.REVIEW);
        card.setLearningStep(Card.LearningStep.FIRST);  // we set short-step into first as a default value
        card.setIntervalDays(intervalDays);   // it depends on which method calls graduate
        card.setRepetitions(card.getRepetitions() + 1);

        card.setNextReviewAt(
                reviewedAt.plus(Duration.ofDays(intervalDays))
        );
    }

    private void schedule(
            Card card,
            Instant reviewedAt,
            Duration interval
    ) {
        card.setNextReviewAt(reviewedAt.plus(interval));
    }
}