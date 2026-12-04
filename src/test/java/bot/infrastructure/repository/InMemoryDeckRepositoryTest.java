
package bot.infrastructure.repository;

import bot.domain.Deck;
import bot.infrastructure.memory.tests.InMemoryDeckRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class InMemoryDeckRepositoryTest {

    @Test
    @DisplayName("Should find deck by its ID")
    void shouldFindDeckById() {

        UUID userId = UUID.randomUUID();
        UUID englishId = UUID.randomUUID();
        UUID mathematicsId = UUID.randomUUID();

        Deck english = new Deck(englishId, "English", userId);
        Deck mathematics = new Deck(mathematicsId, "Mathematics", userId);

        InMemoryDeckRepository repository =
                new InMemoryDeckRepository(List.of(english, mathematics));

        Optional<Deck> result = repository.findById(mathematicsId);

        assertTrue(result.isPresent());
        assertSame(mathematics, result.orElseThrow());
    }

    @Test
    @DisplayName("Should return empty Optional when deck ID does not exist")
    void shouldReturnEmptyWhenDeckNotFound() {

        Deck english = new Deck(
                UUID.randomUUID(),
                "English",
                UUID.randomUUID()
        );

        InMemoryDeckRepository repository =
                new InMemoryDeckRepository(List.of(english));

        UUID unknownId = UUID.randomUUID();

        Optional<Deck> result = repository.findById(unknownId);

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("Should return only decks belonging to the requested user")
    void shouldFindDecksByUserId() {

        UUID firstUserId = UUID.randomUUID();
        UUID secondUserId = UUID.randomUUID();

        Deck english = new Deck(
                UUID.randomUUID(), "English", firstUserId
        );

        Deck mathematics = new Deck(
                UUID.randomUUID(), "Mathematics", secondUserId
        );

        Deck programming = new Deck(
                UUID.randomUUID(), "Programming", firstUserId
        );

        InMemoryDeckRepository repository =
                new InMemoryDeckRepository(
                        List.of(english, mathematics, programming)
                );

        List<Deck> result = repository.findByUserId(firstUserId);

        assertEquals(2, result.size());
        assertSame(english, result.get(0));
        assertSame(programming, result.get(1));
    }

    @Test
    @DisplayName("Should return empty list when user has no decks")
    void shouldReturnEmptyListWhenUserHasNoDecks() {

        UUID firstUserId = UUID.randomUUID();
        UUID secondUserId = UUID.randomUUID();

        Deck english = new Deck(
                UUID.randomUUID(), "English", firstUserId
        );

        InMemoryDeckRepository repository =
                new InMemoryDeckRepository(List.of(english));

        List<Deck> result = repository.findByUserId(secondUserId);

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("Should not be affected by changes to the original input list")
    void shouldCopyInputList() {

        UUID userId = UUID.randomUUID();
        UUID deckId = UUID.randomUUID();

        List<Deck> decks = new ArrayList<>();

        Deck english = new Deck(deckId, "English", userId);
        decks.add(english);

        InMemoryDeckRepository repository =
                new InMemoryDeckRepository(decks);

        decks.clear();

        assertTrue(repository.findById(deckId).isPresent());
        assertEquals(1, repository.findByUserId(userId).size());
    }

    @Test
    @DisplayName("Should return an independent list when searching by user ID")
    void shouldReturnIndependentList() {

        UUID userId = UUID.randomUUID();

        Deck english = new Deck(
                UUID.randomUUID(), "English", userId
        );

        InMemoryDeckRepository repository =
                new InMemoryDeckRepository(List.of(english));

        List<Deck> firstResult = repository.findByUserId(userId);

        firstResult.clear();

        List<Deck> secondResult = repository.findByUserId(userId);

        assertEquals(1, secondResult.size());
        assertSame(english, secondResult.get(0));
    }
}
