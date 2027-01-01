package sumset.web.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;

import sumset.web.dto.BudgetRow;
import sumset.web.dto.ComparisonRow;
import sumset.web.entity.Budget;

public interface BudgetRepository extends JpaRepository<Budget, Long> {

    // 削除されていないカテゴリの全部に、その月の予算をつけて返す。予算の行がまだないカテゴリは、金額を0にして返す。ID順。
    // 月の条件はONに書く（WHEREに書くと、予算の行がないカテゴリが消える）。
    // 列はBudgetRowの項目と同じ順番で並べる。
    @NativeQuery("""
            SELECT c.category_id, c.category_name, c.is_income, COALESCE(b.amount, 0)
            FROM categories c
            LEFT JOIN budgets b ON b.category_id = c.category_id AND b.budget_month = :month
            WHERE c.is_deleted = false
            ORDER BY c.category_id
            """)
    List<BudgetRow> findRows(LocalDate month);

    // 予算を1件登録or上書きする（カテゴリ×月で1件）。
    // 金額が今と同じ時は何も変えない。
    // 戻り値は、変わった行の数（更新ありで1、なしで0）。
    // 日時はSQLが入れる（JPAのエンティティを通らないので、監査は働かない）。
    @Modifying
    @NativeQuery("""
            INSERT INTO budgets (user_id, category_id, budget_month, amount, created_at, updated_at)
            VALUES (:userId, :categoryId, :month, :amount, now(), now())
            ON CONFLICT (category_id, budget_month) DO UPDATE
                SET amount = EXCLUDED.amount, user_id = EXCLUDED.user_id, updated_at = now()
                WHERE budgets.amount <> EXCLUDED.amount
            """)
    int upsert(Long userId, Long categoryId, LocalDate month, BigDecimal amount);

    // カテゴリごとにその月の予算と実績を並べて返す。fromはその月の1日（予算の月と同じ値）、toは翌月の1日。ID順。
    // 実績は取引日が基準で考える。未決済の支出も計上する。
    // 予算の行がないカテゴリは予算を0に、実績がないカテゴリは実績を0にして返す。
    // 対象は、「削除されていないもの」と「現時点で削除されていてもその月に予算（0より大きい）か、実績があるもの」。
    // 暫定処理（2027-01-01）: 実績はtransactionsテーブルを直接集計している。マートテーブルができたら、actualsの箇所をそのテーブルに差し替える予定（ADR-003）。
    @NativeQuery("""
            WITH actuals AS (
                SELECT t.category_id, SUM(t.amount) AS total
                FROM transactions t
                WHERE t.transaction_date >= :from AND t.transaction_date < :to
                  AND t.is_deleted = false
                GROUP BY t.category_id
            )
            SELECT c.category_id, c.category_name, c.is_income, COALESCE(b.amount, 0), COALESCE(a.total, 0)
            FROM categories c
            LEFT JOIN budgets b ON b.category_id = c.category_id AND b.budget_month = :from
            LEFT JOIN actuals a ON a.category_id = c.category_id
            WHERE c.is_deleted = false OR b.amount > 0 OR a.total IS NOT NULL
            ORDER BY c.category_id
            """)
    List<ComparisonRow> findComparisonRows(LocalDate from, LocalDate to);
}
