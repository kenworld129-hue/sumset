package sumset.web.controller;

import java.time.LocalDate;
import java.time.YearMonth;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import sumset.web.dto.TransactionForm;
import sumset.web.service.TransactionService;

@Controller
public class TransactionController {
    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    // 収支の一覧。ymがない時は、今月を出す。
    @GetMapping("/transactions")
    public String list(@RequestParam(name = "ym", required = false) YearMonth ym, Model model) {
        YearMonth month = (ym == null) ? YearMonth.now() : ym;
        model.addAttribute("month", month);
        model.addAttribute("monthly", transactionService.findMonth(month));
        return "transactions";
    }

    // 収支の入力フォーム。incomeがない時は、支出のフォームを出す。
    @GetMapping("/transactions/new")
    public String newForm(@RequestParam(name = "income", defaultValue = "false") boolean income, Model model) {
        TransactionForm form = new TransactionForm();
        form.setIncome(income);
        form.setTransactionDate(LocalDate.now());
        model.addAttribute("form", form);
        model.addAttribute("choices", transactionService.findChoices(income));
        return "transaction_form";
    }
}
