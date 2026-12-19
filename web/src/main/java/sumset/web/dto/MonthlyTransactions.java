package sumset.web.dto;

import java.math.BigDecimal;
import java.util.List;

// 1ヶ月分の一覧。groupsは、収入→支出の順。
public record MonthlyTransactions(
List<TransactionGroup> groups,
BigDecimal balance
) {

}
