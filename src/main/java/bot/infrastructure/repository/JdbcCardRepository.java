package bot.infrastructure.repository;

import bot.domain.Card;
import bot.application.repository.CardRepository;
import bot.infrastructure.database.ConnectionFactory;

import java.sql.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

//implements CardRepository - подключаем интерфейс, который требует метод findByDeckId()
public class JdbcCardRepository implements CardRepository {
    //подключение к базе
    private final ConnectionFactory connectionFactory;

    //конструктор принимает зависимость
    public JdbcCardRepository(ConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    @Override
    public List<Card> findByDeckId(UUID deckId) {
        //получаем все поля карточек из табл cards, которые принадлежат одной колоде
        String sql = """
                SELECT id, deck_id, front, back, next_review_at,
                       interval_days, repetitions, state,
                       ease_factor, learning_step
                FROM cards
                WHERE deck_id = ?
                """;

        //список с найденными карточками
        List<Card> cards = new ArrayList<>();

        //подключение к базе
        try (Connection connection = connectionFactory.getConnection();
             //подготавливаем SQL-запрос
             PreparedStatement statement = connection.prepareStatement(sql)) {

            //передаем UUID колоды вместо "?"
            statement.setObject(1, deckId);

            //запрос и получение результата, запрос типа SELECT
            try (ResultSet resultSet = statement.executeQuery()) {

                //переходит к первой карточке колоды, затем ко второй и тд, пока карточки не закончатся
                while (resultSet.next()) {
                    cards.add(mapCard(resultSet));
                }
            }

            //обработка ошибки
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find cards by deck id", e);
        }

        return cards;
    }

    @Override
    public List<Card> findDueByDeckId(UUID deckId, Instant now) {
        String sql = """
                SELECT id, deck_id, front, back, next_review_at,
                       interval_days, repetitions, state,
                       ease_factor, learning_step
                FROM cards
                WHERE deck_id = ?
                  AND (next_review_at IS NULL OR next_review_at <= ?)
                """;

        List<Card> cards = new ArrayList<>();

        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setObject(1, deckId);
            statement.setTimestamp(2, Timestamp.from(now));

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    cards.add(mapCard(resultSet));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Failed to find due cards by deck id", e);
        }

        return cards;
    }

    // SQL-запрос на добавление новой строки в таблицу cards
    @Override
    public void save(Card card) {
        String sql = """
                INSERT INTO cards (
                    id, deck_id, front, back, next_review_at,
                    interval_days, repetitions, state,
                    ease_factor, learning_step
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            // подставляем данные карточки на место ?
            statement.setObject(1, card.getId());
            statement.setObject(2, card.getDeckId());
            statement.setString(3, card.getFront());
            statement.setString(4, card.getBack());

            setNextReviewAt(statement, 5, card.getNextReviewAt());

            statement.setInt(6, card.getIntervalDays());
            statement.setInt(7, card.getRepetitions());

            // сохраняем значение перечисления(enum)
            statement.setString(8, card.getCardState().name());
            statement.setDouble(9, card.getEaseFactor());
            statement.setString(10, card.getLearningStep().name());

            // выполняем запрос на запись в базу
            statement.executeUpdate();

        } catch (SQLException e) {
            throw new RuntimeException("Failed to save card", e);
        }
    }

    @Override
    public Optional<Card> findById(UUID id) {
        // ищем конкретную карточку по её ID
        String sql = """
                SELECT id, deck_id, front, back, next_review_at,
                       interval_days, repetitions, state,
                       ease_factor, learning_step
                FROM cards
                WHERE id = ?
                """;

        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setObject(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(mapCard(resultSet));
                }
            }

            // возвращаем найденную карточку, в Optional
            return Optional.empty();

        } catch (SQLException e) { //иначе пустой
            throw new RuntimeException("Failed to find card by id", e);
        }
    }

    @Override
    public void update(Card card) {
        // обновляем вопрос (front) и ответ (back) у карточки с указанным ID
        String sql = """
                UPDATE cards
                SET front = ?,
                    back = ?,
                    next_review_at = ?,
                    interval_days = ?,
                    repetitions = ?,
                    state = ?,
                    ease_factor = ?,
                    learning_step = ?
                WHERE id = ?
                """;

        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, card.getFront());
            statement.setString(2, card.getBack());

            setNextReviewAt(statement, 3, card.getNextReviewAt());

            statement.setInt(4, card.getIntervalDays());
            statement.setInt(5, card.getRepetitions());
            statement.setString(6, card.getCardState().name());
            statement.setDouble(7, card.getEaseFactor());
            statement.setString(8, card.getLearningStep().name());
            statement.setObject(9, card.getId());

            // применяем изменения в базе
            statement.executeUpdate();

        } catch (SQLException e) {
            throw new RuntimeException("Failed to update card", e);
        }
    }

    @Override
    public void deleteById(UUID cardId) {
        //удаляем карту по id
        String sql = "DELETE FROM cards WHERE id = ?";

        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setObject(1, cardId);
            statement.executeUpdate();

        } catch (SQLException e) {
            throw new RuntimeException("Failed to delete card", e);
        }
    }

    private Card mapCard(ResultSet resultSet) throws SQLException {
        Card card = new Card(
                resultSet.getObject("id", UUID.class),
                resultSet.getObject("deck_id", UUID.class),
                resultSet.getString("front"),
                resultSet.getString("back")
        );

        //получение даты следующего повторения
        Timestamp nextReviewTimestamp = resultSet.getTimestamp("next_review_at");

        //в базе дата мб NULL
        if (nextReviewTimestamp != null) {
            //преобразуем в Java Instant
            card.setNextReviewAt(nextReviewTimestamp.toInstant());
        }

        //получение интервала и количества повторений и запись в объект Card
        card.setIntervalDays(resultSet.getInt("interval_days"));
        card.setRepetitions(resultSet.getInt("repetitions"));

        String state = resultSet.getString("state");
        if (state != null) {
            //преобразование строки в соответствующее значение перечисления
            card.setCardState(Card.CardState.valueOf(state));
        }

        double easeFactor = resultSet.getDouble("ease_factor");
        if (!resultSet.wasNull()) {
            card.setEaseFactor(easeFactor);
        }

        String learningStep = resultSet.getString("learning_step");
        if (learningStep != null) {
            card.setLearningStep(Card.LearningStep.valueOf(learningStep));
        }

        return card;
    }

    private void setNextReviewAt(
            PreparedStatement statement,
            int parameterIndex,
            Instant nextReviewAt
    ) throws SQLException {
        // если дата следующего повторения ещё не назначена
        if (nextReviewAt == null) {
            statement.setNull(parameterIndex, Types.TIMESTAMP);
        } else {
            // преобразуем Java Instant в SQL Timestamp
            statement.setTimestamp(parameterIndex, Timestamp.from(nextReviewAt));
        }
    }
}
