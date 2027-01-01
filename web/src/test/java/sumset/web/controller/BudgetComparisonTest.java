package sumset.web.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.context.WebApplicationContext;

import sumset.web.dto.ComparisonGroup;
import sumset.web.dto.ComparisonRow;
import sumset.web.dto.LoginUser;
import sumset.web.dto.MonthlyComparison;
import sumset.web.dto.MonthlyTransactions;

// 予算実績比較を、入口（GET /budgets/comparison）から通しで確認する。
// テスト用のカテゴリ・予算・取引をSQLでいれてから、MockMvcで開いて、Modelに入った行を見る。
// 月は、他のデータと被らない、先の月（2100年5月・6月）を使う。
@SpringBootTest
@Transactional
class BudgetComparisonTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JdbcTemplate jdbc;

    private MockMvc mvc;

    // テスト用の利用者ID
    private static final Long USER_ID = 990000L;

    // 2100年5月の予算は5件（支出40000・予算を超える支出1000・削除済みのカテゴリ2000・削除済みのカテゴリ0・収入250000）。
    // 990001の5月の実績は、1200 + 3400 = 4600（取り消し済みの800・4月の600・6月の700は入らない）。
    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
        jdbc.update("""
            INSERT INTO users (user_id, username, password_hash) OVERRIDING SYSTEM VALUE VALUES
                (990000, 'comparison-test', 'x')
            """);
        jdbc.update("""
            INSERT INTO categories (category_id, category_name, is_income, is_deleted) VALUES
                (990001, 'テストの支出', false, false),
                (990002, 'テストの収入', true, false),
                (990003, '消したが実績のあるカテゴリ', false, true),
                (990004, '予算を超える支出', false, false),
                (990005, '何もない支出', false, false),
                (990006, '消して何もないカテゴリ', false, true),
                (990007, '消したが予算のあるカテゴリ', false, true),
                (990008, '消して予算が0のカテゴリ', false, true)
            """);
        jdbc.update("""
            INSERT INTO accounts (account_id, account_name, account_type, is_deleted) VALUES
                (990011, 'テストの口座', 'BANK', false)
            """);
        jdbc.update("""
            INSERT INTO payment_methods (payment_method_id, method_name, account_id,
                                         closing_day, settlement_day, settlement_month_offset, is_deleted) VALUES
                (990021, 'テストの現金', 990011, NULL, NULL, NULL, false),
                (990022, 'テストのカード', 990011, 15, 10, 1, false)
            """);
        jdbc.update("""
            INSERT INTO budgets (user_id, category_id, budget_month, amount) VALUES
                (990000, 990001, '2100-05-01', 40000),
                (990000, 990002, '2100-05-01', 250000),
                (990000, 990004, '2100-05-01', 1000),
                (990000, 990007, '2100-05-01', 2000),
                (990000, 990008, '2100-05-01', 0)
            """);
        jdbc.update("""
            INSERT INTO transactions (transaction_id, user_id, category_id, amount, transaction_date, description,
                                      payment_method_id, deposit_account_id, settlement_date, is_settled, is_deleted)
            OVERRIDING SYSTEM VALUE VALUES
                (990041, 990000, 990001, 1200, '2100-05-01', '月の初めの日', 990021, NULL, '2100-05-01', true, false),
                (990042, 990000, 990001, 3400, '2100-05-31', '月の終わりの日。カードで未決済', 990022, NULL, '2100-07-10', false, false),
                (990043, 990000, 990001, 800, '2100-05-10', '取り消し済み', 990021, NULL, '2100-05-10', true, true),
                (990044, 990000, 990001, 600, '2100-04-30', '前の月', 990021, NULL, '2100-04-30', true, false),
                (990045, 990000, 990001, 700, '2100-06-01', '次の月', 990021, NULL, '2100-06-01', true, false),
                (990046, 990000, 990004, 1500, '2100-05-20', '予算を超える', 990021, NULL, '2100-05-20', true, false),
                (990047, 990000, 990003, 500, '2100-05-15', '削除済みカテゴリの実績', 990021, NULL, '2100-05-15', true, false),
                (990048, 990000, 990002, 253000, '2100-05-25', '収入', NULL, 990011, '2100-05-25', true, false)
            """);
    }

    // 画面を開く: 収入・支出の順に、カテゴリごとの予算・実績・差額が並ぶ。合計と差引（収入 - 支出）も出る。
    // 実績は、取引日がその月の取引の合計（未決済のカードも入る。取り消し済み・前の月・次の月は入らない）。
    @Test
    void comparison() throws Exception {
        MonthlyComparison comparison = open("2100-05");
        ComparisonGroup income = comparison.groups().get(0);
        ComparisonGroup expense = comparison.groups().get(1);
        assertEquals(true, income.income());
        assertEquals(false, expense.income());
        ComparisonRow row = find(expense, 990001L);
        assertEquals(new BigDecimal("40000"), row.budget());
        assertEquals(new BigDecimal("4600"), row.actual());
        assertEquals(new BigDecimal("35400"), row.difference());
        assertFalse(row.over());
        assertEquals(new BigDecimal("43000"), expense.budgetTotal());
        assertEquals(new BigDecimal("6600"), expense.actualTotal());
        assertEquals(new BigDecimal("36400"), expense.difference());
        assertEquals(new BigDecimal("250000"), income.budgetTotal());
        assertEquals(new BigDecimal("253000"), income.actualTotal());
        assertEquals(new BigDecimal("207000"), comparison.budgetBalance());
        assertEquals(new BigDecimal("246400"), comparison.actualBalance());
        assertEquals(new BigDecimal("-39400"), comparison.difference());
    }

    // 実績の合計と差引は収支一覧の合計と差引と同じ（同じ月を、2つの画面で開いて比べる）。
    @Test
    void actualMatchesTransactionList() throws Exception {
        MonthlyComparison comparison = open("2100-05");
        MonthlyTransactions monthly = (MonthlyTransactions) mvc.perform(get("/transactions")
                .sessionAttr("loginUser", new LoginUser(USER_ID, "comparison-test"))
                .param("ym", "2100-05"))
            .andExpect(status().isOk())
            .andReturn().getModelAndView().getModel().get("monthly");
        assertEquals(monthly.groups().get(0).total(), comparison.groups().get(0).actualTotal());
        assertEquals(monthly.groups().get(1).total(), comparison.groups().get(1).actualTotal());
        assertEquals(monthly.balance(), comparison.actualBalance());
    }

    // 予算の行がないカテゴリは予算が0、取引がないカテゴリは実績が0。
    // 削除済みのカテゴリは、その月に予算（0より大きい）か実績があれば出る。どちらもなければ、出ない。
    @Test
    void rowsWithoutBudgetOrActual() throws Exception {
        ComparisonGroup expense = open("2100-05").groups().get(1);
        ComparisonRow deleted = find(expense, 990003L);
        assertEquals(BigDecimal.ZERO, deleted.budget());
        assertEquals(new BigDecimal("500"), deleted.actual());
        assertEquals(new BigDecimal("-500"), deleted.difference());
        ComparisonRow nothing = find(expense, 990005L);
        assertEquals(BigDecimal.ZERO, nothing.budget());
        assertEquals(BigDecimal.ZERO, nothing.actual());
        assertEquals(BigDecimal.ZERO, nothing.difference());
        assertEquals(new BigDecimal("2000"), find(expense, 990007L).budget());
        assertNull(find(expense, 990006L));
        assertNull(find(expense, 990008L));
    }

    // 予算を超えた支出は、差額の色を変える（over）。収入は、予算より多くても変えない。
    @Test
    void over() throws Exception {
        List<ComparisonGroup> groups = open("2100-05").groups();
        ComparisonRow expenseRow = find(groups.get(1), 990004L);
        assertEquals(new BigDecimal("-500"), expenseRow.difference());
        assertTrue(expenseRow.over());
        assertTrue(find(groups.get(1), 990003L).over());
        assertFalse(find(groups.get(1), 990005L).over());
        ComparisonRow incomeRow = find(groups.get(0), 990002L);
        assertEquals(new BigDecimal("-3000"), incomeRow.difference());
        assertFalse(incomeRow.over());
        assertFalse(groups.get(0).over());
        assertFalse(groups.get(1).over());
        // 6月は予算が0で実績が700なので、支出の合計も予算を超える。
        assertTrue(open("2100-06").groups().get(1).over());
    }

    // 棒は予算が0より大きい行にだけ、2本ずつ出す（上が予算・下が実績）。5月は4行（990001・990002・990004・990007）で8本。
    // 棒の右の端に当たる金額（barMax）は、予算の1.5倍。予算の棒は、どの行でも同じ長さになる。
    // 画面（HTML）には、max=右の端の金額・value=予算か実績、の順で入っている。実績が予算を超えた行はvalueが予算より大きい。
    @Test
    void bar() throws Exception {
        ComparisonGroup expense = open("2100-05").groups().get(1);
        assertTrue(find(expense, 990001L).hasBudget());
        assertFalse(find(expense, 990003L).hasBudget());
        assertFalse(find(expense, 990005L).hasBudget());
        assertEquals(new BigDecimal("60000.0"), find(expense, 990001L).barMax());
        assertEquals(new BigDecimal("1500.0"), find(expense, 990004L).barMax());
        String html = html("2100-05");
        assertEquals(8, StringUtils.countOccurrencesOf(html, "<progress"));
        assertTrue(html.matches("(?s).*990001 : テストの支出.*?max=\"60000.0\" value=\"40000\".*?max=\"60000.0\" value=\"4600\".*"));
        assertTrue(html.matches("(?s).*990004 : 予算を超える支出.*?max=\"1500.0\" value=\"1000\".*?max=\"1500.0\" value=\"1500\".*"));
    }

    // 別の月（6月）: 取引日が6月のものだけが入る。予算は0。その月に予算も実績もない、削除済みのカテゴリは出ない。
    @Test
    void otherMonth() throws Exception {
        ComparisonGroup expense = open("2100-06").groups().get(1);
        ComparisonRow row = find(expense, 990001L);
        assertEquals(BigDecimal.ZERO, row.budget());
        assertEquals(new BigDecimal("700"), row.actual());
        assertNull(find(expense, 990003L));
        assertNull(find(expense, 990007L));
    }

    // 画面（HTML）に、行・合計・差引が予算・実績・差額の順で出ている。金額はカンマ区切り。予算を超えた行にはoverの印がつく。
    // 正規表現の(?s)は「.が改行にも合う」、.*?は「一番短く合うところまで」。名前の後ろに、3つの数字がこの順で出てくることを見ている。
    @Test
    void html() throws Exception {
        String html = html("2100-05");
        assertTrue(html.matches("(?s).*990001 : テストの支出.*?>40,000<.*?>4,600<.*?>35,400<.*"));
        assertTrue(html.matches("(?s).*>合計<.*?>43,000<.*?>6,600<.*?>36,400<.*"));
        assertTrue(html.matches("(?s).*>差引<.*?>207,000<.*?>246,400<.*?>-39,400<.*"));
        assertTrue(html.contains("<tr class=\"over\">"));
        // 6月は支出の合計が予算を超える（予算0・実績700）。上の数字と、合計の行にもoverの印がつく。
        String june = html("2100-06");
        assertTrue(june.contains("<dd class=\"over\">"));
        assertTrue(june.contains("<tr class=\"sum over\">"));
    }

    // ログイン済みのブラウザが送るのと同じ形の、予算実績比較のGETを作る。
    private MockHttpServletRequestBuilder request(String ym) {
        return get("/budgets/comparison")
            .sessionAttr("loginUser", new LoginUser(USER_ID, "comparison-test"))
            .param("ym", ym);
    }

    // 予算実績比較を開いて、Modelに入った1ヶ月分（comparison）を返す。
    private MonthlyComparison open(String ym) throws Exception {
        return (MonthlyComparison) mvc.perform(request(ym))
            .andExpect(status().isOk())
            .andExpect(view().name("budget_comparison"))
            .andReturn().getModelAndView().getModel().get("comparison");
    }

    // 予算実績比較を開いて、画面（HTML）を文字で返す。
    private String html(String ym) throws Exception {
        return mvc.perform(request(ym))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
    }

    // まとまりの中から、カテゴリのIDが合う行を探す。なければnull。
    private ComparisonRow find(ComparisonGroup group, Long categoryId) {
        for (ComparisonRow row : group.rows()) {
            if (row.categoryId().equals(categoryId)) {
                return row;
            }
        }
        return null;
    }
}
