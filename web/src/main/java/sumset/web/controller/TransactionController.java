package sumset.web.controller;

import java.time.LocalDate;
import java.time.YearMonth;

import jakarta.validation.Valid;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import sumset.web.dto.LoginUser;
import sumset.web.dto.TransactionForm;
import sumset.web.service.TransactionService;
import sumset.web.service.UnknownChoiceException;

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

    // 収支の登録。入力に誤りがあれば、同じ画面にエラーの文を出す。登録できたら、同じ種類の入力フォームへリダイレクトする。
    @PostMapping("/transactions")
    public String register(@Valid @ModelAttribute("form") TransactionForm form, BindingResult result,
        @SessionAttribute("loginUser") LoginUser loginUser, Model model, RedirectAttributes redirectAttributes) {
        // 項目ごとの検査（@Validが済ませている）に通った時だけ、登録へ進む。
        if (!result.hasErrors()) {
            try {
                transactionService.register(form, loginUser.userId());
            } catch (UnknownChoiceException e) {
                // 候補にない文字が送られた欄に、エラーをつける。
                result.rejectValue(e.getField(), "unknownChoice", "候補から選んでください");
            }
        }
        if (result.hasErrors()) {
            // 同じ画面を返す。打った値はformに残っている。候補は、もう一度入れる。
            model.addAttribute("choices", transactionService.findChoices(form.isIncome()));
            return "transaction_form";
        }
        // 登録成功後1回だけ出すしらせ。
        redirectAttributes.addFlashAttribute("message",
            "登録しました（" + form.getTransactionDate() + "・" + form.getCategory() + "・" + form.getAmount() + " 円）");
        return form.isIncome() ? "redirect:/transactions/new?income=true" : "redirect:/transactions/new";
    }
}
