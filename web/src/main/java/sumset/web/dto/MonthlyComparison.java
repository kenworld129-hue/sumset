package sumset.web.dto;

import java.math.BigDecimal;
import java.util.List;

// 1ヶ月分の予算と実績。groupsは、収入→支出の順。
// 差し引きは、収入の合計 - 支出の合計（予算の差し引きと、実績の差引）。Serviceが引いて入れる。
public record MonthlyComparison(
    List<ComparisonGroup> groups,
    BigDecimal budgetBalance,
    BigDecimal actualBalance
) {

    // 差引の差額（予算の差引 - 実績の差引）。収入の差額 - 支出の差額と、同じになる。
    public BigDecimal difference() {
        return budgetBalance.subtract(actualBalance);
    }
}
