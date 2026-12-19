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

// 取引1件。金額は常に正の値で、収入か支出かはカテゴリが決める。
@Entity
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

    @Column(name = "created_at")
    private Instant createdAt;

    @Column (name = "updated_at")
    private Instant updatedAt;
}
