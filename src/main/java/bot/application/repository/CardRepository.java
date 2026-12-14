package bot.application.repository;

import bot.domain.Card;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CardRepository {

    void save(Card card);
    Optional<Card> findById(UUID id);
    List<Card> findByDeckId(UUID deckId);
    List<Card> findDueByDeckId(UUID deckId, Instant now);
    void update(Card card);
    void deleteById(UUID cardId);
}
