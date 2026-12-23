package sumset.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

// 収支の入力フォームの入れ物。フォームの欄の1つ1つに、項目が1つずつ対応する（並びも、画面の欄と同じ）。
// categoryとmethodOrAccountは候補の文字（「2001 : 食費」の形）のまま持つ。
public class TransactionForm {
    private boolean income;
    private String category;
    private LocalDate transactionDate;
    private BigDecimal amount;
    private String methodOrAccount;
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

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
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
