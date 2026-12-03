package bot.infrastructure.repository;

import bot.domain.Card;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class InMemoryCardRepositoryTest {

    @Test
    @DisplayName("Should return only cards belonging to the requested deck")
    void shouldFindCardsByDeckId() {

        Card apple = new Card(1L, 10L, "apple", "яблоко");
        Card book = new Card(2L, 20L, "book", "книга");
        Card house = new Card(3L, 10L, "house", "дом");

        InMemoryCardRepository repository =
                new InMemoryCardRepository(List.of(apple, book, house));

        List<Card> result = repository.findByDeckId(10L);

        assertEquals(2, result.size());
        assertSame(apple, result.get(0));
        assertSame(house, result.get(1));
    }

    @Test
    @DisplayName("Should return an empty list when no cards belong to the requested deck")
    void shouldReturnEmptyListWhenDeckHasNoCards() {

        InMemoryCardRepository repository =
                new InMemoryCardRepository(List.of(
                        new Card(1L, 10L, "apple", "яблоко")
                ));

        List<Card> result = repository.findByDeckId(20L);

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("Should return an empty list when repository contains no cards")
    void shouldReturnEmptyListWhenRepositoryIsEmpty() {

        InMemoryCardRepository repository =
                new InMemoryCardRepository(List.of());

        List<Card> result = repository.findByDeckId(10L);

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("Should not be affected by changes to the original input list")
    void shouldCopyInputList() {

        List<Card> cards = new ArrayList<>();

        Card apple = new Card(1L, 10L, "apple", "яблоко");
        cards.add(apple);

        InMemoryCardRepository repository =
                new InMemoryCardRepository(cards);

        cards.clear();

        List<Card> result = repository.findByDeckId(10L);

        assertEquals(1, result.size());
        assertSame(apple, result.get(0));
    }

    @Test
    @DisplayName("Should not be affected by changes to the returned list")
    void shouldReturnIndependentList() {

        Card apple = new Card(1L, 10L, "apple", "яблоко");

        InMemoryCardRepository repository =
                new InMemoryCardRepository(List.of(apple));

        List<Card> firstResult = repository.findByDeckId(10L);

        firstResult.clear();

        List<Card> secondResult = repository.findByDeckId(10L);

        assertEquals(1, secondResult.size());
        assertSame(apple, secondResult.get(0));
    }
}