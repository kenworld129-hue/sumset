package sumset.web.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import sumset.web.dto.LoginUser;

// 登録を入口（POST /transactions）からDBの行まで通してみるテスト。
// テスト用の利用者とマスタをSQLで入れてから、ブラウザの代わりにMockMvcでPOSTして、保存された行をSQLで読む。
// @Transactionalをつけたテストは、終わると巻き戻る（DBに何も残さない）。
@SpringBootTest
@Transactional
class TransactionControllerTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JdbcTemplate jdbc;

    private MockMvc mvc;

    // テスト用の利用者ID
    private static final Long USER_ID = 990000L;

    // テスト用の行を入れる。IDは、本物と重ならない大きな番号にする。
    // 利用者のIDは、普段はDBが振るので、OVERRIDING SYSTEM VALUEをつけて指定する（DBの採番を進めない）。
    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
        jdbc.update("""
            INSERT INTO users (user_id, username, password_hash) OVERRIDING SYSTEM VALUE VALUES
                (990000, 'register-test', 'x')
            """);
        jdbc.update("""
            INSERT INTO categories (category_id, category_name, is_income, is_deleted) VALUES
                (990001, 'テストの支出', false, false),
                (990002, 'テストの収入', true, false),
                (990003, '消したカテゴリ', false, true)
            """);
        jdbc.update("""
            INSERT INTO accounts (account_id, account_name, account_type, is_deleted) VALUES
                (990011, 'テストの口座', 'BANK', false),
                (990012, '消した口座', 'BANK', true)
            """);
        jdbc.update("""
            INSERT INTO payment_methods (payment_method_id, method_name, account_id,
                                         closing_day, settlement_day, settlement_month_offset, is_deleted) VALUES
                (990021, 'テストの現金', 990011, NULL, NULL, NULL, false),
                (990022, 'テストのカード', 990011, 15, 10, 1, false),
                (990023, '消した支払方法', 990011, NULL, NULL, NULL, true)
            """);
    }

    // 現金（即時決済）の支出: 支出の入力フォームへ戻る。決済日は取引日で、決済済み。
    @Test
    void registerCash() throws Exception {
        mvc.perform(request(false, "990001 : テストの支出", "1200", "990021 : テストの現金"))
            .andExpect(status().isFound())
            .andExpect(redirectedUrl("/transactions/new"))
            .andExpect(flash().attribute("message", "登録しました（2026-10-16・990001 : テストの支出・1200 円）"));
        Map<String, Object> row = savedRow();
        assertEquals(990001L, row.get("category_id"));
        assertEquals("1200", row.get("amount"));
        assertEquals(990021L, row.get("payment_method_id"));
        assertNull(row.get("deposit_account_id"));
        assertEquals("2026-10-16", row.get("settlement_date"));
        assertEquals(true, row.get("is_settled"));
        assertEquals(true, row.get("same_time"));
    }

    // カード（15日締め・翌月10日払い）の支出: 決済日は計算した日で、未決済。
    @Test
    void registerCard() throws Exception {
        mvc.perform(request(false, "990001 : テストの支出", "1200", "990022 : テストのカード"))
            .andExpect(status().isFound())
            .andExpect(redirectedUrl("/transactions/new"));
        Map<String, Object> row = savedRow();
        assertEquals(990022L, row.get("payment_method_id"));
        assertNull(row.get("deposit_account_id"));
        assertEquals("2026-12-10", row.get("settlement_date"));
        assertEquals(false, row.get("is_settled"));
    }

    // 収入: 収入の入力フォームへ戻る。入金先の口座を記録して、決済済み。
    @Test
    void registerIncome() throws Exception {
        mvc.perform(request(true, "990002 : テストの収入", "250000", "990011 : テストの口座"))
            .andExpect(status().isFound())
            .andExpect(redirectedUrl("/transactions/new?income=true"));
        Map<String, Object> row = savedRow();
        assertNull(row.get("payment_method_id"));
        assertEquals(990011L, row.get("deposit_account_id"));
        assertEquals("2026-10-16", row.get("settlement_date"));
        assertEquals(true, row.get("is_settled"));
    }

    // はじく物。1行が1ケースで、列は「収入か・カテゴリ・金額・支払方法か入金先口座・エラーが付く欄」の順。
    // 同じ画面に戻って、その欄にエラーが付き、何も保存されない。
    @ParameterizedTest
    @CsvSource({
        // 全角数字の金額。
        "false, 990001 : テストの支出, １２００, 990021 : テストの現金, amount",
        // 候補にないカテゴリ。
        "false, 999999 : どこにも無い, 1200, 990021 : テストの現金, category",
        // 支出のフォームに収入のカテゴリ。
        "false, 990002 : テストの収入, 1200, 990021 : テストの現金, category",
        // 削除済みのカテゴリ。
        "false, 990003 : 消したカテゴリ, 1200, 990021 : テストの現金, category",
        // 候補にない支払方法。
        "false, 990001 : テストの支出, 1200, 999999 : どこにも無い, methodOrAccount",
        // 削除済みの支払方法。
        "false, 990001 : テストの支出, 1200, 990023 : 消した支払方法, methodOrAccount",
        // 収入のフォームで候補にない入金先口座。
        "true, 990002 : テストの収入, 1200, 999999 : どこにも無い, methodOrAccount",
        // 収入のフォームで削除済みの入金先口座。
        "true, 990002 : テストの収入, 1200, 990012 : 消した口座, methodOrAccount"
    })
    void reject(boolean income, String category, String amount, String methodOrAccount, String errorField) throws Exception {
        mvc.perform(request(income, category, amount, methodOrAccount))
            .andExpect(status().isOk())
            .andExpect(view().name("transaction_form"))
            .andExpect(model().attributeHasFieldErrors("form", errorField));
        assertEquals(0, countRows());
    }

    // ログイン済みのブラウザが送るのと同じ形のPOSTを作る（日付は2026-10-16）。
    private MockHttpServletRequestBuilder request(boolean income, String category, String amount, String methodOrAccount) {
        return post("/transactions")
            .sessionAttr("loginUser", new LoginUser(USER_ID, "register-test"))
            .sessionAttr("csrfToken", "test-token")
            .param("_csrf", "test-token")
            .param("income", String.valueOf(income))
            .param("category", category)
            .param("transactionDate", "2026-10-16")
            .param("amount", amount)
            .param("methodOrAccount", methodOrAccount)
            .param("description", "テスト");
    }

    // テスト用の利用者が登録した行（1件のはず）を、SQLで読む。日付と金額は、比べやすいように文字にする。
    private Map<String, Object> savedRow() {
        return jdbc.queryForMap("""
            SELECT category_id, amount::text AS amount, payment_method_id, deposit_account_id,
                   settlement_date::text AS settlement_date, is_settled, created_at = updated_at AS same_time
            FROM transactions
            WHERE user_id = ?
            """, USER_ID);
    }

    // テスト用の利用者の取引の数。
    private int countRows() {
        return jdbc.queryForObject("SELECT count(*) FROM transactions WHERE user_id = ?", Integer.class, USER_ID);
    }
}
