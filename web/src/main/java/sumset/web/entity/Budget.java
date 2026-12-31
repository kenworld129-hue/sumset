package sumset.web.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

// 予算1件。カテゴリ×月で1件（世帯で1つ）。取り消しは金額0で表し、行は消さない。
// 読み書きは、BudgetRepositoryのSQLで行う。このクラスは起動時の表の定義との照合と、リポジトリの型のために存在する。
@Entity
@Table(name = "budgets")
public class Budget {

    // 主キー。番号はDBが振る（GENERATED ALWAYS AS IDENTITY）
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "budget_id")
    private Long budgetId;

    // 登録者（最後に金額を変えた人）
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "category_id")
    private Long categoryId;

    // 対象の月。その月の1日で表す。
    @Column(name = "budget_month")
    private LocalDate budgetMonth;

    @Column(name = "amount")
    private BigDecimal amount;

    @Column(name = "created_at")
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    // JPAが使う。sumsetのコードからは、このクラスのオブジェクトを作らない。
    protected Budget() {
    }
}
