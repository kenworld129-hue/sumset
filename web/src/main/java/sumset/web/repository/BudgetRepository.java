package sumset.web.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;

import sumset.web.dto.BudgetRow;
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
}
