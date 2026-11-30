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
        IdGenerator idGenerator = new IdGenerator();
        UUID deckId = idGenerator.generate();
        UUID userId = idGenerator.generate();
        Deck deck = new Deck(deckId, "English", userId);
        List<Card> cards = List.of(
                new Card(idGenerator.generate(), deckId, "apple", "яблоко"),
                new Card(idGenerator.generate(), deckId, "book", "книга"),
                new Card(idGenerator.generate(), deckId, "house", "дом"),
                new Card(idGenerator.generate(), deckId, "equation", "уравнение")
        );

        CardRepository cardRepository = new InMemoryCardRepository(cards);
        ReviewRepository reviewRepository = new InMemoryReviewRepository();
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
