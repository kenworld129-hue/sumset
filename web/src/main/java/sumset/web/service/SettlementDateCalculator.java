package sumset.web.service;

import java.time.LocalDate;
import java.time.YearMonth;

// カードの決済日の計算。即時決済と収入はここを通らない。
public class SettlementDateCalculator {

    //staticメソッドのみのクラスのため、インスタンス化不可。
    private SettlementDateCalculator() {

    }

    // 取引日と、支払手段の決済条件の3つから、決済日を返す。
    public static LocalDate calculate(LocalDate transactionDate, int closingDay, int settlementDay,
        int settlementMonthOffset) {
        // 締め月。取引日の「日」が締め日を超えていれば、翌月の締めに回る。
        // 締め日がその月に無い時（31日締めの2月など）は、超えることがないので、月末締めになる。
        YearMonth closingMonth = YearMonth.from(transactionDate);
        if (transactionDate.getDayOfMonth() > closingDay) {
            closingMonth = closingMonth.plusMonths(1);
        }
        // 支払月。締め月に月のずれを足す。
        YearMonth settlementMonth = closingMonth.plusMonths(settlementMonthOffset);

        // 決済日。支払日がその月に無いときは末日に丸める。
        int day = Math.min(settlementDay, settlementMonth.lengthOfMonth());
        return settlementMonth.atDay(day);
    }
}
