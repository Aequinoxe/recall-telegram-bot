
package bot.domain;

import java.time.Instant;
import java.util.UUID;

// Immutable class
public class Review {

    private final UUID id;
    private final UUID cardId;
    private final ReviewResult result;
    private final Instant reviewedAt;

    public enum ReviewResult {
        AGAIN,
        HARD,
        GOOD,
        EASY
    }

    public Review(
            UUID id,
            UUID cardId,
            ReviewResult result,
            Instant reviewedAt
    ) {
        if (id == null) {
            throw new IllegalArgumentException("Review ID cannot be null");
        }

        if (cardId == null) {
            throw new IllegalArgumentException("Card ID cannot be null");
        }

        if (result == null) {
            throw new IllegalArgumentException("Review result cannot be null");
        }

        if (reviewedAt == null) {
            throw new IllegalArgumentException("Review time cannot be null");
        }

        this.id = id;
        this.cardId = cardId;
        this.result = result;
        this.reviewedAt = reviewedAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getCardId() {
        return cardId;
    }

    public ReviewResult getResult() {
        return result;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }
}
