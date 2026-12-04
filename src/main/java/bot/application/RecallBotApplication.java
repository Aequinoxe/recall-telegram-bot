
package bot.application;

import bot.application.Dialogue;
import bot.application.repository.CardRepository;
import bot.application.repository.ReviewRepository;
import bot.domain.Card;
import bot.domain.Deck;
import bot.infrastructure.repository.InMemoryCardRepository;
import bot.infrastructure.repository.InMemoryReviewRepository;
import bot.presentation.console.Console;

import java.util.List;
import java.util.UUID;

public class RecallBotApplication {

    private RecallBotApplication() {
    }

    public static void main(String[] args) {

        UUID userId = UUID.randomUUID();
        UUID deckId = UUID.randomUUID();

        Deck deck = new Deck(deckId, "English", userId);

        List<Card> cards = List.of(
                new Card(UUID.randomUUID(), deckId, "apple", "яблоко"),
                new Card(UUID.randomUUID(), deckId, "book", "книга"),
                new Card(UUID.randomUUID(), deckId, "house", "дом"),
                new Card(UUID.randomUUID(), deckId, "equation", "уравнение")
        );

        CardRepository cardRepository =
                new InMemoryCardRepository(cards);

        ReviewRepository reviewRepository =
                new InMemoryReviewRepository();

        IdGenerator idGenerator = new IdGenerator();

        Dialogue dialogue = new Dialogue(
                deck,
                cardRepository,
                reviewRepository,
                idGenerator::generate
        );

        Console console = new Console(dialogue);
        console.run();
    }
}