package sumset.web.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

// 決済日の計算のテスト。1行が1ケース。
class SettlementDateCalculatorTest {

    // 列は「取引日・締め日・支払日・月のずれ・期待する決済日の順」。
    @ParameterizedTest
    @CsvSource({
        // 15日締め・翌月10日払い（締め日ちょうど／締め日の翌日/年跨ぎ）
        "2026-10-15, 15, 10, 1, 2026-11-10",
        "2026-10-16, 15, 10, 1, 2026-12-10",
        "2026-12-16, 15, 10, 1, 2027-02-10",
        // 月末締め・翌月27日払い（締め日の31が、その月に無い）
        "2027-02-28, 31, 27, 1, 2027-03-27",
        "2027-04-30, 31, 27, 1, 2027-05-27",
        // 月末締め・翌月31日払い（支払日の31が支払月に無い。3行目は閏年）
        "2027-01-20, 31, 31, 1, 2027-02-28",
        "2027-03-31, 31, 31, 1, 2027-04-30",
        "2028-01-20, 31, 31, 1, 2028-02-29",
        // 15日締め・翌々月10日払い（月のずれが2）
        "2026-10-15, 15, 10, 2, 2026-12-10"
    })
    void calculate(LocalDate transactionDate, int closingDay, int settlementDay, int settlementMonthOffset,
        LocalDate expected) {
        LocalDate actual = SettlementDateCalculator.calculate(transactionDate, closingDay, settlementDay,
            settlementMonthOffset);
        assertEquals(expected, actual);
    }
}
