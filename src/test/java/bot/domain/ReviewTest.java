package bot.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class ReviewTest {

    @Test
    @DisplayName("Should successfully create a review and return its fields")
    void shouldCreateReview() {

        long id = 1L;
        long cardId = 10L;
        Review.ReviewResult result = Review.ReviewResult.GOOD;
        Instant reviewedAt = Instant.parse("2026-11-29T12:00:00Z");

        Review review = new Review(id, cardId, result, reviewedAt);

        assertEquals(id, review.getId());
        assertEquals(cardId, review.getCardId());
        assertEquals(result, review.getResult());
        assertEquals(reviewedAt, review.getReviewedAt());
    }

    @Test
    @DisplayName("Should correctly store every possible review result")
    void shouldSupportAllReviewResults() {

        for (Review.ReviewResult result : Review.ReviewResult.values()) {

            Review review = new Review(
                    1L,
                    10L,
                    result,
                    Instant.now()
            );

            assertEquals(result, review.getResult());
        }
    }

    @Test
    @DisplayName("Should preserve the exact review date and time")
    void shouldPreserveReviewedAt() {

        Instant reviewedAt = Instant.parse("2026-05-15T10:30:45Z");

        Review review = new Review(
                1L,
                10L,
                Review.ReviewResult.HARD,
                reviewedAt
        );

        assertSame(reviewedAt, review.getReviewedAt());
    }
}