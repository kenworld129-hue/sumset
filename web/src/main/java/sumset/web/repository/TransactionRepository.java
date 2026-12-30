package sumset.web.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.NativeQuery;

import sumset.web.dto.TransactionRow;
import sumset.web.entity.Transaction;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    // from以上to未満の取引を名称をつけた行で返す。取り消したデータは除く。日付の降順、同じ日はID降順。
    // 列はTransactionRowの項目と同じ順番で並べる。（列の名前は見ず、左から順に入る）
    @NativeQuery("""
            SELECT t.transaction_id, t.transaction_date, c.category_id, c.category_name, c.is_income,
                   t.amount, COALESCE(p.method_name, a.account_name), t.description
            FROM transactions t
            JOIN categories c ON c.category_id = t.category_id
            LEFT JOIN payment_methods p ON p.payment_method_id = t.payment_method_id
            LEFT JOIN accounts a ON a.account_id = t.deposit_account_id
            WHERE t.transaction_date >= :from AND t.transaction_date < :to
              AND t.is_deleted = false
            ORDER BY t.transaction_date DESC, t.transaction_id DESC
            """)
    List<TransactionRow> findRows(LocalDate from, LocalDate to);

    // 取り消した後の知らせに使う。
    // IDで1件を、名称をつけた行で返す。取り消したデータも返す。
    @NativeQuery("""
            SELECT t.transaction_id, t.transaction_date, c.category_id, c.category_name, c.is_income,
                   t.amount, COALESCE(p.method_name, a.account_name), t.description
            FROM transactions t
            JOIN categories c ON c.category_id = t.category_id
            LEFT JOIN payment_methods p ON p.payment_method_id = t.payment_method_id
            LEFT JOIN accounts a ON a.account_id = t.deposit_account_id
            WHERE t.transaction_id = :transactionId
            """)
    Optional<TransactionRow> findRow(Long transactionId);
}
