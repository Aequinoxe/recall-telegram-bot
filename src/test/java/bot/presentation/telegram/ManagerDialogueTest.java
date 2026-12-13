package bot.presentation.telegram;

import bot.application.IdGenerator;
import bot.application.repository.ReviewRepository;
import bot.domain.Card;
import bot.domain.Deck;
import bot.domain.User;
import bot.infrastructure.memory.InMemoryCardRepository;
import bot.infrastructure.memory.InMemoryDeckRepository;
import bot.infrastructure.memory.InMemoryReviewRepository;
import bot.infrastructure.memory.InMemoryUserRepository;
import bot.presentation.BotMessages;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ManagerDialogueTest {

    private final UUID deckId = UUID.randomUUID();

    private ManagerDialogue createManager(List<Card> cards) {

        UUID userId = UUID.randomUUID();

        Deck deck = new Deck(
                deckId,
                "English",
                userId
        );

        return createManager(deck, cards, 100L);
    }

    private ManagerDialogue createManager(
            Deck deck,
            List<Card> cards,
            Long telegramId
    ) {

        User user = new User(
                deck.getUserId(),
                telegramId,
                "Test user"
        );

        InMemoryUserRepository userRepository =
                new InMemoryUserRepository();

        userRepository.save(user);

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

    @Test
    void shouldCreateSelectRenameAndDeleteDeck() {
        Deck defaultDeck = new Deck(UUID.randomUUID(), "English", UUID.randomUUID());
        long chatId = 500L;

        ManagerDialogue manager = createManager(defaultDeck, List.of(), chatId);

        send(manager, chatId, "/start");

        // 1. Создание новой колоды
        assertEquals(BotMessages.DECK_ASK_NAME, send(manager, chatId, "/newdeck"));
        String createdResponse = send(manager, chatId, "Spanish");
        assertTrue(createdResponse.contains("Spanish"));

        // 2. Просмотр списка колод
        String listResponse = send(manager, chatId, "/decks");
        assertTrue(listResponse.contains("1. English"));
        assertTrue(listResponse.contains("2. Spanish [текущая]"));

        // 3. Переключение на первую колоду и переименование
        String selectResponse = send(manager, chatId, "/selectdeck 1");
        assertTrue(selectResponse.contains("English"));
        assertEquals(BotMessages.DECK_ASK_NEW_NAME, send(manager, chatId, "/renamedeck"));
        String renamedResponse = send(manager, chatId, "English B2");
        assertTrue(renamedResponse.contains("English B2"));

        // 4. Удаление текущей колоды
        assertEquals(BotMessages.DECK_DELETED, send(manager, chatId, "/deletedeck"));
    }

    @Test
    void shouldAddListEditAndDeleteCardInDeck() {
        Deck defaultDeck = new Deck(UUID.randomUUID(), "English", UUID.randomUUID());
        long chatId = 501L;

        ManagerDialogue manager = createManager(defaultDeck, List.of(), chatId);

        send(manager, chatId, "/start");

        // 1. Добавление карточки
        assertEquals(BotMessages.CARD_ASK_FRONT, send(manager, chatId, "/addcard"));
        assertEquals(BotMessages.CARD_ASK_BACK, send(manager, chatId, "cat"));
        String addedResponse = send(manager, chatId, "кот");
        assertTrue(addedResponse.contains("cat — кот"));

        // 2. Просмотр карточек в колоде
        String cardsList = send(manager, chatId, "/cards");
        assertTrue(cardsList.contains("5. cat — кот"));

        // 3. Редактирование карточки
        assertEquals(BotMessages.CARD_ASK_FRONT, send(manager, chatId, "/editcard 5"));
        assertEquals(BotMessages.CARD_ASK_BACK, send(manager, chatId, "dog"));
        String updatedResponse = send(manager, chatId, "собака");
        assertTrue(updatedResponse.contains("dog — собака"));

        // 4. Удаление карточки
        assertEquals(BotMessages.CARD_DELETED, send(manager, chatId, "/deletecard 5"));

        String cardsAfterDelete = send(manager, chatId, "/cards");
        assertFalse(cardsAfterDelete.contains("dog — собака"));
    }

    @Test
    void shouldCancelPendingInputAndTrainNewlyCreatedDeck() {
        Deck defaultDeck = new Deck(UUID.randomUUID(), "English", UUID.randomUUID());
        long chatId = 502L;

        ManagerDialogue manager = createManager(defaultDeck, List.of(), chatId);

        send(manager, chatId, "/start");

        // Проверка отмены ввода через /cancel
        assertEquals(BotMessages.DECK_ASK_NAME, send(manager, chatId, "/newdeck"));
        assertEquals(BotMessages.ACTION_CANCELLED, send(manager, chatId, "/cancel"));

        // Создаём новую колоду, добавляем туда слово и запускаем тренировку именно по ней
        send(manager, chatId, "/newdeck");
        send(manager, chatId, "German");
        send(manager, chatId, "/addcard");
        send(manager, chatId, "Haus");
        send(manager, chatId, "дом");

        String trainPrompt = send(manager, chatId, "/train");
        assertTrue(trainPrompt.contains("Haus"));
    }

    @Test
    void shouldReturnInvalidIndexWhenSelectingOrEditingOutOfRange() {
        Deck defaultDeck = new Deck(UUID.randomUUID(), "English", UUID.randomUUID());
        long chatId = 503L;

        ManagerDialogue manager = createManager(defaultDeck, List.of(), chatId);

        send(manager, chatId, "/start");

        // Попытка выбрать несуществующую колоду под номером 99 или без номера
        assertEquals(BotMessages.INVALID_INDEX, send(manager, chatId, "/selectdeck 99"));
        assertEquals(BotMessages.INVALID_INDEX, send(manager, chatId, "/selectdeck"));

        // Попытка изменить или удалить несуществующую карточку
        assertEquals(BotMessages.INVALID_INDEX, send(manager, chatId, "/editcard 99"));
        assertEquals(BotMessages.INVALID_INDEX, send(manager, chatId, "/deletecard abc"));
    }

    @Test
    void shouldRequireDeckAfterAllDecksDeleted() {
        Deck defaultDeck = new Deck(UUID.randomUUID(), "English", UUID.randomUUID());
        long chatId = 504L;

        ManagerDialogue manager = createManager(defaultDeck, List.of(), chatId);

        send(manager, chatId, "/start");

        // Удаляем единственную колоду
        assertEquals(BotMessages.DECK_DELETED, send(manager, chatId, "/deletedeck"));

        // После удаления всех колод список пуст, а добавление карточки просит сначала выбрать/создать колоду
        assertEquals(BotMessages.DECKS_EMPTY, send(manager, chatId, "/decks"));
        assertEquals(BotMessages.DECK_NOT_SELECTED, send(manager, chatId, "/addcard"));
        assertEquals(BotMessages.DECK_NOT_SELECTED, send(manager, chatId, "/renamedeck"));
    }

    @Test
    void shouldRequireStartBeforeContentManagementCommands() {
        Deck defaultDeck = new Deck(UUID.randomUUID(), "English", UUID.randomUUID());
        long chatId = 505L;

        ManagerDialogue manager = createManager(defaultDeck, List.of(), chatId);

        // Без предварительного /start бот не даёт создавать колоды и карточки
        assertEquals(BotMessages.TELEGRAM_START_REQUIRED, send(manager, chatId, "/newdeck"));
        assertEquals(BotMessages.TELEGRAM_START_REQUIRED, send(manager, chatId, "/addcard"));
        assertEquals(BotMessages.TELEGRAM_START_REQUIRED, send(manager, chatId, "/decks"));
    }

}