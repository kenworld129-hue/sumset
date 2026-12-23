package sumset.web.service;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import sumset.web.dto.MonthlyTransactions;
import sumset.web.dto.TransactionChoices;
import sumset.web.dto.TransactionGroup;
import sumset.web.dto.TransactionRow;
import sumset.web.entity.Account;
import sumset.web.entity.Category;
import sumset.web.entity.PaymentMethod;
import sumset.web.repository.AccountRepository;
import sumset.web.repository.CategoryRepository;
import sumset.web.repository.PaymentMethodRepository;
import sumset.web.repository.TransactionRepository;

@Service
public class TransactionService {
    private final TransactionRepository transactionRepository;
    private final CategoryRepository categoryRepository;
    private final PaymentMethodRepository paymentMethodRepository;
    private final AccountRepository accountRepository;

    public TransactionService(TransactionRepository transactionRepository, CategoryRepository categoryRepository,
        PaymentMethodRepository paymentMethodRepository, AccountRepository accountRepository) {
        this.transactionRepository = transactionRepository;
        this.categoryRepository = categoryRepository;
        this.paymentMethodRepository = paymentMethodRepository;
        this.accountRepository = accountRepository;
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

    // 入力フォームの候補を返す。支出の時は支払方法、収入の時は入金先の口座を付ける。
    public TransactionChoices findChoices(boolean income) {
        List<String> categories = new ArrayList<>();
        for (Category category : categoryRepository.findByIncomeAndDeletedFalseOrderByCategoryId(income)) {
            categories.add(label(category.getCategoryId(), category.getCategoryName()));
        }
        List<String> methodsOrAccounts = new ArrayList<>();
        if (income) {
            for (Account account : accountRepository.findByDeletedFalseOrderByAccountId()) {
                methodsOrAccounts.add(label(account.getAccountId(), account.getAccountName()));
            }
        } else {
            for (PaymentMethod method : paymentMethodRepository.findByDeletedFalseOrderByPaymentMethodId()) {
                methodsOrAccounts.add(label(method.getPaymentMethodId(), method.getMethodName()));
            }
        }
        return new TransactionChoices(categories, methodsOrAccounts);
    }

    // 候補の文字（「2001 : 食費」の形）を作る。
    private String label(Long id, String name) {
        return id + " : " + name;
    }
}
