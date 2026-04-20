import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ExpenseService {

    public boolean initializeDatabase() {
        return DBConnection.initializeSchema();
    }

    public boolean addRent(int userId, double amount, String month, int year) {
        if (!isValidUserId(userId) || !isValidAmount(amount) || !isValidText(month) || !isValidYear(year)) {
            return false;
        }

        String sql = "INSERT INTO rent(user_id, amount, `month`, `year`, payment_date) VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP)";

        try (Connection conn = DBConnection.connect()) {
            if (conn == null) {
                return false;
            }

            try (PreparedStatement ps = conn.prepareStatement(sql)) {

                ps.setInt(1, userId);
                ps.setDouble(2, amount);
                ps.setString(3, month.trim());
                ps.setInt(4, year);

                return ps.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
            return false;
        }
    }

    public boolean addUtility(int userId, String type, double amount) {
        if (!isValidUserId(userId) || !isValidAmount(amount) || !isValidText(type)) {
            return false;
        }

        String sql = "INSERT INTO utilities(user_id, type, amount, bill_date) VALUES (?, ?, ?, CURRENT_TIMESTAMP)";

        try (Connection conn = DBConnection.connect()) {
            if (conn == null) {
                return false;
            }

            try (PreparedStatement ps = conn.prepareStatement(sql)) {

                ps.setInt(1, userId);
                ps.setString(2, type.trim());
                ps.setDouble(3, amount);

                return ps.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
            return false;
        }
    }

    public double getTotalExpense(int userId) {
        if (!isValidUserId(userId)) {
            return 0;
        }

        String query = "SELECT " +
            "(SELECT IFNULL(SUM(amount),0) FROM rent WHERE user_id=?) +" +
            "(SELECT IFNULL(SUM(amount),0) FROM utilities WHERE user_id=?)";

        return executeTotalQuery(query, userId, userId);
    }

    public double getMonthlyExpense(int userId, String month, int year) {
        if (!isValidUserId(userId) || !isValidText(month) || !isValidYear(year)) {
            return 0;
        }

        String normalizedMonth = month.trim();
        String query = "SELECT " +
            "(SELECT IFNULL(SUM(amount),0) FROM rent WHERE user_id=? AND LOWER(`month`) = LOWER(?) AND `year`=?) +" +
            "(SELECT IFNULL(SUM(amount),0) FROM utilities WHERE user_id=? AND MONTH(bill_date)=? AND YEAR(bill_date)=?)";

        return executeTotalQuery(query, userId, normalizedMonth, year, userId, monthNumber(normalizedMonth), year);
    }

    public String getExpenseSummary(int userId, String month, int year) {
        if (!isValidUserId(userId) || !isValidText(month) || !isValidYear(year)) {
            return "Invalid summary input";
        }

        double monthlyTotal = getMonthlyExpense(userId, month, year);
        double overallTotal = getTotalExpense(userId);

        return "User " + userId + " | " + month.trim() + " " + year +
                " | Monthly Total: " + monthlyTotal +
                " | All-Time Total: " + overallTotal;
    }

    public String getAllRecords(int userId) {
        if (!isValidUserId(userId)) {
            return "Invalid user id";
        }

        String sql = "SELECT record_type, record_id, user_id, item_name, amount, record_date FROM (" +
                "SELECT 'Rent' AS record_type, id AS record_id, user_id, CONCAT(`month`, ' ', `year`) AS item_name, amount, payment_date AS record_date FROM rent WHERE user_id=? " +
                "UNION ALL " +
                "SELECT 'Utility' AS record_type, id AS record_id, user_id, type AS item_name, amount, bill_date AS record_date FROM utilities WHERE user_id=?" +
                ") AS records ORDER BY record_date DESC, record_id DESC";

        List<String> rows = new ArrayList<>();

        try (Connection conn = DBConnection.connect()) {
            if (conn == null) {
                return "Database connection failed";
            }

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, userId);
                ps.setInt(2, userId);

                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String line = rs.getString("record_type") +
                                " | ID: " + rs.getInt("record_id") +
                                " | User: " + rs.getInt("user_id") +
                                " | Item: " + rs.getString("item_name") +
                                " | Amount: " + rs.getDouble("amount") +
                                " | Date: " + rs.getTimestamp("record_date");
                        rows.add(line);
                    }
                }
            }
        } catch (SQLException e) {
            return "Failed to load records: " + e.getMessage();
        }

        if (rows.isEmpty()) {
            return "No records found for user " + userId;
        }

        StringBuilder output = new StringBuilder();
        output.append("Expense Records for User ").append(userId).append("\n");
        output.append("--------------------------------------------------\n");

        for (String row : rows) {
            output.append(row).append("\n");
        }

        return output.toString();
    }

    public List<Object[]> getAllRecordRows(int userId) {
        List<Object[]> rows = new ArrayList<>();

        if (!isValidUserId(userId)) {
            return rows;
        }

        String sql = "SELECT record_type, record_id, user_id, item_name, amount, record_date FROM (" +
                "SELECT 'Rent' AS record_type, id AS record_id, user_id, CONCAT(`month`, ' ', `year`) AS item_name, amount, payment_date AS record_date FROM rent WHERE user_id=? " +
                "UNION ALL " +
                "SELECT 'Utility' AS record_type, id AS record_id, user_id, type AS item_name, amount, bill_date AS record_date FROM utilities WHERE user_id=?" +
                ") AS records ORDER BY record_date DESC, record_id DESC";

        try (Connection conn = DBConnection.connect()) {
            if (conn == null) {
                return rows;
            }

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, userId);
                ps.setInt(2, userId);

                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        rows.add(new Object[]{
                                rs.getString("record_type"),
                                rs.getInt("record_id"),
                                rs.getInt("user_id"),
                                rs.getString("item_name"),
                                rs.getDouble("amount"),
                                rs.getTimestamp("record_date")
                        });
                    }
                }
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }

        return rows;
    }

    public boolean updateRentExpense(int recordId, int userId, double amount, String month, int year) {
        if (!isValidRecordId(recordId) || !isValidUserId(userId) || !isValidAmount(amount) || !isValidText(month) || !isValidYear(year)) {
            return false;
        }

        String sql = "UPDATE rent SET amount=?, `month`=?, `year`=? WHERE id=? AND user_id=?";
        return executeUpdate(sql, amount, month.trim(), year, recordId, userId);
    }

    public boolean updateUtilityExpense(int recordId, int userId, String type, double amount) {
        if (!isValidRecordId(recordId) || !isValidUserId(userId) || !isValidAmount(amount) || !isValidText(type)) {
            return false;
        }

        String sql = "UPDATE utilities SET type=?, amount=? WHERE id=? AND user_id=?";
        return executeUpdate(sql, type.trim(), amount, recordId, userId);
    }

    public boolean deleteRentExpense(int recordId, int userId) {
        if (!isValidRecordId(recordId) || !isValidUserId(userId)) {
            return false;
        }

        return executeUpdate("DELETE FROM rent WHERE id=? AND user_id=?", recordId, userId);
    }

    public boolean deleteUtilityExpense(int recordId, int userId) {
        if (!isValidRecordId(recordId) || !isValidUserId(userId)) {
            return false;
        }

        return executeUpdate("DELETE FROM utilities WHERE id=? AND user_id=?", recordId, userId);
    }

    private double executeTotalQuery(String sql, Object... parameters) {
        double total = 0;

        try (Connection conn = DBConnection.connect()) {
            if (conn == null) {
                return 0;
            }

            try (PreparedStatement ps = conn.prepareStatement(sql)) {

                for (int index = 0; index < parameters.length; index++) {
                    Object parameter = parameters[index];
                    int parameterIndex = index + 1;

                    if (parameter instanceof Integer) {
                        ps.setInt(parameterIndex, (Integer) parameter);
                    } else if (parameter instanceof Double) {
                        ps.setDouble(parameterIndex, (Double) parameter);
                    } else {
                        ps.setObject(parameterIndex, parameter);
                    }
                }

                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        total = rs.getDouble(1);
                    }
                }
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }

        return total;
    }

    private boolean executeUpdate(String sql, Object... parameters) {
        try (Connection conn = DBConnection.connect()) {
            if (conn == null) {
                return false;
            }

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                for (int index = 0; index < parameters.length; index++) {
                    Object parameter = parameters[index];
                    int parameterIndex = index + 1;

                    if (parameter instanceof Integer) {
                        ps.setInt(parameterIndex, (Integer) parameter);
                    } else if (parameter instanceof Double) {
                        ps.setDouble(parameterIndex, (Double) parameter);
                    } else {
                        ps.setObject(parameterIndex, parameter);
                    }
                }

                return ps.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
            return false;
        }
    }

    private boolean isValidUserId(int userId) {
        return userId > 0;
    }

    private boolean isValidAmount(double amount) {
        return amount > 0;
    }

    private boolean isValidText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private boolean isValidYear(int year) {
        return year >= 2000 && year <= 2100;
    }

    private boolean isValidRecordId(int recordId) {
        return recordId > 0;
    }

    private int monthNumber(String month) {
        switch (month.toLowerCase()) {
            case "january":
            case "jan":
                return 1;
            case "february":
            case "feb":
                return 2;
            case "march":
            case "mar":
                return 3;
            case "april":
            case "apr":
                return 4;
            case "may":
                return 5;
            case "june":
            case "jun":
                return 6;
            case "july":
            case "jul":
                return 7;
            case "august":
            case "aug":
                return 8;
            case "september":
            case "sep":
            case "sept":
                return 9;
            case "october":
            case "oct":
                return 10;
            case "november":
            case "nov":
                return 11;
            case "december":
            case "dec":
                return 12;
            default:
                return 0;
        }
    }
}