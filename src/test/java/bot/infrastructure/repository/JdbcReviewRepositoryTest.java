package bot.infrastructure.repository;

import bot.domain.Review;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JdbcReviewRepositoryTest extends JdbcRepositoryTestSupport {

    private final JdbcReviewRepository repository =
            new JdbcReviewRepository(connectionFactory);

    @Test
    void saveShouldInsertReviewIntoDatabase() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID deckId = UUID.randomUUID();
        UUID cardId = UUID.randomUUID();
        UUID reviewId = UUID.randomUUID();

        insertUser(userId);
        insertDeck(deckId, userId);
        insertCard(cardId, deckId);

        Instant reviewedAt =
                Instant.parse("2026-12-01T10:15:30.123456Z");

        Review review = new Review(
                reviewId,
                cardId,
                Review.ReviewResult.GOOD,
                reviewedAt
        );

        repository.save(review);

        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     SELECT id, card_id, result, reviewed_at
                     FROM reviews
                     WHERE id = ?
                     """)) {

            statement.setObject(1, reviewId);

            try (ResultSet resultSet = statement.executeQuery()) {
                assertTrue(resultSet.next());

                assertEquals(reviewId, resultSet.getObject("id", UUID.class));
                assertEquals(cardId, resultSet.getObject("card_id", UUID.class));
                assertEquals("GOOD", resultSet.getString("result"));

                Timestamp timestamp =
                        resultSet.getTimestamp("reviewed_at");

                assertEquals(reviewedAt, timestamp.toInstant());
                assertFalse(resultSet.next());
            }
        }
    }

    @Test
    void saveShouldNotDuplicateOrOverwriteExistingReview() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID deckId = UUID.randomUUID();
        UUID cardId = UUID.randomUUID();
        UUID reviewId = UUID.randomUUID();

        insertUser(userId);
        insertDeck(deckId, userId);
        insertCard(cardId, deckId);

        Instant firstReviewedAt =
                Instant.parse("2026-12-01T10:15:30.123456Z");

        Instant secondReviewedAt =
                Instant.parse("2026-12-02T10:15:30.123456Z");

        Review firstReview = new Review(
                reviewId,
                cardId,
                Review.ReviewResult.GOOD,
                firstReviewedAt
        );

        Review secondReview = new Review(
                reviewId,
                cardId,
                Review.ReviewResult.AGAIN,
                secondReviewedAt
        );

        repository.save(firstReview);
        repository.save(secondReview);

        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     SELECT id, card_id, result, reviewed_at
                     FROM reviews
                     WHERE id = ?
                     """)) {

            statement.setObject(1, reviewId);

            try (ResultSet resultSet = statement.executeQuery()) {
                assertTrue(resultSet.next());

                assertEquals(reviewId, resultSet.getObject("id", UUID.class));
                assertEquals(cardId, resultSet.getObject("card_id", UUID.class));

                //Первоначальная оценка не должна измениться
                assertEquals("GOOD", resultSet.getString("result"));

                //Первоначальное время не должно измениться
                Timestamp timestamp =
                        resultSet.getTimestamp("reviewed_at");

                assertEquals(firstReviewedAt, timestamp.toInstant());

                //Вторая запись с таким ID не должна появиться
                assertFalse(resultSet.next());
            }
        }
    }
}