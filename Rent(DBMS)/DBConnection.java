import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class DBConnection {
    private static final String DEFAULT_HOST = "localhost";
    private static final String DEFAULT_PORT = "3306";
    private static final String DEFAULT_DATABASE = "renttracker";
    private static final String DEFAULT_USER = "root";
    private static final String DEFAULT_PASSWORD = "Selva@2006";
    private static final String MYSQL_OPTIONS = "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";

    public static Connection connect() {
        try {
            String url = buildDatabaseUrl();
            String user = getUser();
            String password = getPassword();

            Connection conn = DriverManager.getConnection(url, user, password);
            System.out.println("Connected to MySQL database.");
            return conn;
        } catch (SQLException e) {
            System.out.println("Database connection failed: " + e.getMessage());
            return null;
        }
    }

    public static boolean initializeSchema() {
        String databaseName = getDatabaseName();
        String user = getUser();
        String password = getPassword();

        try (Connection serverConnection = DriverManager.getConnection(buildServerUrl(), user, password);
             Statement serverStatement = serverConnection.createStatement()) {
            serverStatement.executeUpdate("CREATE DATABASE IF NOT EXISTS `" + databaseName + "`");
        } catch (SQLException e) {
            System.out.println("Could not create database: " + e.getMessage());
            return false;
        }

        String createRentTable = "CREATE TABLE IF NOT EXISTS rent (" +
                "id INT AUTO_INCREMENT PRIMARY KEY, " +
                "user_id INT NOT NULL, " +
                "amount DECIMAL(12,2) NOT NULL, " +
                "`month` VARCHAR(20) NOT NULL, " +
                "`year` INT NOT NULL, " +
                "payment_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP)";

        String createUtilitiesTable = "CREATE TABLE IF NOT EXISTS utilities (" +
                "id INT AUTO_INCREMENT PRIMARY KEY, " +
                "user_id INT NOT NULL, " +
                "type VARCHAR(50) NOT NULL, " +
                "amount DECIMAL(12,2) NOT NULL, " +
                "bill_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP)";

        try (Connection connection = connect()) {
            if (connection == null) {
                return false;
            }

            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate(createRentTable);
                statement.executeUpdate(createUtilitiesTable);
                return true;
            }
        } catch (SQLException e) {
            System.out.println("Schema initialization failed: " + e.getMessage());
            return false;
        }
    }

    private static String buildDatabaseUrl() {
        String configuredUrl = System.getenv("RENT_TRACKER_DB_URL");
        if (configuredUrl != null && !configuredUrl.isBlank()) {
            return configuredUrl;
        }

        return "jdbc:mysql://" + getHost() + ":" + getPort() + "/" + getDatabaseName() + MYSQL_OPTIONS;
    }

    private static String buildServerUrl() {
        return "jdbc:mysql://" + getHost() + ":" + getPort() + "/" + MYSQL_OPTIONS;
    }

    private static String getHost() {
        return System.getenv().getOrDefault("RENT_TRACKER_DB_HOST", DEFAULT_HOST);
    }

    private static String getPort() {
        return System.getenv().getOrDefault("RENT_TRACKER_DB_PORT", DEFAULT_PORT);
    }

    private static String getDatabaseName() {
        return System.getenv().getOrDefault("RENT_TRACKER_DB_NAME", DEFAULT_DATABASE);
    }

    private static String getUser() {
        return System.getenv().getOrDefault("RENT_TRACKER_DB_USER", DEFAULT_USER);
    }

    private static String getPassword() {
        return System.getenv().getOrDefault("RENT_TRACKER_DB_PASSWORD", DEFAULT_PASSWORD);
    }
}