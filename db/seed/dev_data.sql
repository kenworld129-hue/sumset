-- dev_data.sql: 開発 DB 用のダミーデータ（公開してよい架空の値だけ。実在の口座・カード・利用者は書かない）
-- 001_initial_schema.sql を適用した直後の空の DB に、1 回だけ流す。
-- 　　psql -v ON_ERROR_STOP=1 -1 -f db/seed/dev_data.sql
-- 二度目は一意制約違反で止まり、何も変わらない。やり直す時は dropdb → createdb → 001 → このファイル
-- ログインのパスワードは 2 人とも sumset-demo (ハッシュは db/tools/HashPassword.java で作った BCrypt。作るたびに違う値になる)

-- 利用者。ID は任意設定できるようにする。採番のカウンタを最大値に合わせる。
INSERT INTO users (user_id, username, password_hash) OVERRIDING SYSTEM VALUE VALUES
    (1, 'taro', '$2a$10$MeDo6zmmkaMo3g26pdS0TeFo4rZ9y5v3Gzxay7SPFXwHkeGBn/wxm'),
    (2, 'hanako', '$2a$10$.xlwqKCONyHXLM/iIsJhRuq/IYwQWBJjblojcx3fGfpl.v/Hx09TC');

SELECT setval(pg_get_serial_sequence('users', 'user_id'), (SELECT max(user_id) FROM users));

-- カテゴリ。番号の帯域は命名規約（1000 番台＝固定費、2000 番台＝変動費、8000 番台＝収入）で、収支の正は is_income
INSERT INTO categories (category_id, category_name, is_income, is_deleted) VALUES
    (1001, '住居費', false, false),
    (1002, '通信費', false, false),
    (2001, '食費', false, false),
    (2002, '日用品', false, false),
    (2003, '交際費', false, false),
    (2004, '雑費', false, true),
    (8001, '給与', true, false),
    (8002, '臨時収入', true, false);

-- 口座（お金の置き場）。10 番台
INSERT INTO accounts (account_id, account_name, account_type) VALUES
    (10, '財布', 'CASH'),
    (11, 'メイン口座', 'BANK'),
    (12, 'サブ口座', 'BANK');

-- 支払手段。20 番台。決済条件 3 列は、即時決済なら全て NULL、カードなら全て値あり
INSERT INTO payment_methods (payment_method_id, method_name, account_id, closing_day, settlement_day, settlement_month_offset) VALUES
    (20, '現金', 10, NULL, NULL, NULL),
    (21, 'カードA', 11, 15, 10, 1),
    (22, 'カードB', 12, 31, 27, 1),
    (23, 'デビットカード', 11, NULL, NULL, NULL);

-- 取引。ID は採番に任せる。決済日と決済済みは登録の時点で決まる値（即時は取引日で決済済み、カードは決済条件から計算して未決済）
INSERT INTO transactions (user_id, category_id, amount, transaction_date, description, payment_method_id, deposit_account_id, settlement_date, is_settled, is_deleted) VALUES
    (1, 2002, 2200, '2026-09-20', '洗剤', 21, NULL, '2026-11-10', false, false),
    (1, 2001, 1280, '2026-10-03', 'スーパー', 20, NULL, '2026-10-03', true, false),
    (1, 2002, 3300, '2026-10-05', 'ドラッグストア', 21, NULL, '2026-11-10', false, false),
    (1, 2001, 800, '2026-10-08', '二重に入力したので取消', 20, NULL, '2026-10-08', true, true),
    (2, 1002, 4980, '2026-10-12', 'スマホ代', 23, NULL, '2026-10-12', true, false),
    (2, 2003, 6600, '2026-10-16', '会食', 22, NULL, '2026-11-27', false, false),
    (2, 8002, 3000, '2026-10-18', 'フリマの売上', NULL, 10, '2026-10-18', true, false),
    (2, 2001, 5400, '2026-10-20', 'まとめ買い', 21, NULL, '2026-12-10', false, false),
    (1, 8001, 250000, '2026-10-23', '10月分の給与', NULL, 11, '2026-10-23', true, false);

-- 予算。ID は採番に任せる。カテゴリ×月で 1 件、月はその月の1日で表す。取り消しは金額 0
INSERT INTO budgets (user_id, category_id, budget_month, amount) VALUES
    (1, 2001, '2026-09-01', 40000),
    (1, 2001, '2026-10-01', 40000),
    (1, 2002, '2026-10-01', 10000),
    (2, 2003, '2026-10-01', 0),
    (1, 8001, '2026-10-01', 250000);
