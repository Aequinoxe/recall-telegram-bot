
package bot.infrastructure.repository;

import bot.domain.Deck;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JdbcDeckRepositoryTest extends JdbcRepositoryTestSupport {

    private final JdbcDeckRepository repository =
            new JdbcDeckRepository(connectionFactory);

    @Test
    void findByIdShouldReturnDeck() throws SQLException {
        UUID userId = UUID.randomUUID();
        UUID deckId = UUID.randomUUID();

        insertUser(userId);
        insertDeck(deckId, userId);

        Deck deck = repository.findById(deckId).orElseThrow();

        assertEquals(deckId, deck.getId());
        assertEquals(userId, deck.getUserId());
        assertEquals("Test deck", deck.getName());
    }

    @Test
    void findByIdShouldReturnEmptyWhenDeckDoesNotExist() {
        assertTrue(repository.findById(UUID.randomUUID()).isEmpty());
    }

    @Test
    void findByUserIdShouldReturnOnlyUsersDecks() throws SQLException {
        UUID userId = UUID.randomUUID();
        UUID anotherUserId = UUID.randomUUID();

        insertUser(userId);
        insertUser(anotherUserId);

        insertDeck(UUID.randomUUID(), userId);
        insertDeck(UUID.randomUUID(), userId);
        insertDeck(UUID.randomUUID(), anotherUserId);

        List<Deck> decks = repository.findByUserId(userId);

        assertEquals(2, decks.size());
        assertTrue(decks.stream()
                .allMatch(deck -> deck.getUserId().equals(userId)));
    }

    @Test
    void findByUserIdShouldReturnEmptyListWhenUserHasNoDecks()
            throws SQLException {
        UUID userId = UUID.randomUUID();
        insertUser(userId);

        assertTrue(repository.findByUserId(userId).isEmpty());
    }

    @Test
    void saveAndFindByIdShouldWork() throws SQLException {
        UUID userId = UUID.randomUUID();
        UUID deckId = UUID.randomUUID();

        insertUser(userId);

        Deck deck = new Deck(deckId, "English", userId);

        repository.save(deck);

        Deck savedDeck = repository.findById(deckId).orElseThrow();

        assertEquals(deckId, savedDeck.getId());
        assertEquals(userId, savedDeck.getUserId());
        assertEquals("English", savedDeck.getName());
    }

}
