
package bot.presentation.telegram;

import bot.application.Dialogue;
import bot.application.repository.CardRepository;
import bot.application.repository.DeckRepository;
import bot.application.repository.ReviewRepository;
import bot.application.repository.UserRepository;
import bot.domain.Card;
import bot.domain.Deck;
import bot.domain.Review;
import bot.domain.User;
import bot.presentation.BotMessages;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public class ManagerDialogue {

    private final UserRepository userRepository;
    private final DeckRepository deckRepository;
    private final CardRepository cardRepository;
    private final ReviewRepository reviewRepository;
    private final Supplier<UUID> idGenerator;
    private final Supplier<UUID> reviewIdGenerator;

    // Separate training session for each Telegram user.
    private final Map<Long, Dialogue> dialogues = new ConcurrentHashMap<>();

    // Users that have already started communicating with the bot.
    private final Set<Long> welcomedChats = ConcurrentHashMap.newKeySet();

    public ManagerDialogue(
            UserRepository userRepository,
            DeckRepository deckRepository,
            CardRepository cardRepository,
            ReviewRepository reviewRepository,
            Supplier<UUID> idGenerator,
            Supplier<UUID> reviewIdGenerator
    ) {
        this.userRepository = userRepository;
        this.deckRepository = deckRepository;
        this.cardRepository = cardRepository;
        this.reviewRepository = reviewRepository;
        this.idGenerator = idGenerator;
        this.reviewIdGenerator = reviewIdGenerator;
    }

    public String handleMessage(
            Long chatId,
            Long telegramId,
            String userName,
            String text
    ) {

        String command = text.trim().toLowerCase(Locale.ROOT);

        // Welcome and help.
        // Training does not start here.
        if (command.equals("/start")) {

            registerUser(telegramId, userName);

            welcomedChats.add(telegramId);

            return BotMessages.WELCOME
                    + "\n\n"
                    + BotMessages.TELEGRAM_HELP;
        }

        // Help.
        if (command.equals("/help")) {

            Dialogue current = dialogues.get(telegramId);

            if (current != null && current.isActive()) {
                return BotMessages.TELEGRAM_HELP
                        + BotMessages.TELEGRAM_CONTINUE_HINT;
            }

            return BotMessages.TELEGRAM_HELP;
        }

        // Start training.
        if (command.equals("/train")) {

            // User must first start the bot.
            if (!welcomedChats.contains(telegramId)) {
                return BotMessages.TELEGRAM_START_REQUIRED;
            }

            Dialogue current = dialogues.get(telegramId);

            // Prevent accidental reset of active training.
            if (current != null && current.isActive()) {
                return BotMessages.TELEGRAM_ALREADY_ACTIVE;
            }

            Optional<User> user = userRepository.findByTelegramId(telegramId);

            if (user.isEmpty()) {
                return BotMessages.TELEGRAM_START_REQUIRED;
            }

            List<Deck> userDecks =
                    deckRepository.findByUserId(user.get().getId());

            if (userDecks.isEmpty()) {
                return BotMessages.NO_CARDS;
            }

            Deck userDeck = userDecks.get(0);

            Dialogue newDialogue = new Dialogue(
                    userDeck,
                    cardRepository,
                    reviewRepository,
                    reviewIdGenerator
            );

            Optional<Card> firstCard = newDialogue.start();

            if (firstCard.isPresent()) {
                dialogues.put(telegramId, newDialogue);
                return formatCardPrompt(firstCard.get());
            } else {
                dialogues.remove(telegramId);
                return BotMessages.NO_CARDS;
            }
        }

        // Finish training.
        if (command.equals("/exit")) {

            Dialogue removedDialogue = dialogues.remove(telegramId);

            if (removedDialogue != null && removedDialogue.isActive()) {
                return BotMessages.GOODBYE;
            }

            if (!welcomedChats.contains(telegramId)) {
                return BotMessages.TELEGRAM_START_REQUIRED;
            }

            return BotMessages.TELEGRAM_NO_ACTIVE_TRAINING;
        }

        // Get the current training session.
        Dialogue dialogue = dialogues.get(telegramId);

        if (dialogue == null) {

            if (!welcomedChats.contains(telegramId)) {
                return BotMessages.TELEGRAM_START_REQUIRED;
            }

            return BotMessages.TELEGRAM_TRAINING_REQUIRED;
        }

        try {

            // Return to the current card.
            if (command.equals("/continue")) {

                if (!dialogue.isActive()) {
                    dialogues.remove(telegramId, dialogue);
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
                    dialogues.remove(telegramId, dialogue);
                    return BotMessages.TELEGRAM_TRAINING_FINISHED;
                }
            }

            return BotMessages.UNKNOWN_COMMAND;

        } catch (IllegalStateException exception) {
            return BotMessages.INVALID_ACTION;
        }
    }

    private void registerUser(Long telegramId, String userName) {

        User user = userRepository.findByTelegramId(telegramId)
                .orElseGet(() -> {
                    String name = userName;

                    if (name == null || name.isBlank()) {
                        name = "Telegram user";
                    }

                    User newUser = new User(
                            idGenerator.get(),
                            telegramId,
                            name
                    );

                    userRepository.save(newUser);

                    return newUser;
                });

        List<Deck> userDecks =
                deckRepository.findByUserId(user.getId());

        Deck userDeck;

        if (userDecks.isEmpty()) {

            userDeck = new Deck(
                    idGenerator.get(),
                    "English",
                    user.getId()
            );

            deckRepository.save(userDeck);

        } else {
            userDeck = userDecks.get(0);
        }

        // Add starter cards only when the user's deck is empty.
        if (cardRepository.findByDeckId(userDeck.getId()).isEmpty()) {

            List<Card> starterCards = List.of(
                    new Card(idGenerator.get(), userDeck.getId(), "apple", "яблоко"),
                    new Card(idGenerator.get(), userDeck.getId(), "book", "книга"),
                    new Card(idGenerator.get(), userDeck.getId(), "house", "дом"),
                    new Card(idGenerator.get(), userDeck.getId(), "equation", "уравнение")
            );

            for (Card card : starterCards) {
                cardRepository.save(card);
            }
        }
    }

    private String formatCardPrompt(Card card) {
        return BotMessages.TELEGRAM_CARD_PROMPT.formatted(card.getFront());
    }
}
