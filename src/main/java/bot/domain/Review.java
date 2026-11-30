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
        EASY,
    }

    public Review(UUID id, UUID cardId, ReviewResult result, Instant reviewedAt) {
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
