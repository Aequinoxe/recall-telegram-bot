package bot.application;

import bot.application.repository.CardRepository;
import bot.application.repository.ReviewRepository;
import bot.domain.Card;
import bot.domain.Deck;
import bot.infrastructure.repository.InMemoryCardRepository;
import bot.infrastructure.repository.InMemoryReviewRepository;
import bot.presentation.console.Console;
import bot.presentation.telegram.ManagerDialogue;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import bot.presentation.telegram.TelegramBot;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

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
        } else {
            ManagerDialogue managerDialogue = new ManagerDialogue(
                    deck,
                    cardRepository,
                    reviewRepository,
                    idGenerator::getNextId
            );
            // потом задать тут токен
            String botToken = System.getenv().getOrDefault("BOT_TOKEN", "YOUR_BOT_TOKEN_HERE");
            String botUsername = System.getenv().getOrDefault("BOT_USERNAME", "YOUR_BOT_USERNAME_HERE");

            try {
                TelegramBotsApi botsApi =
                        new TelegramBotsApi(DefaultBotSession.class);
                botsApi.registerBot(new TelegramBot(botToken, botUsername, managerDialogue));
                System.out.println("Telegram-бот успешно запущен!");
            } catch (TelegramApiException e) {
                e.printStackTrace();
            }
        }
        }
}
