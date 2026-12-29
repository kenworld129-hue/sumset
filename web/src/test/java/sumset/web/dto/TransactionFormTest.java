package sumset.web.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import jakarta.validation.Validation;
import jakarta.validation.Validator;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class TransactionFormTest {

    private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

    // 通すもの。
    @ParameterizedTest
    @ValueSource(strings = { "1", "1200", "999999999999" })
    void acceptsAmount(String amount) {
        assertEquals(0, countAmountErrors(amount));
    }

    // 通さないもの。
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = { "１２００", "1e3", "0", "-5", "+5", "12.5", "1,200", " 1200", "1200 ", "0123", "1000000000000",
        "abc", "", " " })
    void rejectsAmount(String amount) {
        assertEquals(1, countAmountErrors(amount));
    }

    // 金額の欄だけに検査をかけて、エラーの数を返す。
    private int countAmountErrors(String amount) {
        TransactionForm form = new TransactionForm();
        form.setAmount(amount);
        return VALIDATOR.validateProperty(form, "amount").size();
    }

}
