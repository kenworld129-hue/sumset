package sumset.bootcamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;


// Java最小ブートキャンプ（その2）: 取引のリストから、収支の合計とカテゴリ別の合計を出し、IDで1件を探す
// 実行 : mvn clean compileの後、java -cp target/classes sumset.bootcamp.Bootcamp
public class Bootcamp {
    public static void main(String[] args) {
        report(sampleTransactions());
    }

    // seed(db/seed/dev_data.sql)の2026-10の取引のうち、削除済みを除いた7件
    static List<Transaction> sampleTransactions() {
        List<Transaction> list = new ArrayList<>();
        list.add(new Transaction(2, LocalDate.of(2026, 10, 3), "食費", false, new BigDecimal("1280")));
        list.add(new Transaction(3, LocalDate.of(2026, 10, 5), "日用品", false, new BigDecimal("3300")));
        list.add(new Transaction(5, LocalDate.of(2026, 10, 12), "通信費", false, new BigDecimal("4980")));
        list.add(new Transaction(6, LocalDate.of(2026, 10, 16), "交際費", false, new BigDecimal("6600")));
        list.add(new Transaction(7, LocalDate.of(2026, 10, 18), "臨時収入", true, new BigDecimal("3000")));
        list.add(new Transaction(8, LocalDate.of(2026, 10, 20), "食費", false, new BigDecimal("5400")));
        list.add(new Transaction(9, LocalDate.of(2026, 10, 23), "給与", true, new BigDecimal("250000")));
        return list;
    }

    // 件数・支出と収入の合計・カテゴリ別の合計・IDでの検索の結果を表示する
    static void report(List<Transaction> transactions) {
        System.out.println("件数: " + transactions.size());
        printTotals(transactions);

        Map<String, BigDecimal> totals = totalByCategory(transactions);
        for (Map.Entry<String, BigDecimal> entry : totals.entrySet()) {
            System.out.println(entry.getKey() + ": " + entry.getValue());
        }

        printFound(findById(transactions, 6));
        printFound(findById(transactions, 4));
    }


    // 取引を1件ずつ見て、収入と支出を振り分けて足す
    static void printTotals(List<Transaction> transactions) {
        BigDecimal expense = BigDecimal.ZERO;
        BigDecimal income = BigDecimal.ZERO;
        for (Transaction t : transactions) {
            if (t.isIncome()) {
                income = income.add(t.getAmount());
            } else {
                expense = expense.add(t.getAmount());
            }
        }
        System.out.println("支出の合計: " + expense);
        System.out.println("収入の合計: " + income);
    }

    // カテゴリ名→そのカテゴリの合計。
    static Map<String, BigDecimal> totalByCategory(List<Transaction> transactions) {
        Map<String, BigDecimal> totals = new LinkedHashMap<>();
        for (Transaction t : transactions) {
            BigDecimal current = totals.getOrDefault(t.getCategoryName(), BigDecimal.ZERO);
            totals.put(t.getCategoryName(), current.add(t.getAmount()));
        }
        return totals;
    }

    // 見つからないことがあるので、TransactionでなくOptional<Transaction>を返す
    static Optional<Transaction> findById(List<Transaction> transactions, long id) {
        for (Transaction t : transactions) {
            if (t.getId() == id) {
                return Optional.of(t);
            }
        }
        return Optional.empty();
    }

    static void printFound(Optional<Transaction> found) {
        if (found.isPresent()) {
            System.out.println("見つかった: " + found.get());
        } else {
            System.out.println("見つからない");
        }
    }

}
