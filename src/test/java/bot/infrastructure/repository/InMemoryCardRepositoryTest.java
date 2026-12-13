
package bot.infrastructure.repository;

import bot.domain.Card;
import bot.infrastructure.memory.InMemoryCardRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class InMemoryCardRepositoryTest {

    @Test
    @DisplayName("Should return only cards belonging to the requested deck")
    void shouldFindCardsByDeckId() {

        UUID firstDeckId = UUID.randomUUID();
        UUID secondDeckId = UUID.randomUUID();

        Card apple = new Card(
                UUID.randomUUID(), firstDeckId, "apple", "яблоко"
        );

        Card book = new Card(
                UUID.randomUUID(), secondDeckId, "book", "книга"
        );

        Card house = new Card(
                UUID.randomUUID(), firstDeckId, "house", "дом"
        );

        InMemoryCardRepository repository =
                new InMemoryCardRepository(List.of(apple, book, house));

        List<Card> result = repository.findByDeckId(firstDeckId);

        assertEquals(2, result.size());
        assertSame(apple, result.get(0));
        assertSame(house, result.get(1));
    }

    @Test
    @DisplayName("Should return an empty list when no cards belong to the requested deck")
    void shouldReturnEmptyListWhenDeckHasNoCards() {

        UUID deckId = UUID.randomUUID();
        UUID anotherDeckId = UUID.randomUUID();

        Card apple = new Card(
                UUID.randomUUID(), deckId, "apple", "яблоко"
        );

        InMemoryCardRepository repository =
                new InMemoryCardRepository(List.of(apple));

        List<Card> result = repository.findByDeckId(anotherDeckId);

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("Should return an empty list when repository contains no cards")
    void shouldReturnEmptyListWhenRepositoryIsEmpty() {

        UUID deckId = UUID.randomUUID();

        InMemoryCardRepository repository =
                new InMemoryCardRepository(List.of());

        List<Card> result = repository.findByDeckId(deckId);

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("Should not be affected by changes to the original input list")
    void shouldCopyInputList() {

        UUID deckId = UUID.randomUUID();

        List<Card> cards = new ArrayList<>();

        Card apple = new Card(
                UUID.randomUUID(), deckId, "apple", "яблоко"
        );

        cards.add(apple);

        InMemoryCardRepository repository =
                new InMemoryCardRepository(cards);

        cards.clear();

        List<Card> result = repository.findByDeckId(deckId);

        assertEquals(1, result.size());
        assertSame(apple, result.get(0));
    }

    @Test
    @DisplayName("Should not be affected by changes to the returned list")
    void shouldReturnIndependentList() {

        UUID deckId = UUID.randomUUID();

        Card apple = new Card(
                UUID.randomUUID(), deckId, "apple", "яблоко"
        );

        InMemoryCardRepository repository =
                new InMemoryCardRepository(List.of(apple));

        List<Card> firstResult = repository.findByDeckId(deckId);

        firstResult.clear();

        List<Card> secondResult = repository.findByDeckId(deckId);

        assertEquals(1, secondResult.size());
        assertSame(apple, secondResult.get(0));
    }

    @Test
    @DisplayName("Should return only new and due cards")
    void shouldFindDueCardsByDeckId() {

        UUID deckId = UUID.randomUUID();
        UUID anotherDeckId = UUID.randomUUID();

        Instant now = Instant.parse("2026-12-14T10:00:00Z");

        Card newCard = new Card(
                UUID.randomUUID(), deckId, "apple", "яблоко"
        );

        Card overdueCard = new Card(
                UUID.randomUUID(), deckId, "book", "книга"
        );
        overdueCard.setNextReviewAt(now.minusSeconds(3600));

        Card dueNowCard = new Card(
                UUID.randomUUID(), deckId, "house", "дом"
        );
        dueNowCard.setNextReviewAt(now);

        Card futureCard = new Card(
                UUID.randomUUID(), deckId, "car", "машина"
        );
        futureCard.setNextReviewAt(now.plusSeconds(3600));

        Card anotherDeckCard = new Card(
                UUID.randomUUID(), anotherDeckId, "tree", "дерево"
        );

        InMemoryCardRepository repository = new InMemoryCardRepository(
                List.of(newCard, overdueCard, dueNowCard, futureCard, anotherDeckCard)
        );

        List<Card> result = repository.findDueByDeckId(deckId, now);

        assertEquals(3, result.size());
        assertSame(newCard, result.get(0));
        assertSame(overdueCard, result.get(1));
        assertSame(dueNowCard, result.get(2));
    }

    @Test
    @DisplayName("Should return an empty list when no cards are due")
    void shouldReturnEmptyListWhenNoCardsAreDue() {

        UUID deckId = UUID.randomUUID();

        Instant now = Instant.now();

        Card futureCard = new Card(
                UUID.randomUUID(), deckId, "book", "книга"
        );
        futureCard.setNextReviewAt(now.plusSeconds(3600));

        InMemoryCardRepository repository =
                new InMemoryCardRepository(List.of(futureCard));

        List<Card> result = repository.findDueByDeckId(deckId, now);

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("Should not return due cards belonging to another deck")
    void shouldNotReturnDueCardsFromAnotherDeck() {

        UUID deckId = UUID.randomUUID();
        UUID anotherDeckId = UUID.randomUUID();

        Instant now = Instant.now();

        Card card = new Card(
                UUID.randomUUID(), anotherDeckId, "apple", "яблоко"
        );

        InMemoryCardRepository repository =
                new InMemoryCardRepository(List.of(card));

        List<Card> result = repository.findDueByDeckId(deckId, now);

        assertTrue(result.isEmpty());
    }
}
