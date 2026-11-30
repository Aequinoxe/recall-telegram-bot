package bot.presentation.telegram;

import bot.application.IdGenerator;
import bot.application.SpacedRepetitionAlgorithm;
import bot.application.repository.ReviewRepository;
import bot.domain.Card;
import bot.domain.Deck;
import bot.domain.Review;
import bot.infrastructure.repository.InMemoryCardRepository;
import bot.infrastructure.repository.InMemoryReviewRepository;
import bot.presentation.BotMessages;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ManagerDialogueTest {

    private ManagerDialogue createManager(List<Card> cards) {

        Deck deck = new Deck(1L, "English", 1L);

        InMemoryCardRepository cardRepository =
                new InMemoryCardRepository(cards);

        // переносим показ на +1 день при любой оценке кроме AGAIN заглушка
        SpacedRepetitionAlgorithm algorithm = (card, grade, now) -> {
            if (grade == Review.ReviewResult.AGAIN) {
                card.setNextReviewAt(now);
            } else {
                card.setNextReviewAt(now.plus(java.time.Duration.ofDays(1)));
            }
        };

        ReviewRepository reviewRepository =
                new InMemoryReviewRepository();

        IdGenerator idGenerator = new IdGenerator();

        return new ManagerDialogue(
                deck,
                cardRepository,
                reviewRepository,
                algorithm,
                idGenerator::getNextId
        );
    }

    private List<Card> createCards() {
        return List.of(
                new Card(1L, 1L, "apple", "яблоко"),
                new Card(2L, 1L, "book", "книга")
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
                new Card(1L, 1L, "apple", "яблоко")
        );

        ManagerDialogue manager = createManager(cards);

        manager.handleMessage(100L, "/start");
        manager.handleMessage(100L, "/train");
        manager.handleMessage(100L, "/flip");

        String finishResponse = manager.handleMessage(100L, "1");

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

    @Test
    void shouldNotRepeatLearnedCardsInNextTrainingSession() {
        ManagerDialogue manager = createManager(createCards());
        long chatId = 12345L;

        manager.handleMessage(chatId, "/start");
        manager.handleMessage(chatId, "/train");

        // Проходим первую карточку ("apple") на оценку 3
        manager.handleMessage(chatId, "/flip");
        manager.handleMessage(chatId, "3");

        // Проходим вторую карточку ("book") на оценку 3
        manager.handleMessage(chatId, "/flip");
        manager.handleMessage(chatId, "3");

        // Пытаемся сразу запустить новую тренировку(должно быть пусто)
        String secondTrainResponse = manager.handleMessage(chatId, "/train");
        assertEquals(BotMessages.NO_CARDS, secondTrainResponse);
    }
}