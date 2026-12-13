package sumset.bootcamp;

import java.math.BigDecimal;
import java.time.LocalDate;

// 取引1件（DBのtransactionsの1行に当たる。持つのはこのブートキャンプで使う5項目だけ）
public class Transaction {

    private final long id;
    private final LocalDate date;
    private final String categoryName;
    private final boolean income;
    private final BigDecimal amount;

    public Transaction(
        long id,
        LocalDate date,
        String categoryName,
        boolean income,
        BigDecimal amount
    ) {
        this.id = id;
        this.date = date;
        this.categoryName = categoryName;
        this.income = income;
        this.amount = amount;
    }

	public long getId() {
		return id;
	}

	public LocalDate getDate() {
		return date;
	}

	public String getCategoryName() {
		return categoryName;
	}

	public boolean isIncome() {
		return income;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	@Override
	public String toString() {
	    return "Transaction{id=" + id + ", date=" + date + ", categoryName=" + categoryName + ", income=" + income + ", amount=" + amount + "}";
	}
}
