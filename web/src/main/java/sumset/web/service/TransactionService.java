package sumset.web.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import sumset.web.dto.MonthlyTransactions;
import sumset.web.dto.TransactionChoices;
import sumset.web.dto.TransactionForm;
import sumset.web.dto.TransactionGroup;
import sumset.web.dto.TransactionRow;
import sumset.web.entity.Account;
import sumset.web.entity.Category;
import sumset.web.entity.PaymentMethod;
import sumset.web.entity.Transaction;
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

    // 収支を1件登録する。
    // カテゴリ・支払方法・入金先口座が候補に無い時は、UnknownChoiceExceptionを投げる（何も保存しない）。
    @Transactional
    public void register(TransactionForm form, Long userId) {
        Category category = findCategory(form.getCategory(), form.isIncome());
        LocalDate transactionDate = form.getTransactionDate();

        // 収入と、即時決済の支出は、決済日が取引日で、決済済みにする。
        Long paymentMethodId = null;
        Long depositAccountId = null;
        LocalDate settlementDate = transactionDate;
        boolean settled = true;
        if (form.isIncome()) {
            depositAccountId = findAccount(form.getMethodOrAccount()).getAccountId();
        } else {
            PaymentMethod method = findPaymentMethod(form.getMethodOrAccount());
            paymentMethodId = method.getPaymentMethodId();
            // カード（決済条件を持つ支払方法）は、決済日を計算して、未決済にする。
            if (method.getClosingDay() != null) {
                settlementDate = SettlementDateCalculator.calculate(transactionDate, method.getClosingDay(),
                    method.getSettlementDay(), method.getSettlementMonthOffset());
                settled = false;
            }
        }

        // 金額は、入力フォームでは文字（半角の数字だけ）。ここで数に変える。
        Transaction transaction = new Transaction(userId, category.getCategoryId(), new BigDecimal(form.getAmount()),
            transactionDate, form.getDescription(), paymentMethodId, depositAccountId, settlementDate, settled);
        transactionRepository.save(transaction);
    }

    // 取り消し前の確認ダイアログ用
    // 月の一覧の中から、IDの合う行を探す。なければnull。
    public TransactionRow findRowInMonth(MonthlyTransactions monthly, Long transactionId) {
        for (TransactionGroup group : monthly.groups()) {
            for (TransactionRow row : group.rows()) {
                if (row.transactionId().equals(transactionId)) {
                    return row;
                }
            }
        }
        return null;
    }

    // 取引を1件取り消す（論理削除）。取り消した取引の行を返す（知らせと、戻り先の月に使う）。
    @Transactional
    public TransactionRow delete(Long transactionId) {
        Transaction transaction = transactionRepository.findById(transactionId)
            .orElseThrow(() -> new TransactionNotFoundException(transactionId));
        transaction.delete();
        return transactionRepository.findRow(transactionId).orElseThrow();
    }

    // 候補の文字から、カテゴリを探す。探す相手は、findChoicesの候補と同じ（収入か支出の片方・削除されていないもの）
    private Category findCategory(String choice, boolean income) {
        for (Category category : categoryRepository.findByIncomeAndDeletedFalseOrderByCategoryId(income)) {
            if (label(category.getCategoryId(), category.getCategoryName()).equals(choice)) {
                return category;
            }
        }
        throw new UnknownChoiceException("category");
    }

    // 候補の文字から、支払方法を探す。
    private PaymentMethod findPaymentMethod(String choice) {
        for (PaymentMethod method : paymentMethodRepository.findByDeletedFalseOrderByPaymentMethodId()) {
            if (label(method.getPaymentMethodId(), method.getMethodName()).equals(choice)) {
                return method;
            }
        }
        throw new UnknownChoiceException("methodOrAccount");
    }

    // 候補の文字から、入金先の口座を探す。
    private Account findAccount(String choice) {
        for (Account account : accountRepository.findByDeletedFalseOrderByAccountId()) {
            if (label(account.getAccountId(), account.getAccountName()).equals(choice)) {
                return account;
            }
        }
        throw new UnknownChoiceException("methodOrAccount");
    }
}
