
package bot.presentation.telegram;

import bot.presentation.BotMessages;

import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.AnswerCallbackQuery;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import java.util.ArrayList;
import java.util.List;

public class TelegramBot extends TelegramLongPollingBot {

    private final String botUsername;
    private final ManagerDialogue managerDialogue;

    public TelegramBot(String botToken, String botUsername, ManagerDialogue managerDialogue) {
        super(botToken);
        this.botUsername = botUsername;
        this.managerDialogue = managerDialogue;
    }

    @Override
    public String getBotUsername() {
        return botUsername;
    }

    @Override
    public void onUpdateReceived(Update update) {

        // Обработка обычных текстовых сообщений
        if (update.hasMessage() && update.getMessage().hasText()) {

            Long chatId = update.getMessage().getChatId();
            Long telegramId = update.getMessage().getFrom().getId();
            String userName = update.getMessage().getFrom().getFirstName();
            String incomingText = update.getMessage().getText();

            // Передаем сообщение в ManagerDialogue
            String responseText = managerDialogue.handleMessage(
                    chatId,
                    telegramId,
                    userName,
                    incomingText
            );

            sendReply(
                    chatId,
                    responseText,
                    createKeyboard(incomingText, responseText)
            );
        }

        // Обработка нажатий inline-кнопок
        if (update.hasCallbackQuery()) {

            var callbackQuery = update.getCallbackQuery();

            Long chatId = callbackQuery.getMessage().getChatId();
            Long telegramId = callbackQuery.getFrom().getId();
            String userName = callbackQuery.getFrom().getFirstName();
            String incomingText = callbackQuery.getData();

            // Передаем нажатие кнопки в ManagerDialogue
            String responseText = managerDialogue.handleMessage(
                    chatId,
                    telegramId,
                    userName,
                    incomingText
            );

            sendReply(
                    chatId,
                    responseText,
                    createKeyboard(incomingText, responseText)
            );

            // Убираем индикатор загрузки после нажатия кнопки
            AnswerCallbackQuery answer = new AnswerCallbackQuery();
            answer.setCallbackQueryId(callbackQuery.getId());

            try {
                execute(answer);
            } catch (TelegramApiException e) {
                e.printStackTrace();
            }
        }
    }

    private void sendReply(
            Long chatId,
            String text,
            InlineKeyboardMarkup keyboard
    ) {
        if (text == null || text.isBlank()) {
            return;
        }

        SendMessage message = new SendMessage();
        message.setChatId(chatId.toString());
        message.setText(text);

        if (keyboard != null) {
            message.setReplyMarkup(keyboard);
        }

        try {
            execute(message);
        } catch (TelegramApiException e) {
            e.printStackTrace();
        }
    }

    private InlineKeyboardMarkup createKeyboard(
            String command,
            String response
    ) {
        if (command == null || response == null) {
            return null;
        }

        command = command.trim().toLowerCase();

        List<List<InlineKeyboardButton>> rows = new ArrayList<>();

        // Кнопки после приветствия
        if (command.equals("/start")) {
            rows.add(List.of(
                    createButton("📚 Начать тренировку", "/train")
            ));

            rows.add(List.of(
                    createButton("❓ Помощь", "/help")
            ));
        }

        // Кнопка показа ответа
        else if (command.equals("/train")
                || command.equals("3")
                || command.equals("good")
                || command.equals("2")
                || command.equals("hard")
                || command.equals("1")
                || command.equals("again")
                || command.equals("4")
                || command.equals("easy")) {

            String cardPromptPrefix = BotMessages.TELEGRAM_CARD_PROMPT.substring(
                    0,
                    BotMessages.TELEGRAM_CARD_PROMPT.indexOf("%s")
            );

            if (response.startsWith(cardPromptPrefix)) {
                rows.add(List.of(
                        createButton("👀 Показать ответ", "/flip")
                ));
            }
        }

        // Кнопки оценки после показа ответа
        else if (command.equals("/flip")) {

            rows.add(List.of(
                    createButton("1️⃣ Again", "1"),
                    createButton("2️⃣ Hard", "2")
            ));

            rows.add(List.of(
                    createButton("3️⃣ Good", "3"),
                    createButton("4️⃣ Easy", "4")
            ));
        }

        // Кнопка начала новой тренировки после выхода
        else if (command.equals("/exit")) {
            rows.add(List.of(
                    createButton("📚 Начать тренировку", "/train")
            ));
        }

        if (rows.isEmpty()) {
            return null;
        }

        InlineKeyboardMarkup keyboard = new InlineKeyboardMarkup();
        keyboard.setKeyboard(rows);

        return keyboard;
    }

    private InlineKeyboardButton createButton(
            String text,
            String callbackData
    ) {
        InlineKeyboardButton button = new InlineKeyboardButton();
        button.setText(text);
        button.setCallbackData(callbackData);

        return button;
    }
}
