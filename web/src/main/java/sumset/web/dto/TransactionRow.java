package sumset.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

//　一覧の1行。画面に出す名前も持つ。
// 項目の順番はTransactionRepositoryのSELECTの列の順番と同じにする。
public record TransactionRow(
Long transactionId,
LocalDate transactionDate,
Long categoryId,
String categoryName,
boolean income,
BigDecimal amount,
String methodOrAccount,
String description
){

}
