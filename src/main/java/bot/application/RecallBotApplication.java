
package bot.application;

import bot.application.repository.CardRepository;
import bot.application.repository.DeckRepository;
import bot.application.repository.ReviewRepository;
import bot.domain.Card;
import bot.domain.Deck;
import bot.infrastructure.database.ConnectionFactory;
import bot.infrastructure.memory.tests.InMemoryCardRepository;
import bot.infrastructure.memory.tests.InMemoryReviewRepository;
import bot.infrastructure.repository.JdbcCardRepository;
import bot.infrastructure.repository.JdbcDeckRepository;
import bot.infrastructure.repository.JdbcReviewRepository;
import bot.infrastructure.repository.JdbcUserRepository;
import bot.presentation.console.Console;
import bot.presentation.telegram.ManagerDialogue;
import bot.presentation.telegram.TelegramBot;

import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

import java.util.List;
import java.util.UUID;

public class RecallBotApplication {

    private RecallBotApplication() {
    }

    public static void main(String[] args) {

        IdGenerator idGenerator = new IdGenerator();

        // Запуск консольной версии
        if (args.length > 0 && args[0].equalsIgnoreCase("console")) {

            UUID deckId = idGenerator.generate();
            UUID userId = idGenerator.generate();

            Deck deck = new Deck(deckId, "English", userId);

            List<Card> cards = List.of(
                    new Card(idGenerator.generate(), deckId, "apple", "яблоко"),
                    new Card(idGenerator.generate(), deckId, "book", "книга"),
                    new Card(idGenerator.generate(), deckId, "house", "дом"),
                    new Card(idGenerator.generate(), deckId, "equation", "уравнение")
            );

            CardRepository cardRepository =
                    new InMemoryCardRepository(cards);

            ReviewRepository reviewRepository =
                    new InMemoryReviewRepository();

            Dialogue dialogue = new Dialogue(
                    deck,
                    cardRepository,
                    reviewRepository,
                    idGenerator::generate
            );

            Console console = new Console(dialogue);
            console.run();

        } else {

            // Запуск Telegram-версии
            ConnectionFactory connectionFactory = new ConnectionFactory();

            JdbcUserRepository userRepository =
                    new JdbcUserRepository(connectionFactory);

            JdbcDeckRepository deckRepository =
                    new JdbcDeckRepository(connectionFactory);

            JdbcCardRepository cardRepository =
                    new JdbcCardRepository(connectionFactory);

            JdbcReviewRepository reviewRepository =
                    new JdbcReviewRepository(connectionFactory);

            ManagerDialogue managerDialogue = new ManagerDialogue(
                    userRepository,
                    deckRepository,
                    cardRepository,
                    reviewRepository,
                    idGenerator::generate,
                    idGenerator::generate
            );

            String botToken = System.getenv("BOT_TOKEN");
            String botUsername = System.getenv("BOT_USERNAME");

            if (botToken == null || botToken.isBlank()) {
                throw new IllegalStateException("BOT_TOKEN is not set");
            }

            if (botUsername == null || botUsername.isBlank()) {
                throw new IllegalStateException("BOT_USERNAME is not set");
            }

            try {
                TelegramBotsApi botsApi =
                        new TelegramBotsApi(DefaultBotSession.class);

                botsApi.registerBot(
                        new TelegramBot(
                                botToken,
                                botUsername,
                                managerDialogue
                        )
                );

                System.out.println("Telegram-бот успешно запущен!");

            } catch (TelegramApiException e) {
                e.printStackTrace();
            }
        }
    }
}
