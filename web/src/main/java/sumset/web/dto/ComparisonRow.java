package sumset.web.dto;

import java.math.BigDecimal;

// 予算実績比較の画面の1行。カテゴリ1つと、その月の予算と実績。
// 予算の行が無いカテゴリはbudgetが0、取引がないカテゴリはactualが0（どちらも、SQLが0にして返す）。
// 項目の順番はBudgetRepositoryのSELECTの列の順番と同じにする。
public record ComparisonRow(
    Long categoryId,
    String categoryName,
    boolean income,
    BigDecimal budget,
    BigDecimal actual
) {

    // 棒の右の端にあたる金額が、予算の何倍か。1.5倍なので、予算の棒はどの行でも左から3分の2のところで止まる。
    // 残りの3分の1は、実績が予算を追い越した時に伸びる分。
    private static final BigDecimal BAR_MAX_RATE = new BigDecimal("1.5");

    // 差額（予算 - 実績）。
    public BigDecimal difference() {
        return budget.subtract(actual);
    }

    // 支出が予算を超えているか（画面で差額の色を変える行）。収入は色を変えない。
    public boolean over() {
        return !income && difference().signum() < 0;
    }

    // 予算が入っているか（0より大きいか）。画面で棒を出す行。
    public boolean hasBudget() {
        return budget.signum() > 0;
    }

    // 棒の右の端に当たる金額（予算の1.5倍）。画面はこの金額を端から端までの長さにして、予算の棒と実績の棒を描く。
    // 実績がこの金額を超えたときは、実績の棒は右の端で止まる（ブラウザが止める）。
    public BigDecimal barMax() {
        return budget.multiply(BAR_MAX_RATE);
    }
}
