package sumset.web.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

// 取引1件。金額は常に正の値で、収入か支出かはカテゴリが決める。
@Entity
@EntityListeners(AuditingEntityListener.class)
@Table(name = "transactions")
public class Transaction {

    // 主キー。番号はDBが振る（GENERATED ALWAYS AS IDENTITY）
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "transaction_id")
    private Long transactionId;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "category_id")
    private Long categoryId;

    @Column(name = "amount")
    private BigDecimal amount;

    @Column(name = "transaction_date")
    private LocalDate transactionDate;

    @Column(name = "description")
    private String description;

    // 支払手段。支出の時だけ入る。収入時はnull。
    @Column(name = "payment_method_id")
    private Long paymentMethodId;

    // 入金先の口座。収入の時だけ入る。支出の時はnull。
    @Column(name = "deposit_account_id")
    private Long depositAccountId;

    // お金が実際に動く日。
    @Column(name = "settlement_date")
    private LocalDate settlementDate;

    @Column(name = "is_settled")
    private boolean settled;

    @Column(name = "is_deleted")
    private boolean deleted;

    // 作成日時。登録の時に、Springが入れる。後から書き換えない。
    @CreatedDate
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    // 更新日時。登録・変更の時に、Springが入れる。
    @LastModifiedDate
    @Column (name = "updated_at")
    private Instant updatedAt;

    // JPAが、DBから読んだ行をオブジェクトにする時に使う。sumsetのコードからは読まない。
    protected Transaction() {
    }

    // 登録の時に使う。IDはDBが、作成日時と更新日時はspringが入れる。論理削除は初めはfalse。
    public Transaction(Long userId, Long categoryId, BigDecimal amount, LocalDate transactionDate, String description,
        Long paymentMethodId, Long depositAccountId, LocalDate settlementDate, boolean settled) {
        this.userId = userId;
        this.categoryId = categoryId;
        this.amount = amount;
        this.transactionDate = transactionDate;
        this.description = description;
        this.paymentMethodId = paymentMethodId;
        this.depositAccountId = depositAccountId;
        this.settlementDate = settlementDate;
        this.settled = settled;
    }

    // 取り消す（論理削除）。行は消さずに、フラグメンテだけ行う。更新日時は保存時にSpringが入れる。
    public void delete() {
        this.deleted = true;
    }
}
