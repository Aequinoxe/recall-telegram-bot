package bot.infrastructure.repository;

import bot.domain.Review;
import bot.application.repository.ReviewRepository;
import bot.infrastructure.database.ConnectionFactory;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;

public class JdbcReviewRepository implements ReviewRepository {

    private final ConnectionFactory connectionFactory;

    public JdbcReviewRepository(ConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }
    //сохраняет объект Review в таблицу reviews
    @Override
    public void save(Review review) {
        String sql = """
        INSERT INTO reviews (id, card_id, result, reviewed_at)
        VALUES (?, ?, ?, ?)
        """;
        //открываем подключение к базе
        try (Connection connection = connectionFactory.getConnection();
             //готовим запрос
             PreparedStatement statement = connection.prepareStatement(sql)) {
            //заполнение параметров INSERT
            statement.setObject(1, review.getId());
            statement.setObject(2, review.getCardId());
            //превращаем enum ReviewResult в строку (например, GOOD)
            statement.setString(3, review.getResult().name());
            //преобразование в Timestamp
            statement.setTimestamp(4, Timestamp.from(review.getReviewedAt()));
            //выполняет INSERT и сохраняет отзыв в таблице reviews
            statement.executeUpdate();
        }
        //обработка ошибок
        catch (SQLException e) {
            throw new RuntimeException("Failed to save review", e);
        }
    }
}