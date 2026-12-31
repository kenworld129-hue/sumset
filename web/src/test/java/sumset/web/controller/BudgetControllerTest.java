package sumset.web.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import sumset.web.dto.BudgetForm;
import sumset.web.dto.BudgetGroup;
import sumset.web.dto.LoginUser;

// 予算の保存を、入口（POST /budgets）からDBの行まで通しで確認する。
// テスト用の利用者・カテゴリ・予算をSQLで入れ、MockMvcで送って、保存された行をSQLで読む。
// 月はほかのデータと被らない、先の月（2100年5月・6月）を使う。
// 保存の相手は、DBにある全部のカテゴリなので、件数は、カテゴリの数から計算する。
@SpringBootTest
@Transactional
class BudgetControllerTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JdbcTemplate jdbc;

    private MockMvc mvc;

    // テスト用の利用者ID（保存する人）
    private static final Long USER_ID = 990000L;

    // 2100年5月には、別の利用者（990009）が昔に入れた予算が2件在る（支出40000・収入250000）
    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
        jdbc.update("""
            INSERT INTO users (user_id, username, password_hash) OVERRIDING SYSTEM VALUE VALUES
                (990000, 'budget-test', 'x'),
                (990009, 'budget-other', 'x')
            """);
        jdbc.update("""
            INSERT INTO categories (category_id, category_name, is_income, is_deleted) VALUES
                (990001, 'テストの支出', false, false),
                (990002, 'テストの収入', true, false),
                (990003, '消したカテゴリ', false, true),
                (990004, 'テストの支出その2', false, false)
            """);
        jdbc.update("""
            INSERT INTO budgets (user_id, category_id, budget_month, amount, created_at, updated_at) VALUES
                (990009, 990001, '2100-05-01', 40000, '2026-10-01 09:00:00+09', '2026-10-01 09:00:00+09'),
                (990009, 990002, '2100-05-01', 250000, '2026-10-01 09:00:00+09', '2026-10-01 09:00:00+09')
            """);
    }

    // 画面を開く: 保存してある金額が、欄の初めの値になる。予算の行がないカテゴリは、0。合計は、収入と支出に分けて出る。
    @Test
    void form() throws Exception {
        Map<String, Object> model = mvc.perform(get("/budgets")
                .sessionAttr("loginUser", new LoginUser(USER_ID, "budget-test"))
                .param("ym", "2100-05"))
            .andExpect(status().isOk())
            .andExpect(view().name("budget_form"))
            .andReturn().getModelAndView().getModel();
        BudgetForm form = (BudgetForm) model.get("form");
        assertEquals("40000", form.getAmounts().get(990001L));
        assertEquals("250000", form.getAmounts().get(990002L));
        assertEquals("0", form.getAmounts().get(990004L));
        assertEquals(false, form.getAmounts().containsKey(990003L));
        @SuppressWarnings("unchecked")
        List<BudgetGroup> groups = (List<BudgetGroup>) model.get("groups");
        assertEquals(true, groups.get(0).income());
        assertEquals(new BigDecimal("250000"), groups.get(0).total());
        assertEquals(false, groups.get(1).income());
        assertEquals(new BigDecimal("40000"), groups.get(1).total());
    }

    // 新しく保存する: 同じ月の画面に戻って、知らせが出る。全部のカテゴリに行ができる（0も行になる）。
    // 月は1日で入り、登録者は保存した人
    @Test
    void saveNew() throws Exception {
        int categories = countCategories();
        mvc.perform(saveRequest("2100-06", Map.of(990001L, "30000")))
            .andExpect(status().isFound())
            .andExpect(redirectedUrl("/budgets?ym=2100-06"))
            .andExpect(flash().attribute("message", "保存しました（2100-06・変更 " + categories + " 件）"));
        Map<String, Object> row = budgetRow(990001L, "2100-06-01");
        assertEquals("30000", row.get("amount"));
        assertEquals(USER_ID, row.get("user_id"));
        assertEquals(true, row.get("same_time"));
        assertEquals("0", budgetRow(990004L, "2100-06-01").get("amount"));
        assertEquals(categories, countBudgets("2100-06-01"));
    }

    // 上書きする: 金額と登録者と更新日時が変わる。作成日時は変わらない。
    // 金額が同じカテゴリは、何も変わらない（登録者も更新日時も前のまま）。知らせの件数にも入らない。
    @Test
    void saveOverwrite() throws Exception {
        int categories = countCategories();
        mvc.perform(saveRequest("2100-05", Map.of(990001L, "45000", 990002L, "250000")))
            .andExpect(status().isFound())
            .andExpect(flash().attribute("message", "保存しました（2100-05・変更 " + (categories - 1) + " 件）"));
        Map<String, Object> changed = budgetRow(990001L, "2100-05-01");
        assertEquals("45000", changed.get("amount"));
        assertEquals(USER_ID, changed.get("user_id"));
        assertEquals("2026-10-01 09:00:00", changed.get("created"));
        assertEquals(true, changed.get("updated_later"));
        Map<String, Object> same = budgetRow(990002L, "2100-05-01");
        assertEquals("250000", same.get("amount"));
        assertEquals(990009L, same.get("user_id"));
        assertEquals("2026-10-01 09:00:00", same.get("updated"));
        assertEquals(categories, countBudgets("2100-05-01"));
    }

    // はじく物（空欄もはじく）。同じ画面に戻って、その欄にエラーがつく。他の欄が正しくても、何も保存されない。
    // 戻った画面にも、カテゴリの行が出ていて、保存の送り先に月が付いている（誤りの時にも、月とカテゴリの並びを入れ直している）。
    @ParameterizedTest
    @ValueSource(strings = { "", "１２００", "-1", "1.5", "012", "1e3", " 1", "1,200", "1234567890123" })
    void reject(String amount) throws Exception {
        String html = mvc.perform(saveRequest("2100-05", Map.of(990001L, amount, 990004L, "5000")))
            .andExpect(status().isOk())
            .andExpect(view().name("budget_form"))
            .andExpect(model().attributeHasFieldErrors("form", "amounts[990001]"))
            .andReturn().getResponse().getContentAsString();
        assertTrue(html.contains("990001 : テストの支出"));
        assertTrue(html.contains("action=\"/budgets?ym=2100-05\""));
        assertEquals("40000", budgetRow(990001L, "2100-05-01").get("amount"));
        assertEquals(2, countBudgets("2100-05-01"));
    }

    // 金額の欄が届かないカテゴリが在るとき（画面を開いた後で、カテゴリが足されたとき）: その欄にエラーが付いて、何も保存されない。
    @Test
    void rejectMissing() throws Exception {
        MockHttpServletRequestBuilder request = saveRequest("2100-06", Map.of(990001L, "30000"));
        jdbc.update("""
            INSERT INTO categories (category_id, category_name, is_income, is_deleted) VALUES
                (990005, '後から足したカテゴリ', false, false)
            """);
        mvc.perform(request)
            .andExpect(status().isOk())
            .andExpect(view().name("budget_form"))
            .andExpect(model().attributeHasFieldErrors("form", "amounts[990005]"));
        assertEquals(0, countBudgets("2100-06-01"));
    }

    // 画面に出していないカテゴリ（削除済み・無いID）の金額は、保存されない。
    @Test
    void saveSkipsUnknownCategories() throws Exception {
        int categories = countCategories();
        mvc.perform(saveRequest("2100-06", Map.of(990003L, "100", 999999999L, "100")))
            .andExpect(status().isFound())
            .andExpect(flash().attribute("message", "保存しました（2100-06・変更 " + categories + " 件）"));
        assertEquals(categories, countBudgets("2100-06-01"));
    }

    // 月がついていない保存は、400
    @Test
    void saveWithoutMonth() throws Exception {
        mvc.perform(post("/budgets")
                .sessionAttr("loginUser", new LoginUser(USER_ID, "budget-test"))
                .sessionAttr("csrfToken", "test-token")
                .param("_csrf", "test-token")
                .param("amounts[990001]", "30000"))
            .andExpect(status().isBadRequest());
    }

    // ログイン済みのブラウザが送るのと同じ形の保存のPOSTを作る。
    // 画面と同じで、DBにある全部のカテゴリ（削除されてない物）の欄を送る。金額は0で、amountsに書いたカテゴリだけその文字に替える。
    private MockHttpServletRequestBuilder saveRequest(String ym, Map<Long, String> amounts) {
        Map<Long, String> all = new HashMap<>();
        for (Long categoryId : jdbc.queryForList("SELECT category_id FROM categories WHERE is_deleted = false", Long.class)) {
            all.put(categoryId, "0");
        }
        all.putAll(amounts);
        MockHttpServletRequestBuilder request = post("/budgets")
            .sessionAttr("loginUser", new LoginUser(USER_ID, "budget-test"))
            .sessionAttr("csrfToken", "test-token")
            .param("_csrf", "test-token")
            .param("ym", ym);
        for (Map.Entry<Long, String> amount : all.entrySet()) {
            request.param("amounts[" + amount.getKey() + "]", amount.getValue());
        }
        return request;
    }

    // カテゴリと月で1行を、SQLで読む。金額は文字に、時刻は日本の時刻の文字にする。
    private Map<String, Object> budgetRow(Long categoryId, String month) {
        return jdbc.queryForMap("""
            SELECT amount::text AS amount, user_id, created_at = updated_at AS same_time, updated_at > created_at AS updated_later,
                   to_char(created_at AT TIME ZONE 'Asia/Tokyo', 'YYYY-MM-DD HH24:MI:SS') AS created,
                   to_char(updated_at AT TIME ZONE 'Asia/Tokyo', 'YYYY-MM-DD HH24:MI:SS') AS updated
            FROM budgets
            WHERE category_id = ? AND budget_month = ?::date
            """, categoryId, month);
    }

    // その月の予算の行の数（全部のカテゴリ）。
    private int countBudgets(String month) {
        return jdbc.queryForObject("SELECT count(*) FROM budgets WHERE budget_month = ?::date", Integer.class, month);
    }

    // 画面に出るカテゴリ（削除されていない物）の数。
    private int countCategories() {
        return jdbc.queryForObject("SELECT count(*) FROM categories WHERE is_deleted = false", Integer.class);
    }
}
