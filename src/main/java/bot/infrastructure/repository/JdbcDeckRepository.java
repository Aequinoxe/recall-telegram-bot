
package bot.infrastructure.repository;

import bot.domain.Deck;
import bot.application.repository.DeckRepository;
import bot.infrastructure.database.ConnectionFactory;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

//класс обязуется реализовать методы интерфейса DeckRepository
public class JdbcDeckRepository implements DeckRepository {
    //храним подключение к базе
    private final ConnectionFactory connectionFactory;

    //внедрение зависимости
    public JdbcDeckRepository(ConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }
    //метод находит одну колоду
    @Override
    public Optional<Deck> findById(UUID id) {
        String sql = "SELECT id, user_id, name FROM decks WHERE id = ?";

        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    Deck deck = new Deck(
                            resultSet.getObject("id", UUID.class),
                            resultSet.getString("name"),
                            resultSet.getObject("user_id", UUID.class)
                    );

                    return Optional.of(deck);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find deck by id", e);
        }
        return Optional.empty();
    }

    //метод находит все колоды пользователя
    @Override
    public List<Deck> findByUserId(UUID userId) {
        String sql = "SELECT id, user_id, name FROM decks WHERE user_id = ?";
        //сбор результатов
        List<Deck> decks = new ArrayList<>();
        //автоматическое закрытие соединений
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setObject(1, userId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    Deck deck = new Deck(
                            resultSet.getObject("id", UUID.class),
                            resultSet.getString("name"),
                            resultSet.getObject("user_id", UUID.class)
                    );

                    decks.add(deck);
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Failed to find decks by user id", e);
        }

        return decks;
    }

    @Override
    public void save(Deck deck) {
        String sql = "INSERT INTO decks (id, user_id, name) VALUES (?, ?, ?)";

// try-with-resources автоматически закроет соединение и запрос после выполнения
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            // Подставляем значения из объекта Deck на место ?
            statement.setObject(1, deck.getId()); // UUID колоды
            statement.setObject(2, deck.getUserId());
            statement.setString(3, deck.getName());

            // Выполняем запрос на изменение данных в БД
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to save deck", e);
        }
    }

    @Override
    public void update(Deck deck) {
        //меняем name у коллоды с id
        String sql = "UPDATE decks SET name = ? WHERE id = ?";

        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, deck.getName()); // Новое название колоды
            statement.setObject(2, deck.getId()); // ID обновляемой колоды

            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to update deck", e);
        }
    }

    @Override
    public void deleteById(UUID deckId) {
        // Удаляем колоду по её ID
        String sql = "DELETE FROM decks WHERE id = ?";

        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setObject(1, deckId); // ID удаляемой колоды

            statement.executeUpdate(); //подгрузили правки
        } catch (SQLException e) { //искл
            throw new RuntimeException("Failed to delete deck", e);
        }
    }

}
