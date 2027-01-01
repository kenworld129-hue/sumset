package sumset.web.controller;

import java.time.YearMonth;
import java.util.List;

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

import sumset.web.dto.BudgetForm;
import sumset.web.dto.BudgetGroup;
import sumset.web.dto.BudgetRow;
import sumset.web.dto.LoginUser;
import sumset.web.service.BudgetService;
import sumset.web.service.MissingAmountException;

@Controller
public class BudgetController {
    private final BudgetService budgetService;

    public BudgetController(BudgetService budgetService) {
        this.budgetService = budgetService;
    }

    // 予算入力のフォーム。ymがない時は、今月を出す。欄の初めの値は保存してある金額（予算の行がまだないカテゴリは0）。
    @GetMapping("/budgets")
    public String form(@RequestParam(name = "ym", required = false) YearMonth ym, Model model) {
        YearMonth month = (ym == null) ? YearMonth.now() : ym;
        List<BudgetGroup> groups = budgetService.findMonth(month);
        BudgetForm form = new BudgetForm();
        for (BudgetGroup group : groups) {
            for (BudgetRow row : group.rows()) {
                form.getAmounts().put(row.categoryId(), row.amount().toPlainString());
            }
        }
        model.addAttribute("month", month);
        model.addAttribute("groups", groups);
        model.addAttribute("form", form);
        return "budget_form";
    }

    // 予算の保存。入力に誤りがあれば何も保存せずに、同じ画面にエラーの文を出す。保存できたら、同じ月の入力フォームへリダイレクトする。
    @PostMapping("/budgets")
    public String save(@RequestParam("ym") YearMonth month, @Valid @ModelAttribute("form") BudgetForm form,
        BindingResult result, @SessionAttribute("loginUser") LoginUser loginUser, Model model,
        RedirectAttributes redirectAttributes) {
        int changed = 0;
        // 欄ごとの検査（@Validがすませている）に通った時だけ保存へ進む。
        if (!result.hasErrors()) {
            try {
                changed = budgetService.save(month, form.getAmounts(), loginUser.userId());
            } catch (MissingAmountException e) {
                // 金額の欄が届かなかったカテゴリに、エラーをつける。
                result.rejectValue("amounts[" + e.getCategoryId() + "]", "missingAmount", "金額を入れてください");
            }
        }
        if (result.hasErrors()) {
            // 同じ画面を返す。打った値はformに残っている。月と、カテゴリの並びは、もう一度入れる。
            model.addAttribute("month", month);
            model.addAttribute("groups", budgetService.findMonth(month));
            return "budget_form";
        }
        // 保存の後に1回だけ出す知らせ。
        redirectAttributes.addFlashAttribute("message", "保存しました（" + month + "・変更 " + changed + " 件）");
        return "redirect:/budgets?ym=" + month;
    }

    // 予算実績比較。ymが無いときは今月を出す。
    @GetMapping("/budgets/comparison")
    public String comparison(@RequestParam(name = "ym", required = false) YearMonth ym, Model model) {
        YearMonth month = (ym == null) ? YearMonth.now() : ym;
        model.addAttribute("month", month);
        model.addAttribute("comparison", budgetService.findComparison(month));
        return "budget_comparison";
    }
}
