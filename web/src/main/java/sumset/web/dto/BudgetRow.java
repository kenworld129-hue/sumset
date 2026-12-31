package sumset.web.dto;

import java.math.BigDecimal;

// 予算入力の画面の1行。カテゴリ1つと、その月の予算。予算の行がまだ無いカテゴリは、amountが0(SQLが0にして返す)。
// 項目の順番はBudgetRepositoryのSELECTの列の順番と同じにする。
public record BudgetRow(
    Long categoryId,
    String categoryName,
    boolean income,
    BigDecimal amount
) {
}
