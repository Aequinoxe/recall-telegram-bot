
package bot.infrastructure.repository;

import bot.domain.Card;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JdbcCardRepositoryTest extends JdbcRepositoryTestSupport {

    private final JdbcCardRepository repository =
            new JdbcCardRepository(connectionFactory);

    @Test
    void findByDeckIdShouldReturnCards() throws SQLException {
        UUID userId = UUID.randomUUID();
        UUID deckId = UUID.randomUUID();
        UUID cardId = UUID.randomUUID();

        insertUser(userId);
        insertDeck(deckId, userId);
        insertCard(cardId, deckId);

        List<Card> cards = repository.findByDeckId(deckId);

        assertEquals(1, cards.size());

        Card card = cards.get(0);

        assertEquals(cardId, card.getId());
        assertEquals(deckId, card.getDeckId());
        assertEquals("Question", card.getFront());
        assertEquals("Answer", card.getBack());
        assertEquals(Card.CardState.NEW, card.getCardState());
        assertEquals(0, card.getIntervalDays());
        assertEquals(0, card.getRepetitions());
        assertNull(card.getNextReviewAt());
    }

    @Test
    void findByDeckIdShouldReturnEmptyListWhenDeckHasNoCards()
            throws SQLException {
        UUID userId = UUID.randomUUID();
        UUID deckId = UUID.randomUUID();

        insertUser(userId);
        insertDeck(deckId, userId);

        assertTrue(repository.findByDeckId(deckId).isEmpty());
    }

    @Test
    void findByDeckIdShouldReadCardReviewData() throws SQLException {
        UUID userId = UUID.randomUUID();
        UUID deckId = UUID.randomUUID();
        UUID cardId = UUID.randomUUID();

        Instant nextReview =
                Instant.parse("2026-12-10T12:00:00.123456Z");

        insertUser(userId);
        insertDeck(deckId, userId);

        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     INSERT INTO cards
                     (id, deck_id, front, back, next_review_at,
                      interval_days, repetitions, state)
                     VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                     """)) {

            statement.setObject(1, cardId);
            statement.setObject(2, deckId);
            statement.setString(3, "Front");
            statement.setString(4, "Back");
            statement.setTimestamp(5, Timestamp.from(nextReview));
            statement.setInt(6, 7);
            statement.setInt(7, 3);
            statement.setString(8, "REVIEW");

            statement.executeUpdate();
        }

        Card card = repository.findByDeckId(deckId).get(0);

        assertEquals(nextReview, card.getNextReviewAt());
        assertEquals(7, card.getIntervalDays());
        assertEquals(3, card.getRepetitions());
        assertEquals(Card.CardState.REVIEW, card.getCardState());
    }
}
