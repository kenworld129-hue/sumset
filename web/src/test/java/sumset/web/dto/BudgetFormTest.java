package sumset.web.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import jakarta.validation.Validation;
import jakarta.validation.Validator;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class BudgetFormTest {

    private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

    // 通すもの。0も通す（予算が無いカテゴリは、0で表す）。
    @ParameterizedTest
    @ValueSource(strings = { "0", "1", "1200", "999999999999" })
    void acceptsAmount(String amount) {
        assertEquals(0, countAmountErrors(amount));
    }

    // 通さないもの。空欄も通さない。
    @ParameterizedTest
    @ValueSource(strings = { "", "１２００", "1e3", "-5", "+5", "12.5", "1,200", " 1200", "1200 ", "0123", "00", "1000000000000",
        "abc", " " })
    void rejectsAmount(String amount) {
        assertEquals(1, countAmountErrors(amount));
    }

    // 金額を1つだけ入れたフォームに検査をかけて、エラーの数を返す。
    private int countAmountErrors(String amount) {
        BudgetForm form = new BudgetForm();
        form.getAmounts().put(2001L, amount);
        return VALIDATOR.validate(form).size();
    }
}
