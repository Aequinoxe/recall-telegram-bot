package bot.infrastructure.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
public class ConnectionFactory {
    //address database
    private static final String URL = "jdbc:postgresql://localhost:5432/recall_bot";
    //This is the PostgreSQL user we received during the installation.
    private static final String USER = "postgres";
    public Connection getConnection() throws SQLException {

        String password = System.getenv("DB_PASSWORD");

        if (password == null || password.isBlank()) {
            throw new IllegalStateException("Environment variable DB_PASSWORD is not set");
        }
        //подключение
        return DriverManager.getConnection(URL, USER, password);
    }
}