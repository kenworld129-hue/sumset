package sumset.web.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

// 支払手段。どの口座から払うかと、決済の条件を持つ。
@Entity
@Table(name = "payment_methods")
public class PaymentMethod {

    // 主キー。
    @Id
    @Column(name = "payment_method_id")
    private Long paymentMethodId;

    @Column(name = "method_name")
    private String methodName;

    // 引き落とされる口座。
    @Column(name = "account_id")
    private Long accountId;

    // 決済の条件３つ。即時決済（現金など）の時は３つともnull。
    @Column(name = "closing_day")
    private Integer closingDay;

    @Column(name = "settlement_day")
    private Integer settlementDay;

    @Column(name = "settlement_month_offset")
    private Integer settlementMonthOffset;

    @Column(name = "is_deleted")
    private boolean deleted;

    @Column(name = "created_at")
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    public Long getPaymentMethodId() {
        return paymentMethodId;
    }

    public String getMethodName() {
        return methodName;
    }

    public Integer getClosingDay() {
        return closingDay;
    }

    public Integer getSettlementDay() {
        return settlementDay;
    }

    public Integer getSettlementMonthOffset() {
        return settlementMonthOffset;
    }
}
