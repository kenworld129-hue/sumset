package sumset.web.service;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import sumset.web.dto.MonthlyTransactions;
import sumset.web.dto.TransactionGroup;
import sumset.web.dto.TransactionRow;
import sumset.web.repository.TransactionRepository;

@Service
public class TransactionService {
    private final TransactionRepository transactionRepository;

    public TransactionService(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    // 1ヶ月分の取引を収入と支出に分けて返す（登録した人では絞らない）
    public MonthlyTransactions findMonth(YearMonth month) {
        List<TransactionRow> rows = transactionRepository.findRows(month.atDay(1), month.plusMonths(1).atDay(1));
        TransactionGroup income = pick(rows, true);
        TransactionGroup expense = pick(rows, false);
        return new MonthlyTransactions(List.of(income, expense), income.total().subtract(expense.total()));
    }

    // 収入か支出の片方だけを抜き出して、合計をつける。
    private TransactionGroup pick(List<TransactionRow> rows, boolean income) {
        List<TransactionRow> picked = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (TransactionRow row : rows) {
            if (row.income() == income) {
                picked.add(row);
                total = total.add(row.amount());
            }
        }
        return new TransactionGroup(income, picked, total);
    }
}
