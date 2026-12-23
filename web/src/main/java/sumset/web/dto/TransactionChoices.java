package sumset.web.dto;

import java.util.List;

// 入力フォームの候補。収支どちらも「2001 : 食費」の形の並び。
// methodsOrAccountsは、支出の時は支払方法、収入の時は入金先の口座。
public record TransactionChoices(
List<String> categories,
List<String> methodsOrAccounts
){

}
