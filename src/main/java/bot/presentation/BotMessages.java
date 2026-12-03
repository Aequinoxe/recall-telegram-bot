package bot.presentation;

public final class BotMessages {

    // Общие сообщения

    public static final String WELCOME = """
            ============================================
                  Добро пожаловать в Recall Bot!
            ============================================

            Привет! Я Recall Bot — твой помощник
            в изучении и запоминании материала.

            Я использую карточки для повторения:
            сначала ты видишь вопрос и вспоминаешь ответ,
            а затем проверяешь себя.

            Через некоторое время я предложу тебе
            повторить карточку, чтобы проверить,
            насколько хорошо ты запомнил материал.

            Интервал до следующего повторения зависит
            от того, насколько легко тебе удалось
            вспомнить ответ. Поэтому для максимальной
            эффективности важно оценивать себя честно.

            Давай начнём учиться!

            Введи /help, чтобы посмотреть список команд.
            ============================================
            """;

    public static final String GOODBYE = """
            ============================================
            Тренировка завершена!
            Спасибо за занятие и до встречи!
            ============================================
            """;

    public static final String UNKNOWN_COMMAND =
            "Неизвестная команда. Введи /help для вызова списка доступных команд.";

    public static final String NO_CARDS =
            "В этой колоде пока нет карточек.";

    public static final String INVALID_ACTION = """
            Сейчас это действие недоступно.
            Введи /help, чтобы узнать доступные команды.
            """;

    public static final String TRAINING_FINISHED =
            "Тренировка завершена!";

    public static final String GRADE_OPTIONS = """
            Оцените, насколько хорошо вы вспомнили ответ:

            1 или AGAIN — не удалось вспомнить.
            2 или HARD — вспомнил с трудом.
            3 или GOOD — вспомнил.
            4 или EASY — вспомнил легко.
            """;


    // Сообщения консольного интерфейса

    public static final String CONSOLE_HELP = """
            Правила тренировки:

            1. Прочитайте английское слово.
            2. Попробуйте вспомнить перевод.
            3. Нажмите Enter, чтобы открыть ответ.
            4. Оцените свой ответ:

               1/AGAIN — не удалось вспомнить.
               2/HARD — вспомнил с трудом.
               3/GOOD — вспомнил.
               4/EASY — вспомнил легко.

            Команды:
            /start — начать тренировку.
            /help — показать эту справку.
            /exit — завершить работу.
            /continue — продолжить работу.
            """;

    public static final String CONSOLE_CARD_PROMPT =
            "Слово: %s%nНажмите Enter, чтобы открыть ответ.";

    public static final String CONSOLE_CARD_WITH_ANSWER =
            "Слово: %s%nПеревод: %s";

    public static final String CONSOLE_ANSWER =
            "Перевод: %s";

    public static final String CONSOLE_CONTINUE_HINT =
            "Нажмите /continue для возвращения к карточке.";


    // Сообщения Telegram-интерфейса

    public static final String TELEGRAM_HELP = """
            Правила тренировки:

            1. Прочитай слово и вспомни перевод.
            2. Нажми /flip, чтобы открыть ответ.
            3. Оцени себя:

               1/AGAIN — не вспомнил.
               2/HARD — с трудом.
               3/GOOD — вспомнил.
               4/EASY — легко.

            Команды:
            /start — приветствие и справка.
            /train — начать тренировку.
            /flip — открыть ответ.
            /help — показать эту справку.
            /continue — продолжить работу.
            /exit — завершить тренировку.
            """;

    public static final String TELEGRAM_CARD_PROMPT =
            "Слово: %s%nНажми /flip, чтобы открыть ответ.";

    public static final String TELEGRAM_CARD_WITH_ANSWER =
            "Слово: %s%nПеревод: %s%n%n" + GRADE_OPTIONS;

    public static final String TELEGRAM_ANSWER =
            "Перевод: %s%n%n" + GRADE_OPTIONS;

    public static final String TELEGRAM_CONTINUE_HINT =
            "\nНажми /continue для возвращения к карточке.";

    public static final String TELEGRAM_START_REQUIRED =
            "Сначала введи /start, чтобы познакомиться с ботом и посмотреть справку.";

    public static final String TELEGRAM_TRAINING_REQUIRED = """
        Сейчас тренировка не запущена.
        Введи /train, чтобы начать тренировку,
        или /help, чтобы посмотреть доступные команды.
        """;

    public static final String TELEGRAM_NO_ACTIVE_TRAINING = """
        Сейчас нет активной тренировки.
        Введи /train, чтобы начать новую,
        или /help, чтобы посмотреть доступные команды.
        """;

    public static final String TELEGRAM_ALREADY_ACTIVE =
            "У тебя уже есть активная тренировка. Введи /continue, "
                    + "чтобы вернуться к карточке, или /exit, чтобы завершить её.";

    public static final String TELEGRAM_TRAINING_FINISHED =
            TRAINING_FINISHED + "\nВведи /train, чтобы пройти еще раз.";

    private BotMessages() {
    }
}