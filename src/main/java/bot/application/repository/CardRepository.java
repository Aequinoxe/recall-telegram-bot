package bot.application.repository;

import bot.domain.Card;
import java.util.List;
import java.util.UUID;

public interface CardRepository {

    List<Card> findByDeckId(UUID deckId);
    void save(Card card);
}
