package bot.application.repository;

import bot.domain.Deck;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DeckRepository {

    void save(Deck deck);
    Optional<Deck> findById(UUID id);
    List<Deck> findByUserId(UUID userId);
    void update(Deck deck);
    void deleteById(UUID deckId);
}
