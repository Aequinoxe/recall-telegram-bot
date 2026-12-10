
package bot.infrastructure.memory.tests;

import bot.application.repository.CardRepository;
import bot.domain.Card;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class InMemoryCardRepository implements CardRepository {

    private final List<Card> cards;

    public InMemoryCardRepository(List<Card> cards) {
        this.cards = new ArrayList<>(cards);
    }
    @Override
    public void save(Card card) {
        cards.add(card);
    }
    @Override
    public List<Card> findByDeckId(UUID deckId) {
        List<Card> result = new ArrayList<>();

        for (Card card : cards) {
            if (card.getDeckId().equals(deckId)) {
                result.add(card);
            }
        }

        return result;
    }
}
