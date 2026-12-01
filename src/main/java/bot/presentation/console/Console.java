package bot.presentation.console;

import bot.application.Dialogue;
import bot.domain.Card;
import bot.domain.Review;
import bot.presentation.BotMessages;

import java.util.Locale;
import java.util.Optional;
import java.util.Scanner;

import static bot.domain.Review.ReviewResult.*;

public class Console {

    private final Dialogue dialogue;
    private final Scanner scanner = new Scanner(System.in);

    public Console(Dialogue dialogue) {
        this.dialogue = dialogue;
    }

    private void showCard(Card card) {
        System.out.println(
                BotMessages.CONSOLE_CARD_PROMPT.formatted(card.getFront())
        );
    }

    private void showNextCard(Optional<Card> cardOpt) {
        if (cardOpt.isPresent()) {
            showCard(cardOpt.get());
        } else {
            System.out.println(BotMessages.TRAINING_FINISHED);
        }
    }

    public void run() {
        System.out.println(BotMessages.WELCOME);
        System.out.println(BotMessages.CONSOLE_HELP);

        while (true) {

            System.out.print("> ");

            if (!scanner.hasNextLine()) {
                return;
            }

            String command = scanner.nextLine()
                    .trim()
                    .toLowerCase(Locale.ROOT);

            try {
                switch (command) {

                    case "/help" -> {
                        System.out.println(BotMessages.CONSOLE_HELP);

                        if (dialogue.isActive()) {
                            System.out.println(
                                    BotMessages.CONSOLE_CONTINUE_HINT
                            );
                        }
                    }

                    case "/continue" -> {
                        if (dialogue.isActive()) {

                            // Консоль не хранит состояние тренировки.
                            // Она запрашивает у Dialogue текущую карточку.

                            Card card = dialogue.getCurrentCard()
                                    .orElseThrow(IllegalStateException::new);

                            if (dialogue.getCurrentState()
                                    == Dialogue.DialogueState.WAITING_FOR_FLIP) {

                                showCard(card);

                            } else {
                                System.out.println(
                                        BotMessages.CONSOLE_CARD_WITH_ANSWER
                                                .formatted(
                                                        card.getFront(),
                                                        card.getBack()
                                                )
                                );

                                System.out.println(BotMessages.GRADE_OPTIONS);
                            }

                        } else {
                            System.out.println(BotMessages.INVALID_ACTION);
                        }
                    }

                    case "/start" -> {
                        Optional<Card> firstCard = dialogue.start();

                        if (firstCard.isPresent()) {
                            showCard(firstCard.get());
                        } else {
                            System.out.println(BotMessages.NO_CARDS);
                        }
                    }

                    case "" -> {
                        if (dialogue.getCurrentState()
                                == Dialogue.DialogueState.WAITING_FOR_FLIP) {

                            String answer = dialogue.flipCard();

                            System.out.println(
                                    BotMessages.CONSOLE_ANSWER.formatted(answer)
                            );

                            System.out.println(BotMessages.GRADE_OPTIONS);

                        } else if (dialogue.getCurrentState()
                                == Dialogue.DialogueState.WAITING_FOR_GRADE) {

                            System.out.println(BotMessages.GRADE_OPTIONS);

                        } else {
                            System.out.println(BotMessages.INVALID_ACTION);
                        }
                    }

                    case "1", "again" ->
                            showNextCard(dialogue.processGrade(AGAIN));

                    case "2", "hard" ->
                            showNextCard(dialogue.processGrade(HARD));

                    case "3", "good" ->
                            showNextCard(dialogue.processGrade(GOOD));

                    case "4", "easy" ->
                            showNextCard(dialogue.processGrade(EASY));

                    case "/exit" -> {
                        System.out.println(BotMessages.GOODBYE);
                        return;
                    }

                    default ->
                            System.out.println(BotMessages.UNKNOWN_COMMAND);
                }

            } catch (IllegalStateException exception) {
                System.out.println(BotMessages.INVALID_ACTION);
            }
        }
    }
}