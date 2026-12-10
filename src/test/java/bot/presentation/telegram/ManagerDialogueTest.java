
package bot.presentation.telegram;

import bot.application.IdGenerator;
import bot.application.repository.ReviewRepository;
import bot.domain.Card;
import bot.domain.Deck;
import bot.domain.User;
import bot.infrastructure.memory.tests.InMemoryCardRepository;
import bot.infrastructure.memory.tests.InMemoryDeckRepository;
import bot.infrastructure.memory.tests.InMemoryReviewRepository;
import bot.infrastructure.memory.tests.InMemoryUserRepository;
import bot.presentation.BotMessages;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ManagerDialogueTest {

    private final UUID deckId = UUID.randomUUID();

    private ManagerDialogue createManager(List<Card> cards) {

        UUID userId = UUID.randomUUID();

        User user = new User(
                userId,
                100L,
                "Test user"
        );

        InMemoryUserRepository userRepository =
                new InMemoryUserRepository();

        userRepository.save(user);

        Deck deck = new Deck(
                deckId,
                "English",
                userId
        );

        InMemoryDeckRepository deckRepository =
                new InMemoryDeckRepository(List.of(deck));

        InMemoryCardRepository cardRepository =
                new InMemoryCardRepository(cards);

        ReviewRepository reviewRepository =
                new InMemoryReviewRepository();

        IdGenerator idGenerator = new IdGenerator();

        return new ManagerDialogue(
                userRepository,
                deckRepository,
                cardRepository,
                reviewRepository,
                idGenerator::generate,
                idGenerator::generate
        );
    }

    private String send(
            ManagerDialogue manager,
            Long telegramId,
            String text
    ) {
        return manager.handleMessage(
                telegramId,
                telegramId,
                "Test user",
                text
        );
    }

    private List<Card> createCards() {
        return List.of(
                new Card(UUID.randomUUID(), deckId, "apple", "яблоко"),
                new Card(UUID.randomUUID(), deckId, "book", "книга")
        );
    }

    @Test
    void shouldRequireStartBeforeInteraction() {
        ManagerDialogue manager = createManager(createCards());

        String response = send(manager, 100L, "abracadabra");

        assertEquals(BotMessages.TELEGRAM_START_REQUIRED, response);
    }

    @Test
    void shouldRequireStartBeforeTraining() {
        ManagerDialogue manager = createManager(createCards());

        String response = send(manager, 100L, "/train");

        assertEquals(BotMessages.TELEGRAM_START_REQUIRED, response);
    }

    @Test
    void shouldShowWelcomeWithoutStartingTraining() {
        ManagerDialogue manager = createManager(createCards());

        String response = send(manager, 100L, "/start");

        assertTrue(response.contains("Добро пожаловать"));
        assertTrue(response.contains("/help"));
        assertTrue(response.contains("/train"));

        String flipResponse = send(manager, 100L, "/flip");

        assertTrue(flipResponse.contains("/train"));
        assertTrue(flipResponse.contains("/help"));
    }

    @Test
    void shouldShowHelpWithoutActiveTraining() {
        ManagerDialogue manager = createManager(createCards());

        String response = send(manager, 100L, "/help");

        assertEquals(BotMessages.TELEGRAM_HELP, response);
    }

    @Test
    void shouldSuggestTrainAndHelpAfterIntroduction() {
        ManagerDialogue manager = createManager(createCards());

        send(manager, 100L, "/start");

        String response = send(manager, 100L, "abracadabra");

        assertTrue(response.contains("/train"));
        assertTrue(response.contains("/help"));
    }

    @Test
    void shouldStartTraining() {
        ManagerDialogue manager = createManager(createCards());

        send(manager, 100L, "/start");

        String response = send(manager, 100L, "/train");

        assertTrue(response.contains("apple"));
        assertTrue(response.contains("/flip"));
    }

    @Test
    void shouldCreateStarterCardsForNewUser() {
        ManagerDialogue manager = createManager(List.of());

        send(manager, 100L, "/start");

        String response = send(manager, 100L, "/train");

        assertTrue(response.contains("apple"));
        assertTrue(response.contains("/flip"));
    }

    @Test
    void shouldContinueWithUnflippedCard() {
        ManagerDialogue manager = createManager(createCards());

        send(manager, 100L, "/start");
        send(manager, 100L, "/train");

        String response = send(manager, 100L, "/continue");

        assertTrue(response.contains("apple"));
        assertTrue(response.contains("/flip"));
    }

    @Test
    void shouldFlipCardAndShowGradeOptions() {
        ManagerDialogue manager = createManager(createCards());

        send(manager, 100L, "/start");
        send(manager, 100L, "/train");

        String response = send(manager, 100L, "/flip");

        assertTrue(response.contains("яблоко"));
        assertTrue(response.contains("AGAIN"));
        assertTrue(response.contains("HARD"));
        assertTrue(response.contains("GOOD"));
        assertTrue(response.contains("EASY"));
    }

    @Test
    void shouldContinueWithFlippedCard() {
        ManagerDialogue manager = createManager(createCards());

        send(manager, 100L, "/start");
        send(manager, 100L, "/train");
        send(manager, 100L, "/flip");

        String response = send(manager, 100L, "/continue");

        assertTrue(response.contains("apple"));
        assertTrue(response.contains("яблоко"));
        assertTrue(response.contains("AGAIN"));
    }

    @Test
    void shouldAcceptAllGradeCommands() {
        String[] grades = {
                "1", "2", "3", "4",
                "again", "hard", "good", "easy"
        };

        for (String grade : grades) {
            ManagerDialogue manager = createManager(createCards());

            send(manager, 100L, "/start");
            send(manager, 100L, "/train");
            send(manager, 100L, "/flip");

            String response = send(manager, 100L, grade);

            assertTrue(
                    response.contains("book"),
                    "Не удалось обработать оценку: " + grade
            );
        }
    }

    @Test
    void shouldRejectGradeBeforeFlip() {
        ManagerDialogue manager = createManager(createCards());

        send(manager, 100L, "/start");
        send(manager, 100L, "/train");

        String response = send(manager, 100L, "3");

        assertEquals(BotMessages.INVALID_ACTION, response);
    }

    @Test
    void shouldRejectRepeatedFlip() {
        ManagerDialogue manager = createManager(createCards());

        send(manager, 100L, "/start");
        send(manager, 100L, "/train");
        send(manager, 100L, "/flip");

        String response = send(manager, 100L, "/flip");

        assertEquals(BotMessages.INVALID_ACTION, response);
    }

    @Test
    void shouldNotResetActiveTraining() {
        ManagerDialogue manager = createManager(createCards());

        send(manager, 100L, "/start");
        send(manager, 100L, "/train");

        send(manager, 100L, "/flip");
        send(manager, 100L, "3");

        String response = send(manager, 100L, "/train");

        assertTrue(response.contains("активная тренировка"));

        String currentCard = send(manager, 100L, "/continue");

        assertTrue(currentCard.contains("book"));
    }

    @Test
    void shouldPreserveTrainingWhenStartIsRepeated() {
        ManagerDialogue manager = createManager(createCards());

        send(manager, 100L, "/start");
        send(manager, 100L, "/train");

        send(manager, 100L, "/flip");
        send(manager, 100L, "3");

        String response = send(manager, 100L, "/start");

        assertTrue(response.contains("Добро пожаловать"));

        String currentCard = send(manager, 100L, "/continue");

        assertTrue(currentCard.contains("book"));
    }

    @Test
    void shouldIsolateTwoUsersDialogues() {
        ManagerDialogue manager = createManager(createCards());

        Long user1 = 100L;
        Long user2 = 200L;

        send(manager, user1, "/start");
        send(manager, user2, "/start");

        String firstCardUser1 = send(manager, user1, "/train");
        String firstCardUser2 = send(manager, user2, "/train");

        assertTrue(firstCardUser1.contains("apple"));
        assertTrue(firstCardUser2.contains("apple"));

        send(manager, user1, "/flip");

        String nextCardUser1 = send(manager, user1, "3");

        assertTrue(nextCardUser1.contains("book"));

        String currentCardUser2 = send(manager, user2, "/continue");

        assertTrue(currentCardUser2.contains("apple"));

        String currentCardUser1 = send(manager, user1, "/continue");

        assertTrue(currentCardUser1.contains("book"));
    }

    @Test
    void shouldAllowNewTrainingAfterFinishingPreviousOne() {
        List<Card> cards = List.of(
                new Card(
                        UUID.randomUUID(),
                        deckId,
                        "apple",
                        "яблоко"
                )
        );

        ManagerDialogue manager = createManager(cards);

        send(manager, 100L, "/start");
        send(manager, 100L, "/train");
        send(manager, 100L, "/flip");

        String finishResponse = send(manager, 100L, "3");

        assertTrue(finishResponse.contains("Тренировка завершена"));

        String newTraining = send(manager, 100L, "/train");

        assertTrue(newTraining.contains("apple"));
    }

    @Test
    void shouldExitOnlyCurrentUserTraining() {
        ManagerDialogue manager = createManager(createCards());

        Long user1 = 100L;
        Long user2 = 200L;

        send(manager, user1, "/start");
        send(manager, user2, "/start");

        send(manager, user1, "/train");
        send(manager, user2, "/train");

        String exitResponse = send(manager, user1, "/exit");

        assertTrue(exitResponse.contains("Спасибо за занятие"));

        String responseUser1 = send(manager, user1, "/continue");

        assertTrue(responseUser1.contains("/train"));

        String responseUser2 = send(manager, user2, "/continue");

        assertTrue(responseUser2.contains("apple"));
    }
}
