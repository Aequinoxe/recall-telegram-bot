
package bot.infrastructure.repository;

import bot.infrastructure.database.ConnectionFactory;
import org.junit.jupiter.api.BeforeEach;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.UUID;

public abstract class JdbcRepositoryTestSupport {

    protected final ConnectionFactory connectionFactory =
            new ConnectionFactory() {
                @Override
                public Connection getConnection() throws SQLException {
                    String password = System.getenv("DB_PASSWORD");

                    if (password == null || password.isBlank()) {
                        throw new IllegalStateException(
                                "Environment variable DB_PASSWORD is not set"
                        );
                    }

                    return DriverManager.getConnection(
                            "jdbc:postgresql://localhost:5432/recall_bot_test",
                            "postgres",
                            password
                    );
                }
            };

    @BeforeEach
    void cleanDatabase() throws SQLException {
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     TRUNCATE TABLE reviews, cards, decks, users
                     RESTART IDENTITY CASCADE
                     """)) {
            statement.executeUpdate();
        }
    }

    protected void insertUser(UUID id) throws SQLException {
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     INSERT INTO users (id, name)
                     VALUES (?, ?)
                     """)) {
            statement.setObject(1, id);
            statement.setString(2, "Test user");
            statement.executeUpdate();
        }
    }

    protected void insertDeck(UUID id, UUID userId) throws SQLException {
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     INSERT INTO decks (id, user_id, name)
                     VALUES (?, ?, ?)
                     """)) {
            statement.setObject(1, id);
            statement.setObject(2, userId);
            statement.setString(3, "Test deck");
            statement.executeUpdate();
        }
    }

    protected void insertCard(UUID id, UUID deckId) throws SQLException {
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     INSERT INTO cards (id, deck_id, front, back)
                     VALUES (?, ?, ?, ?)
                     """)) {
            statement.setObject(1, id);
            statement.setObject(2, deckId);
            statement.setString(3, "Question");
            statement.setString(4, "Answer");
            statement.executeUpdate();
        }
    }
}
