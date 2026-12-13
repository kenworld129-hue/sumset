package sumset.bootcamp;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Java最小ブートキャンプ（その3）: 開発DBから1ヶ月分の取引を読み、Bootcampと同じ集計を出す
// 実行: 環境変数DB_URL・DB_USER・DB_PASSWORDを入れてから
//       mvn clean compile exec:java -Dexec.mainClass=sumset.bootcamp.JdbcBootcamp
public class JdbcBootcamp {
    private static final String SQL = """
            SELECT t.transaction_id, t.transaction_date, c.category_name, c.is_income, t.amount
            FROM transactions t
            JOIN categories c ON c.category_id = t.category_id
            WHERE t.transaction_date >= ? AND t.transaction_date < ?
              AND t.is_deleted = false
            ORDER BY t.transaction_date, t.transaction_id
            """;

    public static void main(String[] args) throws SQLException {
        String url = System.getenv("DB_URL");
        String user = System.getenv("DB_USER");
        String password = System.getenv("DB_PASSWORD");
        if (url == null || user == null || password == null) {
            System.err.println("環境変数 DB_URL・DB_USER・DB_PASSWORD を設定してください");
            System.exit(1);
        }

        List<Transaction> transactions = loadMonth(url, user, password, LocalDate.of(2026, 10, 1));
        Bootcamp.report(transactions);
    }

    // firstDayの月の取引（削除済みを除く）を、日付とIDの順で読む
    static List<Transaction> loadMonth(String url, String user, String password, LocalDate firstDay) throws SQLException {
        List<Transaction> list = new ArrayList<>();
        try (Connection connection = DriverManager.getConnection(url, user, password);
             PreparedStatement statement = connection.prepareStatement(SQL)) {
            statement.setObject(1, firstDay);
            statement.setObject(2, firstDay.plusMonths(1));
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    list.add(new Transaction(
                            rs.getLong("transaction_id"),
                            rs.getObject("transaction_date", LocalDate.class),
                            rs.getString("category_name"),
                            rs.getBoolean("is_income"),
                            rs.getBigDecimal("amount")));
                }
            }
        }
        return list;
    }
}
