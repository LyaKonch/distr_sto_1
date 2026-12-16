package ua.sumdu.traveller;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.sql.Connection;
import java.sql.SQLException;

public class Database {
    private static final HikariDataSource dataSource =
            new HikariDataSource(new HikariConfig("/application.properties"));

    public static Connection getConnection() throws SQLException {
        return dataSource.getConnection();
    }
}