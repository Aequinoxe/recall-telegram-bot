
package bot.presentation.telegram;

import bot.application.Dialogue;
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
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public class ManagerDialogue {

    private final Deck deck;
    private final CardRepository cardRepository;
    private final ReviewRepository reviewRepository;
    private final Supplier<UUID> reviewIdGenerator;

    // Separate training session for each Telegram chat.
    private final Map<Long, Dialogue> dialogues = new ConcurrentHashMap<>();

    // Chats that have already started communicating with the bot.
    private final Set<Long> welcomedChats = ConcurrentHashMap.newKeySet();

    public ManagerDialogue(
            Deck deck,
            CardRepository cardRepository,
            ReviewRepository reviewRepository,
            Supplier<UUID> reviewIdGenerator
    ) {
        this.deck = deck;
        this.cardRepository = cardRepository;
        this.reviewRepository = reviewRepository;
        this.reviewIdGenerator = reviewIdGenerator;
    }

    public String handleMessage(Long chatId, String text) {

        String command = text.trim().toLowerCase(Locale.ROOT);

        // Welcome and help.
        // Training does not start here.
        if (command.equals("/start")) {

            welcomedChats.add(chatId);

            return BotMessages.WELCOME
                    + "\n\n"
                    + BotMessages.TELEGRAM_HELP;
        }

        // Help.
        if (command.equals("/help")) {

            Dialogue current = dialogues.get(chatId);

            if (current != null && current.isActive()) {
                return BotMessages.TELEGRAM_HELP
                        + BotMessages.TELEGRAM_CONTINUE_HINT;
            }

            return BotMessages.TELEGRAM_HELP;
        }

        // Start training.
        if (command.equals("/train")) {

            // User must first start the bot.
            if (!welcomedChats.contains(chatId)) {
                return BotMessages.TELEGRAM_START_REQUIRED;
            }

            Dialogue current = dialogues.get(chatId);

            // Prevent accidental reset of active training.
            if (current != null && current.isActive()) {
                return BotMessages.TELEGRAM_ALREADY_ACTIVE;
            }

            Dialogue newDialogue = new Dialogue(
                    deck,
                    cardRepository,
                    reviewRepository,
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

        // Finish training.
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

        // Get the current training session.
        Dialogue dialogue = dialogues.get(chatId);

        if (dialogue == null) {

            if (!welcomedChats.contains(chatId)) {
                return BotMessages.TELEGRAM_START_REQUIRED;
            }

            return BotMessages.TELEGRAM_TRAINING_REQUIRED;
        }

        try {

            // Return to the current card.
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

            // Reveal the answer.
            if (command.equals("/flip")) {

                String answer = dialogue.flipCard();

                return BotMessages.TELEGRAM_ANSWER.formatted(answer);
            }

            // Convert the user's grade into ReviewResult.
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
