package sumset.web.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

// 収支の入力フォームの入れ物。フォームの欄の1つ1つに、項目が1つずつ対応する（並びも、画面の欄と同じ）。
// categoryとmethodOrAccountは候補の文字（「2001 : 食費」の形）のまま持つ。
// amountは打たれた文字のまま受けて、pattern検査の後に数値に変える。
public class TransactionForm {
    private boolean income;

    @NotBlank(message = "カテゴリを選んでください")
    private String category;

    @NotNull(message = "日付を入れてください")
    private LocalDate transactionDate;

    @NotNull(message = "金額を入れてください")
    @Pattern(regexp = "[1-9][0-9]{0,11}", message = "金額は、1 以上の整数を、半角の数字で入れてください（12 桁まで）")
    private String amount;

    @NotBlank(message = "支払方法か入金先口座を選んでください")
    private String methodOrAccount;

    @NotNull(message = "メモの欄が届いていません")
    private String description;

    public boolean isIncome() {
        return income;
    }

    public void setIncome(boolean income) {
        this.income = income;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public LocalDate getTransactionDate() {
        return transactionDate;
    }

    public void setTransactionDate(LocalDate transactionDate) {
        this.transactionDate = transactionDate;
    }

    public String getAmount() {
        return amount;
    }

    public void setAmount(String amount) {
        this.amount = amount;
    }

    public String getMethodOrAccount() {
        return methodOrAccount;
    }

    public void setMethodOrAccount(String methodOrAccount) {
        this.methodOrAccount = methodOrAccount;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
