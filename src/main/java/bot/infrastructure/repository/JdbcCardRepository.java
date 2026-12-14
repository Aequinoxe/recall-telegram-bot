
package bot.infrastructure.repository;

import bot.domain.Card;
import bot.application.repository.CardRepository;
import bot.infrastructure.database.ConnectionFactory;
import java.sql.*;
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
                    Card card = new Card(
                            resultSet.getObject("id", UUID.class),
                            resultSet.getObject("deck_id", UUID.class),
                            resultSet.getString("front"),
                            resultSet.getString("back")
                    );

                    //получение даты следующего повторения
                    Timestamp nextReviewTimestamp =
                            resultSet.getTimestamp("next_review_at");

                    //в базе дата мб NULL
                    if (nextReviewTimestamp != null) {
                        //преобразуем в Java Instant
                        card.setNextReviewAt(nextReviewTimestamp.toInstant());
                    }

                    //получение интервала и количества повторений и запись в объект Card
                    card.setIntervalDays(resultSet.getInt("interval_days"));
                    card.setRepetitions(resultSet.getInt("repetitions"));

                    //преобразование строки в соответствующее значение перечисления
                    card.setCardState(
                            Card.CardState.valueOf(resultSet.getString("state"))
                    );

                    card.setEaseFactor(resultSet.getDouble("ease_factor"));

                    card.setLearningStep(
                            Card.LearningStep.valueOf(
                                    resultSet.getString("learning_step")
                            )
                    );

                    //каждая обработанная карточка попадает в список cards
                    cards.add(card);
                }
            }

            //обработка ошибки
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find cards by deck id", e);
        }

        return cards;
    }

    @Override
    public void save(Card card) {
        // SQL-запрос на добавление новой строки в таблицу cards
        String sql = """
                INSERT INTO cards (id, deck_id, front, back, next_review_at, interval_days, repetitions, state)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            // подставляем данные карточки на место ?
            statement.setObject(1, card.getId());
            statement.setObject(2, card.getDeckId());
            statement.setString(3, card.getFront());
            statement.setString(4, card.getBack());

            // если дата следующего повторения ещё не назначена
            if (card.getNextReviewAt() == null) {
                statement.setNull(5, Types.TIMESTAMP);
            } else {
                // преобразуем Java Instant в SQL Timestamp
                statement.setTimestamp(5, Timestamp.from(card.getNextReviewAt()));
            }

            statement.setInt(6, card.getIntervalDays());
            statement.setInt(7, card.getRepetitions());
            // сохраняем значение перечисления(enum)
            statement.setString(8, card.getCardState().name());

            // выполняем запрос на запись в базу
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to save card", e);
        }
    }

    @Override
    public Optional<Card> findById(UUID id) {
        // ищем конкретную карточку по её ID
        String sql = "SELECT id, deck_id, front, back, next_review_at, interval_days, repetitions, state FROM cards WHERE id = ?";
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    Card card = new Card(
                            resultSet.getObject("id", UUID.class),
                            resultSet.getObject("deck_id", UUID.class),
                            resultSet.getString("front"),
                            resultSet.getString("back")
                    );

                    Timestamp nextReviewTimestamp = resultSet.getTimestamp("next_review_at");
                    if (nextReviewTimestamp != null) {
                        card.setNextReviewAt(nextReviewTimestamp.toInstant());
                    }

                    card.setIntervalDays(resultSet.getInt("interval_days"));
                    card.setRepetitions(resultSet.getInt("repetitions"));
                    card.setCardState(Card.CardState.valueOf(resultSet.getString("state")));

                    return Optional.of(card);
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
        String sql = "UPDATE cards SET front = ?, back = ? WHERE id = ?";
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, card.getFront());
            statement.setString(2, card.getBack());
            statement.setObject(3, card.getId());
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

}
