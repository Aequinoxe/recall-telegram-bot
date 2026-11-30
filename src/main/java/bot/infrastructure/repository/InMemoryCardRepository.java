package bot.infrastructure.repository;

import bot.application.repository.CardRepository;
import bot.domain.Card;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class InMemoryCardRepository implements CardRepository {

    private final List<Card> cards;

    public InMemoryCardRepository(List<Card> cards) {
        this.cards = new ArrayList<>(cards);
    }

    // Возвр все карточки
    @Override
    public List<Card> findByDeckId(long deckId) {
        List<Card> result = new ArrayList<>();

        for (Card card : cards) {
            if (card.getDeckId() == deckId) {
                result.add(card);
            }
        }
        return result;
    }

    // Возвр, если карточка новая или срок уже подошел
    @Override
    public List<Card> findDueCardsByDeckId(long deckId, Instant now) {
        List<Card> result = new ArrayList<>();
        for (Card card : cards) {
            if (card.getDeckId() == deckId) {
                if (card.getNextReviewAt() == null || !card.getNextReviewAt().isAfter(now)) {
                    result.add(card);
                }
            }
        }
        return result;
    }

    //Обнов данных карточки в хран
    @Override
    public void update(Card updatedCard) {
        for (int i = 0; i < cards.size(); i++) {
            if (cards.get(i).getId() == updatedCard.getId()) {
                cards.set(i, updatedCard);
                return;
            }
        }
    }
}
