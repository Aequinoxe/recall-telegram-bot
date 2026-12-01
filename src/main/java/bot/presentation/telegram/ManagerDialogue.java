package bot.presentation.telegram;

import bot.application.Dialogue;
import bot.application.SpacedRepetitionAlgorithm;
import bot.application.repository.CardRepository;
import bot.application.repository.ReviewRepository;
import bot.domain.Card;
import bot.domain.Deck;
import bot.domain.Review;
import bot.presentation.BotMessages;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

public class ManagerDialogue {

    private final Deck deck;
    private final CardRepository cardRepository;
    private final ReviewRepository reviewRepository;
    private final LongSupplier reviewIdGenerator;
    private final SpacedRepetitionAlgorithm algorithm;

    // Отдельная тренировка для каждого Telegram-чата.
    private final Map<Long, Dialogue> dialogues = new ConcurrentHashMap<>();

    // Чаты, пользователи которых уже познакомились с ботом.
    private final Set<Long> welcomedChats = ConcurrentHashMap.newKeySet();

    public ManagerDialogue(
            Deck deck,
            CardRepository cardRepository,
            ReviewRepository reviewRepository,
            SpacedRepetitionAlgorithm algorithm,
            LongSupplier reviewIdGenerator
    ) {
        this.deck = deck;
        this.cardRepository = cardRepository;
        this.reviewRepository = reviewRepository;
        this.algorithm = algorithm;
        this.reviewIdGenerator = reviewIdGenerator;
    }

    public String handleMessage(Long chatId, String text) {
        //приводим текст к одному виду
        String command = text.trim().toLowerCase(Locale.ROOT);

        // Приветствие и справка.
        // Тренировка здесь не начинается.
        if (command.equals("/start")) {

            welcomedChats.add(chatId);

            return BotMessages.WELCOME
                    + "\n\n"
                    + BotMessages.TELEGRAM_HELP;
        }

        // Справка.
        if (command.equals("/help")) {

            Dialogue current = dialogues.get(chatId);

            if (current != null && current.isActive()) {
                return BotMessages.TELEGRAM_HELP
                        + BotMessages.TELEGRAM_CONTINUE_HINT;
            }

            return BotMessages.TELEGRAM_HELP;
        }

        // Начало тренировки.
        if (command.equals("/train")) {

            // Сначала пользователь должен познакомиться с ботом.
            if (!welcomedChats.contains(chatId)) {
                return BotMessages.TELEGRAM_START_REQUIRED;
            }

            Dialogue current = dialogues.get(chatId);

            // Защита от случайного сброса активной тренировки.
            if (current != null && current.isActive()) {
                return BotMessages.TELEGRAM_ALREADY_ACTIVE;
            }

            Dialogue newDialogue = new Dialogue(
                    deck,
                    cardRepository,
                    reviewRepository,
                    algorithm,
                    reviewIdGenerator
            );

            Optional<Card> firstCard = newDialogue.start();

            if (firstCard.isPresent()) {
                dialogues.put(chatId, newDialogue);
                return formatCardPrompt(firstCard.get());
            } else {
                dialogues.remove(chatId);
                return BotMessages.NO_CARDS;
            }
        }

        // Завершение тренировки.
        if (command.equals("/exit")) {

            Dialogue removedDialogue = dialogues.remove(chatId);

            if (removedDialogue != null && removedDialogue.isActive()) {
                return BotMessages.GOODBYE;
            }

            if (!welcomedChats.contains(chatId)) {
                return BotMessages.TELEGRAM_START_REQUIRED;
            }

            return BotMessages.TELEGRAM_NO_ACTIVE_TRAINING;
        }

        // Получаем тренировку конкретного пользователя.
        Dialogue dialogue = dialogues.get(chatId);

        if (dialogue == null) {

            if (!welcomedChats.contains(chatId)) {
                return BotMessages.TELEGRAM_START_REQUIRED;
            }

            return BotMessages.TELEGRAM_TRAINING_REQUIRED;
        }

        try {

            // Возвращение к текущей карточке.
            if (command.equals("/continue")) {

                if (!dialogue.isActive()) {
                    dialogues.remove(chatId, dialogue);
                    return BotMessages.TELEGRAM_NO_ACTIVE_TRAINING;
                }

                Card card = dialogue.getCurrentCard()
                        .orElseThrow(IllegalStateException::new);

                if (dialogue.getCurrentState()
                        == Dialogue.DialogueState.WAITING_FOR_FLIP) {
                    return formatCardPrompt(card);

                } else {

                    return BotMessages.TELEGRAM_CARD_WITH_ANSWER.formatted(
                            card.getFront(),
                            card.getBack()
                    );
                }
            }

            // Открытие ответа.
            if (command.equals("/flip")) {

                String answer = dialogue.flipCard();

                return BotMessages.TELEGRAM_ANSWER.formatted(answer);
            }

            // Преобразование пользовательской оценки
            // в значение ReviewResult.
            Review.ReviewResult grade = switch (command) {
                case "1", "again" -> Review.ReviewResult.AGAIN;
                case "2", "hard" -> Review.ReviewResult.HARD;
                case "3", "good" -> Review.ReviewResult.GOOD;
                case "4", "easy" -> Review.ReviewResult.EASY;
                default -> null;
            };

            if (grade != null) {

                Optional<Card> nextCard = dialogue.processGrade(grade);

                if (nextCard.isPresent()) {
                    return formatCardPrompt(nextCard.get());

                } else {
                    dialogues.remove(chatId, dialogue);
                    return BotMessages.TELEGRAM_TRAINING_FINISHED;
                }
            }

            return BotMessages.UNKNOWN_COMMAND;

        } catch (IllegalStateException exception) {
            return BotMessages.INVALID_ACTION;
        }
    }

    private String formatCardPrompt(Card card) {
        return BotMessages.TELEGRAM_CARD_PROMPT.formatted(card.getFront());
    }
}