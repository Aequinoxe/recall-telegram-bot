package bot.infrastructure.database;

import java.sql.Connection;
import java.sql.SQLException;

public class DatabaseConnectionCheck {
    public static void main(String[] args) {

        ConnectionFactory connectionFactory =
                new ConnectionFactory();

        try (Connection connection =
                     connectionFactory.getConnection()) {

            System.out.println(
                    "Connected to: " +
                            connection.getMetaData().getDatabaseProductName()
            );

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Database connection failed", e
            );
        }
    }
}
