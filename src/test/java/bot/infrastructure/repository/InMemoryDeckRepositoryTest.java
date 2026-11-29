package bot.infrastructure.repository;

import bot.domain.Deck;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class InMemoryDeckRepositoryTest {

    @Test
    @DisplayName("Should find deck by its ID")
    void shouldFindDeckById() {

        Deck english = new Deck(1L, "English", 100L);
        Deck mathematics = new Deck(2L, "Mathematics", 100L);

        InMemoryDeckRepository repository =
                new InMemoryDeckRepository(List.of(english, mathematics));

        Optional<Deck> result = repository.findById(2L);

        assertTrue(result.isPresent());
        assertSame(mathematics, result.orElseThrow());
    }

    @Test
    @DisplayName("Should return empty Optional when deck ID does not exist")
    void shouldReturnEmptyWhenDeckNotFound() {

        Deck english = new Deck(1L, "English", 100L);

        InMemoryDeckRepository repository =
                new InMemoryDeckRepository(List.of(english));

        Optional<Deck> result = repository.findById(999L);

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("Should return only decks belonging to the requested user")
    void shouldFindDecksByUserId() {

        Deck english = new Deck(1L, "English", 100L);
        Deck mathematics = new Deck(2L, "Mathematics", 200L);
        Deck programming = new Deck(3L, "Programming", 100L);

        InMemoryDeckRepository repository =
                new InMemoryDeckRepository(
                        List.of(english, mathematics, programming)
                );

        List<Deck> result = repository.findByUserId(100L);

        assertEquals(2, result.size());
        assertSame(english, result.get(0));
        assertSame(programming, result.get(1));
    }

    @Test
    @DisplayName("Should return empty list when user has no decks")
    void shouldReturnEmptyListWhenUserHasNoDecks() {

        Deck english = new Deck(1L, "English", 100L);

        InMemoryDeckRepository repository =
                new InMemoryDeckRepository(List.of(english));

        List<Deck> result = repository.findByUserId(200L);

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("Should not be affected by changes to the original input list")
    void shouldCopyInputList() {

        List<Deck> decks = new ArrayList<>();

        Deck english = new Deck(1L, "English", 100L);
        decks.add(english);

        InMemoryDeckRepository repository =
                new InMemoryDeckRepository(decks);

        decks.clear();

        assertTrue(repository.findById(1L).isPresent());
        assertEquals(1, repository.findByUserId(100L).size());
    }

    @Test
    @DisplayName("Should return an independent list when searching by user ID")
    void shouldReturnIndependentList() {

        Deck english = new Deck(1L, "English", 100L);

        InMemoryDeckRepository repository =
                new InMemoryDeckRepository(List.of(english));

        List<Deck> firstResult = repository.findByUserId(100L);

        firstResult.clear();

        List<Deck> secondResult = repository.findByUserId(100L);

        assertEquals(1, secondResult.size());
        assertSame(english, secondResult.get(0));
    }
}