package sumset.web.dto;

import java.math.BigDecimal;
import java.util.List;

// 収入か支出のどちらか一方の、予算のまとまり。totalは、その予算の合計。
public record BudgetGroup(
    boolean income,
    List<BudgetRow> rows,
    BigDecimal total
) {
}
