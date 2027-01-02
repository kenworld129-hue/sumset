# sumset — Household Finance Data Platform

[![web](https://github.com/kenworld129-hue/sumset/actions/workflows/web.yml/badge.svg)](https://github.com/kenworld129-hue/sumset/actions/workflows/web.yml)
[![gitleaks](https://github.com/kenworld129-hue/sumset/actions/workflows/gitleaks.yml/badge.svg)](https://github.com/kenworld129-hue/sumset/actions/workflows/gitleaks.yml)

家庭の財務データを記録・検証・集計・配信する、個人運用の小さなデータ基盤。ChatGPT 貼り付け製だった旧版（kakeibo / kakeibo_batch）を設計から自力で作り直しています。

## リリース

- R1（2027 年 1 月。タグ `r1`）: 収支の入力と一覧（取り消しを含む）・予算の入力・予算と実績の比較が、ログインして使えるようになりました。自宅のサーバーで動かして、家族で使い始めています

## 設計文書

- [DB 再設計ノート](docs/db_redesign_notes.md): 旧版のスキーマの棚卸し（Before）と、R1 で作る 6 テーブルの設計方針・ER 図
- [アーキテクチャ（web）](docs/architecture.md): リクエストが画面になって返るまでの流れ、パッケージ（層）の分け方、登録と入力の検査・取り消し・予算の保存・予算と実績の集計の決まり、ログインとリクエストの検査の作り、画面の共通の部品、テストの分け方
- [R1 の通しテストシナリオ](docs/test_scenario_r1.md): ブラウザで 4 つのパターン（現金の支出・カードの支出・収入・予算）を通して、画面の表示と DB の行を確かめた手順と結果
- [ADR](docs/adr/): 設計判断の記録

## 開発 DB の起動

PostgreSQL 17 を Docker で動かします。ホストの localhost:15432 で待ち受けます。

```bash
cp .env.example .env    # POSTGRES_PASSWORD を書き換える
docker compose up -d
docker compose ps    # STATUS(healthy) を確認
psql -h localhost -p 15432 -U sumset001 -d sumset
```

止めるときは `docker compose down`。データは Docker の volume に残ります。

## DB の作成（migrations）

`db/migrations/` の SQL を番号順に psql で適用します。`-1` は 1 ファイルを 1 トランザクションで流す指定（途中で失敗すれば全部戻る）、`-v ON_ERROR_STOP=1` は最初のエラーで止める指定です。一度適用したファイルは書き換えず、変更は次の番号のファイルで行います。

```bash
psql -h localhost -p 15432 -U sumset001 -d sumset -v ON_ERROR_STOP=1 -1 -f db/migrations/001_initial_schema.sql
psql -h localhost -p 15432 -U sumset001 -d sumset -f db/checks/fk_types.sql    # 外部キーの型が参照先と一致するか検査（type_matches がすべて t）
```

開発用のダミーデータは `db/seed/dev_data.sql` です。migrations を適用した直後の空の DB に 1 回だけ流します（二度目は一意制約違反で止まり、何も変わりません）。ログインのパスワードは 2 人とも `sumset-demo` です。

```bash
psql -h localhost -p 15432 -U sumset001 -d sumset -v ON_ERROR_STOP=1 -1 -f db/seed/dev_data.sql
```

やり直すときは DB を空にしてから、migrations と seed を順に流し直します（消えるのは sumset データベースの中身だけ）。アプリを動かしている時は、先に止めます（アプリが DB に繋がっている間は、`dropdb` が失敗します）。

```bash
dropdb -h localhost -p 15432 -U sumset001 sumset && createdb -h localhost -p 15432 -U sumset001 sumset
```

パスワードのハッシュは `db/tools/HashPassword.java` で作れます（Java 17 と Maven が必要）。初回だけ、道具が使う jar を `db/tools/lib/` に取得します。

```bash
cd db/tools
mvn dependency:copy -Dartifact=org.springframework.security:spring-security-crypto:6.5.5 -DoutputDirectory=lib
mvn dependency:copy -Dartifact=org.springframework:spring-jcl:6.2.11 -DoutputDirectory=lib
java -cp 'lib/*' HashPassword.java    # パスワードを 2 回入力すると、BCrypt のハッシュが 1 行出る
```

## アプリの起動

`web/` は Spring Boot のアプリです（Java 17 が必要。Maven は、同梱の Maven Wrapper `mvnw` が初回に自動で取得します）。開発 DB を起動した状態で動かします。DB の接続情報は設定ファイルに書かず、環境変数で渡します。

```bash
cd web
# DB_PASSWORD の ... は、.env の POSTGRES_PASSWORD と同じ値にする
export DB_URL=jdbc:postgresql://localhost:15432/sumset DB_USER=sumset001 DB_PASSWORD=...
./mvnw spring-boot:run
```

起動すると http://localhost:8080 で応答します。開くと、ログイン画面に移ります。seed を流した開発 DB なら、ユーザー名 `taro`・パスワード `sumset-demo` でログインできます。止めるときは Ctrl+C。

今ある画面は、ログイン・ホーム・収支一覧・収支入力・予算入力・予算実績比較の 6 つです。

- 収支一覧: 月を選ぶと、その月の収入と支出が、カテゴリ名と金額つきで出ます（seed の取引は、2026 年 9 月と 10 月の分です）。各行の「取消」を押すと、確認の箱が出ます。箱の「取り消す」を押すと、その取引が取り消されて、一覧に出なくなります（行は消さずに、取り消した印を付けて、DB に残します）
- 収支入力: 支出と収入を切り替えて、カテゴリ・日付・金額・支払方法（収入の時は入金先口座）・メモを入れ、「登録する」で取引を登録します。登録できると、画面の真ん中に知らせが出ます。入力に誤りがある時は、登録せずに、その欄のすぐ下にエラーの文を出します。カードで払った支出は、締め日と支払日から決済日を計算して、未決済として記録します（規則は [ADR-004](docs/adr/ADR-004-settlement-date-calculation.md)）
- 予算入力: 月を選ぶと、カテゴリごとの予算の欄が、収入・支出の順に並びます（seed の予算は、2026 年 9 月と 10 月の分です）。金額を入れて「保存する」を押すと、その月の予算を、全部のカテゴリの分まとめて保存します（予算は、カテゴリと月の組で 1 件です。もう在る時は、上書きします）。まだ予算を入れていないカテゴリの欄は、0 で出ます。画面の上には、収入と支出それぞれの予算の合計が出ます。保存できると、変わった件数つきの知らせが出ます。入力に誤りがある時は、何も保存せずに、その欄のすぐ下にエラーの文を出します
- 予算実績比較: 月を選ぶと、カテゴリごとの予算・実績・差額が、収入・支出の順に並びます（seed なら、2026 年 9 月と 10 月で数字が出ます）。実績は、取引日がその月の取引の合計です（取り消した取引は入りません。カードで払って、まだ決済されていない支出は入ります）。差額は「予算 − 実績」で、予算を超えた支出は、差額の色が変わります。収入と支出それぞれに合計の行が付き、表の一番下に、差引（収入 − 支出）の行が出ます。画面の上には、収入と支出それぞれの差額の合計が出ます。予算を入れたカテゴリには、予算と実績を比べる棒が 2 本出ます（予算の棒は、どの行でも同じ長さです。実績の棒は、予算に対する割合で伸びて、予算を超えると、予算の棒を追い越します）。実績の合計は、同じ月の収支一覧の合計と同じになります。実績は、今は、取引の表を直接集計しています（集計用の表が出来たら、そちらを読む形に差し替えます。方針は [ADR-003](docs/adr/ADR-003-marts-only-reads.md)）

CSS やテンプレートを直しながら動かすときは、次の形で起動します。保存してブラウザで再読み込みすると、アプリを起動し直さなくても反映されます。

```bash
./mvnw spring-boot:run -Dspring-boot.run.addResources=true -Dspring-boot.run.arguments=--spring.thymeleaf.cache=false
```

## テスト

開発 DB を起動して、migrations を流した状態で動かします（接続情報の環境変数は、アプリの起動と同じです）。

```bash
cd web
./mvnw test
```

テストは 3 種類です。決済日の計算の単体テスト、金額の入力の形のテスト（取引と予算）、入口（GET・POST）から DB まで通すテスト（取引の登録と取り消し・予算の保存・予算と実績の集計）です。通しのテストは、テスト用の利用者とマスタを自分で入れて、終わると巻き戻すので、開発 DB には何も残りません（seed を流していない DB でも動きます）。

自動テストとは別に、ブラウザで 4 つのパターンを通して、画面の表示と DB の行を確かめた手順と結果を、[R1 の通しテストシナリオ](docs/test_scenario_r1.md) に残しています。

## CI（GitHub Actions）

GitHub Actions で、次の 2 つを自動で実行します。

- [web](.github/workflows/web.yml): `main` への push で、`web/` や `db/migrations/` などが変わった時に動きます。開発 DB と同じ `compose.yml` で PostgreSQL を起こし、migrations を流してから、`./mvnw verify`（ビルドとテスト）を実行します
- [gitleaks](.github/workflows/gitleaks.yml): すべての push で、パスワードや API キーなどの混入を検査します

## 稼働環境（本番）

自宅のサーバーの上の Linux（Ubuntu）の仮想マシンで動かしています。インターネットには公開せず、VPN（Tailscale）に参加している端末（家族の PC とスマホ）だけから繋ぎます。

- アプリ: `web/` で `./mvnw clean package` を流して作った jar を、systemd のサービスとして動かします（テストも走るので、「テスト」の節と同じ準備が要ります）。サーバーの起動と一緒に起きて、異常に終わった時は自動で起こし直す設定です。ユニットの見本は [deploy/sumset.service](deploy/sumset.service) です
- DB: 同じマシンの PostgreSQL 17 です（待ち受けは、そのマシンの中だけ）。スキーマは、開発 DB と同じ `db/migrations/` を流して作ります
- 接続情報: `DB_URL`・`DB_USER`・`DB_PASSWORD` を、サーバーの上に置いた環境変数のファイルから渡します（リポジトリには入れません）。同じファイルで `SPRING_JPA_SHOW_SQL=false` も渡して、本番では SQL のログを止めています
- マスタ: 本番のマスタ（利用者・カテゴリ・口座・支払方法）は、リポジトリの外で管理する SQL で入れます。`db/seed/dev_data.sql` は、開発用のダミーです

## Java の学習用ミニプログラム（bootcamp）

`bootcamp/` は、アプリ本体（`web/`）を書く前に Java の基本を確かめた、小さな Maven プロジェクトです（Java 17 と Maven が必要。アプリ本体からは使いません）。取引のクラスと List・Map・Optional で、収支の合計・カテゴリ別の合計・ID での検索を出す `Bootcamp` と、同じ集計を、素の JDBC で開発 DB から読んで出す `JdbcBootcamp` があります。

```bash
cd bootcamp
mvn clean compile
java -cp target/classes sumset.bootcamp.Bootcamp    # プログラムの中に書いた 7 件で集計（DB は使わない）

# 開発 DB から seed の 2026 年 10 月分を読んで集計（migrations と seed を流した後）。上と同じ結果が出る
# 接続情報は環境変数で渡す。DB_PASSWORD の ... は、.env の POSTGRES_PASSWORD と同じ値にする
export DB_URL=jdbc:postgresql://localhost:15432/sumset DB_USER=sumset001 DB_PASSWORD=...
mvn clean compile exec:java -Dexec.mainClass=sumset.bootcamp.JdbcBootcamp
```
