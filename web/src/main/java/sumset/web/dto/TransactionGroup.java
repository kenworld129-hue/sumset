package sumset.web.dto;

import java.math.BigDecimal;
import java.util.List;

// 収入か支出のどちらか一方のまとまり
public record TransactionGroup(
boolean income,
List<TransactionRow> rows,
BigDecimal total
) {

}
