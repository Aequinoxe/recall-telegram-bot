
package bot.presentation.telegram;

import bot.application.IdGenerator;
import bot.application.repository.ReviewRepository;
import bot.domain.Card;
import bot.domain.Deck;
import bot.infrastructure.memory.tests.InMemoryCardRepository;
import bot.infrastructure.memory.tests.InMemoryReviewRepository;
import bot.presentation.BotMessages;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ManagerDialogueTest {

    private final UUID deckId = UUID.randomUUID();

    private ManagerDialogue createManager(List<Card> cards) {

        Deck deck = new Deck(
                deckId,
                "English",
                UUID.randomUUID()
        );

        InMemoryCardRepository cardRepository =
                new InMemoryCardRepository(cards);

        ReviewRepository reviewRepository =
                new InMemoryReviewRepository();

        IdGenerator idGenerator = new IdGenerator();

        return new ManagerDialogue(
                deck,
                cardRepository,
                reviewRepository,
                idGenerator::generate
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

        String response = manager.handleMessage(100L, "abracadabra");

        assertEquals(BotMessages.TELEGRAM_START_REQUIRED, response);
    }

    @Test
    void shouldRequireStartBeforeTraining() {
        ManagerDialogue manager = createManager(createCards());

        String response = manager.handleMessage(100L, "/train");

        assertEquals(BotMessages.TELEGRAM_START_REQUIRED, response);
    }

    @Test
    void shouldShowWelcomeWithoutStartingTraining() {
        ManagerDialogue manager = createManager(createCards());

        String response = manager.handleMessage(100L, "/start");

        assertTrue(response.contains("Добро пожаловать"));
        assertTrue(response.contains("/help"));
        assertTrue(response.contains("/train"));

        String flipResponse = manager.handleMessage(100L, "/flip");

        assertTrue(flipResponse.contains("/train"));
        assertTrue(flipResponse.contains("/help"));
    }

    @Test
    void shouldShowHelpWithoutActiveTraining() {
        ManagerDialogue manager = createManager(createCards());

        String response = manager.handleMessage(100L, "/help");

        assertEquals(BotMessages.TELEGRAM_HELP, response);
    }

    @Test
    void shouldSuggestTrainAndHelpAfterIntroduction() {
        ManagerDialogue manager = createManager(createCards());

        manager.handleMessage(100L, "/start");

        String response = manager.handleMessage(100L, "abracadabra");

        assertTrue(response.contains("/train"));
        assertTrue(response.contains("/help"));
    }

    @Test
    void shouldStartTraining() {
        ManagerDialogue manager = createManager(createCards());

        manager.handleMessage(100L, "/start");

        String response = manager.handleMessage(100L, "/train");

        assertTrue(response.contains("apple"));
        assertTrue(response.contains("/flip"));
    }

    @Test
    void shouldHandleEmptyDeck() {
        ManagerDialogue manager = createManager(List.of());

        manager.handleMessage(100L, "/start");

        String response = manager.handleMessage(100L, "/train");

        assertEquals(BotMessages.NO_CARDS, response);
    }

    @Test
    void shouldContinueWithUnflippedCard() {
        ManagerDialogue manager = createManager(createCards());

        manager.handleMessage(100L, "/start");
        manager.handleMessage(100L, "/train");

        String response = manager.handleMessage(100L, "/continue");

        assertTrue(response.contains("apple"));
        assertTrue(response.contains("/flip"));
    }

    @Test
    void shouldFlipCardAndShowGradeOptions() {
        ManagerDialogue manager = createManager(createCards());

        manager.handleMessage(100L, "/start");
        manager.handleMessage(100L, "/train");

        String response = manager.handleMessage(100L, "/flip");

        assertTrue(response.contains("яблоко"));
        assertTrue(response.contains("AGAIN"));
        assertTrue(response.contains("HARD"));
        assertTrue(response.contains("GOOD"));
        assertTrue(response.contains("EASY"));
    }

    @Test
    void shouldContinueWithFlippedCard() {
        ManagerDialogue manager = createManager(createCards());

        manager.handleMessage(100L, "/start");
        manager.handleMessage(100L, "/train");
        manager.handleMessage(100L, "/flip");

        String response = manager.handleMessage(100L, "/continue");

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

            manager.handleMessage(100L, "/start");
            manager.handleMessage(100L, "/train");
            manager.handleMessage(100L, "/flip");

            String response = manager.handleMessage(100L, grade);

            assertTrue(
                    response.contains("book"),
                    "Не удалось обработать оценку: " + grade
            );
        }
    }

    @Test
    void shouldRejectGradeBeforeFlip() {
        ManagerDialogue manager = createManager(createCards());

        manager.handleMessage(100L, "/start");
        manager.handleMessage(100L, "/train");

        String response = manager.handleMessage(100L, "3");

        assertEquals(BotMessages.INVALID_ACTION, response);
    }

    @Test
    void shouldRejectRepeatedFlip() {
        ManagerDialogue manager = createManager(createCards());

        manager.handleMessage(100L, "/start");
        manager.handleMessage(100L, "/train");
        manager.handleMessage(100L, "/flip");

        String response = manager.handleMessage(100L, "/flip");

        assertEquals(BotMessages.INVALID_ACTION, response);
    }

    @Test
    void shouldNotResetActiveTraining() {
        ManagerDialogue manager = createManager(createCards());

        manager.handleMessage(100L, "/start");
        manager.handleMessage(100L, "/train");

        manager.handleMessage(100L, "/flip");
        manager.handleMessage(100L, "3");

        String response = manager.handleMessage(100L, "/train");

        assertTrue(response.contains("активная тренировка"));

        String currentCard = manager.handleMessage(100L, "/continue");

        assertTrue(currentCard.contains("book"));
    }

    @Test
    void shouldPreserveTrainingWhenStartIsRepeated() {
        ManagerDialogue manager = createManager(createCards());

        manager.handleMessage(100L, "/start");
        manager.handleMessage(100L, "/train");

        manager.handleMessage(100L, "/flip");
        manager.handleMessage(100L, "3");

        String response = manager.handleMessage(100L, "/start");

        assertTrue(response.contains("Добро пожаловать"));

        String currentCard = manager.handleMessage(100L, "/continue");

        assertTrue(currentCard.contains("book"));
    }

    @Test
    void shouldIsolateTwoUsersDialogues() {
        ManagerDialogue manager = createManager(createCards());

        Long user1 = 100L;
        Long user2 = 200L;

        manager.handleMessage(user1, "/start");
        manager.handleMessage(user2, "/start");

        String firstCardUser1 = manager.handleMessage(user1, "/train");
        String firstCardUser2 = manager.handleMessage(user2, "/train");

        assertTrue(firstCardUser1.contains("apple"));
        assertTrue(firstCardUser2.contains("apple"));

        manager.handleMessage(user1, "/flip");

        String nextCardUser1 = manager.handleMessage(user1, "3");

        assertTrue(nextCardUser1.contains("book"));

        String currentCardUser2 = manager.handleMessage(user2, "/continue");

        assertTrue(currentCardUser2.contains("apple"));

        String currentCardUser1 = manager.handleMessage(user1, "/continue");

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

        manager.handleMessage(100L, "/start");
        manager.handleMessage(100L, "/train");
        manager.handleMessage(100L, "/flip");

        String finishResponse = manager.handleMessage(100L, "3");

        assertTrue(finishResponse.contains("Тренировка завершена"));

        String newTraining = manager.handleMessage(100L, "/train");

        assertTrue(newTraining.contains("apple"));
    }

    @Test
    void shouldExitOnlyCurrentUserTraining() {
        ManagerDialogue manager = createManager(createCards());

        Long user1 = 100L;
        Long user2 = 200L;

        manager.handleMessage(user1, "/start");
        manager.handleMessage(user2, "/start");

        manager.handleMessage(user1, "/train");
        manager.handleMessage(user2, "/train");

        String exitResponse = manager.handleMessage(user1, "/exit");

        assertTrue(exitResponse.contains("Спасибо за занятие"));

        String responseUser1 = manager.handleMessage(user1, "/continue");

        assertTrue(responseUser1.contains("/train"));

        String responseUser2 = manager.handleMessage(user2, "/continue");

        assertTrue(responseUser2.contains("apple"));
    }
}
