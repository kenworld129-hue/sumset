package sumset.web.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import sumset.web.dto.BudgetGroup;
import sumset.web.dto.BudgetRow;
import sumset.web.repository.BudgetRepository;

@Service
public class BudgetService {
    private final BudgetRepository budgetRepository;

    public BudgetService(BudgetRepository budgetRepository) {
        this.budgetRepository = budgetRepository;
    }

    // 1ヶ月分の予算を収入と支出に分けて返す。カテゴリは削除されていないもの全て（budgetsテーブルにまだ行がない予算は0で出す）。
    public List<BudgetGroup> findMonth(YearMonth month) {
        List<BudgetRow> rows = budgetRepository.findRows(month.atDay(1));
        return List.of(pick(rows, true), pick(rows, false));
    }

    // 収入か支出の片方だけを抜き出して合計をつける。
    private BudgetGroup pick(List<BudgetRow> rows, boolean income) {
        List<BudgetRow> picked = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (BudgetRow row : rows) {
            if (row.income() == income) {
                picked.add(row);
                total = total.add(row.amount());
            }
        }
        return new BudgetGroup(income, picked, total);
    }

    // 1ヶ月分の予算を保存する。amountsは、カテゴリのIDから、金額の欄の文字への対応。変わった行の数を返す。
    // 保存する相手は、画面に出ているカテゴリ。それ以外のIDは読まない。
    // 金額の欄が届いていないカテゴリが1つでもあれば、MissingAmountExceptionを投げる。
    @Transactional
    public int save(YearMonth month, Map<Long, String> amounts, Long userId) {
        LocalDate budgetMonth = month.atDay(1);
        List<BudgetRow> rows = budgetRepository.findRows(budgetMonth);
        // 先に全部のカテゴリの欄が届いているかを見る（途中のエラー停止で半端な更新にならないように）。
        for (BudgetRow row : rows) {
            if (amounts.get(row.categoryId()) == null) {
                throw new MissingAmountException(row.categoryId());
            }
        }
        int changed = 0;
        for (BudgetRow row : rows) {
            // 金額は、フォームでは文字。ここで数値に変える。
            BigDecimal amount = new BigDecimal(amounts.get(row.categoryId()));
            changed += budgetRepository.upsert(userId, row.categoryId(), budgetMonth, amount);
        }
        return changed;
    }
}
