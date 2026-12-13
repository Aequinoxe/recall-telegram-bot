
package bot.infrastructure.memory.tests;

import bot.application.repository.CardRepository;
import bot.domain.Card;
import bot.domain.Deck;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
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

    @Override
    public void save(Card card) {
        deleteById(card.getId());
        cards.add(card);
    }

    @Override
    public Optional<Card> findById(UUID id) {
        return cards.stream()
                .filter(c -> c.getId().equals(id))  //совместимость id с иск карточкой
                .findFirst();
    }

    @Override
    public void update(Card card) {
        for (int i = 0; i < cards.size(); i++) {
            if (cards.get(i).getId().equals(card.getId())) {
                cards.set(i, card);
                return;
            }
        }
    }

    @Override
    public void deleteById(UUID cardId) {
        cards.removeIf(c -> c.getId().equals(cardId));
    }

}
