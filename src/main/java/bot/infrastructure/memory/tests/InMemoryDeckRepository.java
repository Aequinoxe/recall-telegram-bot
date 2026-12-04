
package bot.infrastructure.memory.tests;

import bot.application.repository.DeckRepository;
import bot.domain.Deck;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class InMemoryDeckRepository implements DeckRepository {

    private final List<Deck> decks;
    @Override
    public void save(Deck deck) {
        decks.add(deck);
    }
    public InMemoryDeckRepository(List<Deck> decks) {
        this.decks = new ArrayList<>(decks);
    }

    @Override
    public Optional<Deck> findById(UUID id) {

        for (Deck deck : decks) {
            if (deck.getId().equals(id)) {
                return Optional.of(deck);
            }
        }
        return Optional.empty();
    }

    @Override
    public List<Deck> findByUserId(UUID userId) {
        List<Deck> result = new ArrayList<>();

        for (Deck deck : decks) {
            if (deck.getUserId().equals(userId)) {
                result.add(deck);
            }
        }

        return result;
    }

    @Override
    public void save(Deck deck)
    {
        deleteById(deck.getId());
        decks.add(deck);
    }

    @Override
    public void update(Deck deck)
    {
        for (int i = 0; i< decks.size(); i++)
        {
            if (decks.get(i).getId().equals(deck.getId()))
            {
                decks.set(i, deck);
                return;
            }
        }
    }

    @Override
    public void deleteById(UUID deckId)
    {
        decks.removeIf(d -> d.getId().equals(deckId));
    }
}
