package sumset.web.dto;

import java.math.BigDecimal;
import java.util.List;

// 収入か支出のどちらか一方の予算と実績のまとまり。合計は、Serviceが足して入れる。
public record ComparisonGroup(
    boolean income,
    List<ComparisonRow> rows,
    BigDecimal budgetTotal,
    BigDecimal actualTotal
) {

    // 差額の合計（予算の合計 - 実績の合計）。行の差額を足した値と、同じになる。
    public BigDecimal difference() {
        return budgetTotal.subtract(actualTotal);
    }

    // 支出の合計が、予算の合計を超えているか。
    public boolean over() {
        return !income && difference().signum() < 0;
    }
}
