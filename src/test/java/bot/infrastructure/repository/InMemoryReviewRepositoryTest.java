
package bot.infrastructure.repository;

import bot.domain.Review;
import bot.infrastructure.memory.tests.InMemoryReviewRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class InMemoryReviewRepositoryTest {

    @Test
    @DisplayName("Should successfully create an empty repository")
    void shouldCreateRepository() {

        InMemoryReviewRepository repository =
                new InMemoryReviewRepository();

        assertNotNull(repository);
    }

    @Test
    @DisplayName("Should successfully save a review")
    void shouldSaveReview() {

        InMemoryReviewRepository repository =
                new InMemoryReviewRepository();

        Review review = new Review(
                UUID.randomUUID(),
                UUID.randomUUID(),
                Review.ReviewResult.GOOD,
                Instant.now()
        );

        repository.save(review);
    }

    @Test
    @DisplayName("Should successfully save multiple reviews")
    void shouldSaveMultipleReviews() {

        InMemoryReviewRepository repository =
                new InMemoryReviewRepository();

        Review firstReview = new Review(
                UUID.randomUUID(),
                UUID.randomUUID(),
                Review.ReviewResult.AGAIN,
                Instant.now()
        );

        Review secondReview = new Review(
                UUID.randomUUID(),
                UUID.randomUUID(),
                Review.ReviewResult.EASY,
                Instant.now()
        );

        repository.save(firstReview);
        repository.save(secondReview);
    }
}
