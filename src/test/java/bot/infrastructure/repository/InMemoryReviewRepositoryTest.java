package bot.infrastructure.repository;

import bot.domain.Review;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

public class InMemoryReviewRepositoryTest {

    @Test
    @DisplayName("Should successfully create an empty repository")
    void shouldCreateRepository() {

        assertDoesNotThrow(InMemoryReviewRepository::new);
    }

    @Test
    @DisplayName("Should successfully save a review")
    void shouldSaveReview() {

        InMemoryReviewRepository repository =
                new InMemoryReviewRepository();

        Review review = new Review(
                1L,
                10L,
                Review.ReviewResult.GOOD,
                Instant.now()
        );

        assertDoesNotThrow(() -> repository.save(review));
    }

    @Test
    @DisplayName("Should successfully save multiple reviews")
    void shouldSaveMultipleReviews() {

        InMemoryReviewRepository repository =
                new InMemoryReviewRepository();

        Review firstReview = new Review(
                1L, 10L, Review.ReviewResult.AGAIN, Instant.now()
        );

        Review secondReview = new Review(
                2L, 20L, Review.ReviewResult.EASY, Instant.now()
        );

        assertDoesNotThrow(() -> {
            repository.save(firstReview);
            repository.save(secondReview);
        });
    }
}