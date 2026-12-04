package bot.infrastructure.repository;

import bot.domain.Card;
import bot.application.repository.CardRepository;
import bot.infrastructure.database.ConnectionFactory;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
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
        String sql = "SELECT id, deck_id, front, back, next_review_at, interval_days, repetitions, state FROM cards WHERE deck_id = ?";
        //список с найденными карточками
        List<Card> cards = new ArrayList<>();
        //подключение к базе
        try (Connection connection = connectionFactory.getConnection();
             //подготавливаем SQL-запрос
             PreparedStatement statement = connection.prepareStatement(sql)) {
            //передаем UUID колоды вместо "?"
            statement.setObject(1, deckId);
            //запрос и получение результата
            try (ResultSet resultSet = statement.executeQuery()) {
                //переходит к первой карточке колоды, затем ко второй и тд, пока карточки не закончатся
                while (resultSet.next()) {
                    Card card = new Card(
                            resultSet.getObject("id", UUID.class),
                            resultSet.getObject("deck_id", UUID.class),
                            resultSet.getString("front"),
                            resultSet.getString("back")
                    );
                    Timestamp nextReviewTimestamp = resultSet.getTimestamp("next_review_at");
                    //в базе дата мб NULL
                    if (nextReviewTimestamp != null) {
                        //преобразуем в Java Instant
                        card.setNextReviewAt(nextReviewTimestamp.toInstant());
                    }
                    //получение интервала и количества повторений и запись в объект Card
                    card.setIntervalDays(resultSet.getInt("interval_days"));
                    card.setRepetitions(resultSet.getInt("repetitions"));
                    //преобразование строки в соответствующее значение перечисления
                    card.setCardState(Card.CardState.valueOf(resultSet.getString("state")));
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
}