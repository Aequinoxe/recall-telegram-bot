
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

    private final DeckRepository deckRepository;
    private final Map<Long, UUID> activeDeckIds = new ConcurrentHashMap<>();
    private final Map<Long, String[]> pendingInputs = new ConcurrentHashMap<>();

    public ManagerDialogue(
            Deck deck,
            CardRepository cardRepository,
            ReviewRepository reviewRepository,
            Supplier<UUID> reviewIdGenerator
    ) {
        this.deck = deck;
        this.cardRepository = cardRepository;
        this.deckRepository = new InMemoryDeckRepository(List.of(deck));
        this.reviewRepository = reviewRepository;
        this.reviewIdGenerator = reviewIdGenerator;
    }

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

        String contentResponse = handleContentManagement(chatId, text.trim(), command);
        if (contentResponse != null) {
            return contentResponse;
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

    private String handleContentManagement(Long chatId, String rawText, String command) {
        if (!welcomedChats.contains(chatId)) {
            return null;
        }
        UUID userId = deck != null ? deck.getUserId() : UUID.nameUUIDFromBytes(("chat-" + chatId).getBytes());

        if (command.equals("/cancel")) {
            pendingInputs.remove(chatId);
            return BotMessages.ACTION_CANCELLED;
        }

        // Пошаговый ввод (массив: [0] = тип шага, [1] = tempFront или targetCardId)
        String[] pending = pendingInputs.get(chatId);
        if (pending != null) {
            pendingInputs.remove(chatId);
            UUID activeDeckId = activeDeckIds.get(chatId);
            Optional<Deck> deckOpt = activeDeckId == null ? Optional.empty() : deckRepository.findById(activeDeckId);

            return switch (pending[0]) {
                case "NEW_DECK" -> {
                    Deck newDeck = new Deck(reviewIdGenerator.get(), rawText, userId);
                    deckRepository.save(newDeck);
                    activeDeckIds.put(chatId, newDeck.getId());
                    yield BotMessages.DECK_CREATED.formatted(newDeck.getName());
                }
                case "RENAME_DECK" -> {
                    if (deckOpt.isEmpty()) yield BotMessages.DECK_NOT_SELECTED;
                    Deck d = deckOpt.get();
                    d.setName(rawText);
                    deckRepository.update(d);
                    yield BotMessages.DECK_RENAMED.formatted(d.getName());
                }
                case "ADD_FRONT" -> {
                    pendingInputs.put(chatId, new String[]{"ADD_BACK", rawText});
                    yield BotMessages.CARD_ASK_BACK;
                }
                case "ADD_BACK" -> {
                    if (deckOpt.isEmpty()) yield BotMessages.DECK_NOT_SELECTED;
                    Card c = new Card(reviewIdGenerator.get(), deckOpt.get().getId(), pending[1], rawText);
                    cardRepository.save(c);
                    yield BotMessages.CARD_ADDED.formatted(c.getFront(), c.getBack());
                }
                case "EDIT_FRONT" -> {
                    pendingInputs.put(chatId, new String[]{"EDIT_BACK", pending[1], rawText});
                    yield BotMessages.CARD_ASK_BACK;
                }
                case "EDIT_BACK" -> {
                    Optional<Card> cOpt = cardRepository.findById(UUID.fromString(pending[1]));
                    if (cOpt.isEmpty()) yield BotMessages.INVALID_INDEX;
                    Card c = cOpt.get();
                    c.setFront(pending[2]);
                    c.setBack(rawText);
                    cardRepository.update(c);
                    yield BotMessages.CARD_UPDATED.formatted(c.getFront(), c.getBack());
                }
                default -> BotMessages.UNKNOWN_COMMAND;
            };
        }

        if (command.equals("/decks")) {
            List<Deck> list = deckRepository.findByUserId(userId);
            if (list.isEmpty()) return BotMessages.DECKS_EMPTY;
            UUID cur = activeDeckIds.get(chatId);
            StringBuilder sb = new StringBuilder("Ваши колоды:\n");
            for (int i = 0; i < list.size(); i++) {
                Deck d = list.get(i);
                sb.append(i + 1).append(". ").append(d.getName())
                        .append(d.getId().equals(cur) ? " [текущая]" : "").append("\n");
            }
            return sb.append("\nВыбрать колоду: /selectdeck <номер>").toString();
        }

        if (command.startsWith("/selectdeck")) {
            List<Deck> list = deckRepository.findByUserId(userId);
            String[] p = rawText.split("\\s+");
            if (p.length < 2) return BotMessages.INVALID_INDEX;
            try {
                int idx = Integer.parseInt(p[1]);
                if (idx < 1 || idx > list.size()) return BotMessages.INVALID_INDEX;
                Deck sel = list.get(idx - 1);
                activeDeckIds.put(chatId, sel.getId());
                return BotMessages.DECK_SELECTED.formatted(sel.getName());
            } catch (NumberFormatException e) {
                return BotMessages.INVALID_INDEX;
            }
        }

        if (command.equals("/newdeck")) {
            pendingInputs.put(chatId, new String[]{"NEW_DECK"});
            return BotMessages.DECK_ASK_NAME;
        }

        UUID activeDeckId = activeDeckIds.get(chatId);
        Optional<Deck> deckOpt = activeDeckId == null ? Optional.empty() : deckRepository.findById(activeDeckId);

        if (command.equals("/renamedeck")) {
            if (deckOpt.isEmpty()) return BotMessages.DECK_NOT_SELECTED;
            pendingInputs.put(chatId, new String[]{"RENAME_DECK"});
            return BotMessages.DECK_ASK_NEW_NAME;
        }

        if (command.equals("/deletedeck")) {
            if (deckOpt.isEmpty()) return BotMessages.DECK_NOT_SELECTED;
            deckRepository.deleteById(deckOpt.get().getId());
            activeDeckIds.remove(chatId);
            List<Deck> rest = deckRepository.findByUserId(userId);
            if (!rest.isEmpty()) activeDeckIds.put(chatId, rest.get(0).getId());
            return BotMessages.DECK_DELETED;
        }

        if (command.equals("/cards")) {
            if (deckOpt.isEmpty()) return BotMessages.DECK_NOT_SELECTED;
            List<Card> cards = cardRepository.findByDeckId(deckOpt.get().getId());
            if (cards.isEmpty()) return BotMessages.CARDS_EMPTY;
            StringBuilder sb = new StringBuilder("Карточки в колоде «" + deckOpt.get().getName() + "»:\n");
            for (int i = 0; i < cards.size(); i++) {
                sb.append(i + 1).append(". ").append(cards.get(i).getFront())
                        .append(" — ").append(cards.get(i).getBack()).append("\n");
            }
            return sb.toString();
        }

        if (command.equals("/addcard")) {
            if (deckOpt.isEmpty()) return BotMessages.DECK_NOT_SELECTED;
            pendingInputs.put(chatId, new String[]{"ADD_FRONT"});
            return BotMessages.CARD_ASK_FRONT;
        }

        if (command.startsWith("/editcard") || command.startsWith("/deletecard")) {
            if (deckOpt.isEmpty()) return BotMessages.DECK_NOT_SELECTED;
            List<Card> cards = cardRepository.findByDeckId(deckOpt.get().getId());
            String[] p = rawText.split("\\s+");
            if (p.length < 2) return BotMessages.INVALID_INDEX;
            try {
                int idx = Integer.parseInt(p[1]);
                if (idx < 1 || idx > cards.size()) return BotMessages.INVALID_INDEX;
                UUID targetId = cards.get(idx - 1).getId();
                if (command.startsWith("/deletecard")) {
                    cardRepository.deleteById(targetId);
                    return BotMessages.CARD_DELETED;
                }
                pendingInputs.put(chatId, new String[]{"EDIT_FRONT", targetId.toString()});
                return BotMessages.CARD_ASK_FRONT;
            } catch (NumberFormatException e) {
                return BotMessages.INVALID_INDEX;
            }
        }

        return null;
    }

}
