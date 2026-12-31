package sumset.web.dto;

import java.util.LinkedHashMap;
import java.util.Map;

import jakarta.validation.constraints.Pattern;

// 予算入力のフォームのクラス。キーはカテゴリのID、値は、そのカテゴリの金額の欄に打たれた文字。
// 金額は打たれた文字のまま受けて、形の検査の後に数に変える。0は通す。空欄は通さない。（予算が無いカテゴリには、0を入れる）。
public class BudgetForm {
    private Map<Long, @Pattern(regexp = "0|[1-9][0-9]{0,11}", message = "金額は、0 以上の整数を、半角の数字で入れてください（12 桁まで）") String> amounts = new LinkedHashMap<>();

    public Map<Long, String> getAmounts() {
        return amounts;
    }

    public void setAmounts(Map<Long, String> amounts) {
        this.amounts = amounts;
    }
}
