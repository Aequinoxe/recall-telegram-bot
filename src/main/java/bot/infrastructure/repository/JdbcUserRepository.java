package bot.infrastructure.repository;

import bot.application.repository.UserRepository;
import bot.domain.User;
import bot.infrastructure.database.ConnectionFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.sql.ResultSet;
import java.util.Optional;
import java.util.UUID;
import java.time.OffsetDateTime;//для чтения даты из базы
import java.time.ZoneOffset;

public class JdbcUserRepository implements UserRepository {

    private final ConnectionFactory connectionFactory;

    public JdbcUserRepository(ConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    @Override
    public void save(User user) {
        if (existsById(user.getId())) {
            update(user);
        } else {
            insert(user);
        }
    }

    //Создаёт нового пользователя в базе данных
    private void insert(User user) {
        String sql = """
                INSERT INTO users
                (id, telegram_id, name, last_review_at, streak_days, notifications_enabled)
                VALUES (?, ?, ?, ?, ?, ?)
                """;

        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setObject(1, user.getId());

            if (user.getTelegramId() == null) {
                statement.setNull(2, Types.BIGINT);
            } else {
                statement.setLong(2, user.getTelegramId());
            }

            statement.setString(3, user.getName());

            if (user.getLastReviewAt() == null) {
                statement.setNull(4, Types.TIMESTAMP_WITH_TIMEZONE);
            } else {
                statement.setObject(4, user.getLastReviewAt().atOffset(ZoneOffset.UTC));
            }

            statement.setInt(5, user.getStreakDays());
            statement.setBoolean(6, user.isNotificationsEnabled());

            statement.executeUpdate();

        } catch (SQLException e) {
            throw new RuntimeException("Could not save user", e);
        }
    }

    @Override
    public Optional<User> findById(UUID id) {
        String sql = """
                SELECT id, telegram_id, name, last_review_at, streak_days, notifications_enabled
                FROM users
                WHERE id = ?
                """;

        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setObject(1, id);

            try (var resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return Optional.of(mapUser(resultSet));
                }

                return Optional.empty();
            }

        } catch (SQLException e) {
            throw new RuntimeException("Could not find user", e);
        }
    }

    @Override
    public Optional<User> findByTelegramId(Long telegramId) {
        if (telegramId == null) {
            throw new IllegalArgumentException("Telegram ID cannot be null");
        }

        String sql = """
                SELECT id, telegram_id, name, last_review_at, streak_days, notifications_enabled
                FROM users
                WHERE telegram_id = ?
                """;

        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, telegramId);

            try (var resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return Optional.of(mapUser(resultSet));
                }

                return Optional.empty();
            }

        } catch (SQLException e) {
            throw new RuntimeException("Could not find user by Telegram ID", e);
        }
    }

    //Преобразует запись из базы данных в объект User
    private User mapUser(ResultSet resultSet) throws SQLException {
        long telegramIdValue = resultSet.getLong("telegram_id");
        Long telegramId = resultSet.wasNull() ? null : telegramIdValue;

        User user = new User(
                resultSet.getObject("id", UUID.class),
                telegramId,
                resultSet.getString("name")
        );

        OffsetDateTime lastReviewAt =
                resultSet.getObject("last_review_at", OffsetDateTime.class);

        if (lastReviewAt != null) {
            user.setLastReviewAt(lastReviewAt.toInstant());
        }

        user.setStreakDays(resultSet.getInt("streak_days"));
        user.setNotificationsEnabled(
                resultSet.getBoolean("notifications_enabled")
        );

        return user;
    }

    @Override
    public void update(User user) {
        String sql = """
            UPDATE users
            SET telegram_id = ?,
                name = ?,
                last_review_at = ?,
                streak_days = ?,
                notifications_enabled = ?
            WHERE id = ?
            """;

        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            if (user.getTelegramId() == null) {
                statement.setNull(1, Types.BIGINT);
            } else {
                statement.setLong(1, user.getTelegramId());
            }

            statement.setString(2, user.getName());

            if (user.getLastReviewAt() == null) {
                statement.setNull(3, Types.TIMESTAMP_WITH_TIMEZONE);
            } else {
                statement.setObject(3, user.getLastReviewAt().atOffset(ZoneOffset.UTC));
            }

            statement.setInt(4, user.getStreakDays());
            statement.setBoolean(5, user.isNotificationsEnabled());
            statement.setObject(6, user.getId());

            int updatedRows = statement.executeUpdate();

            if (updatedRows == 0) {
                throw new IllegalArgumentException(
                        "User not found: " + user.getId()
                );
            }

        } catch (SQLException e) {
            throw new RuntimeException("Could not update user", e);
        }
    }

    //возвращает true или false
    @Override
    public boolean existsById(UUID id) {
        String sql = """
            SELECT EXISTS(
                SELECT 1
                FROM users
                WHERE id = ?
            )
            """;

        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setObject(1, id);

            try (var resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getBoolean(1);//получает результат проверки
            }

        } catch (SQLException e) {
            throw new RuntimeException("Could not check user existence", e);
        }
    }
}