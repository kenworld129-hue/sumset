# アーキテクチャ（web）

- 作成: 2026-12-14
- 更新: 2026-12-30（登録と入力の検査の決まり、テストの分け方、取り消しの決まりを追記）
- 対象: `web/`（Spring Boot のアプリ）
- 位置づけ: リクエストが画面になって返るまでの流れ、パッケージ（層）の分け方、守る決まりを残す。コードの構成を変えた時に、一緒に更新する

## 1. リクエストの流れ

ブラウザからのリクエスト 1 回が、画面になって返るまでの流れ。ホーム画面 `/` を例にする。

1. ブラウザが `GET /` を送る
2. Spring の受付役（`DispatcherServlet`）がリクエストを受け、`@GetMapping("/")` の付いた Controller のメソッドを探す
3. メソッドを呼ぶ前に、インターセプタが順に呼ばれる（5 節）。ログインしていなければ、ここでログイン画面へリダイレクトされて、メソッドは呼ばれない
4. メソッドが、画面の名前（`"home"`）を返す。画面に出す値が要る時は、`Model` に入れる
5. Thymeleaf が `templates/home.html`（`web/src/main/resources/templates/` の下）を読み、`th:` の付いた所を、`Model` やセッションの値に置き換える
6. 出来上がった HTML が、ブラウザに返る

2〜5 は、すべてサーバー（このアプリ）の中で起きる。ブラウザに届くのは置き換えの済んだ HTML だけで、`th:` の属性も `Model` も届かない。

## 2. 層（レイヤ）とパッケージ

Java のクラスは、役割ごとのパッケージ（層）に分けて置く。Spring が部品（`@Controller` などのアノテーションの付いたクラス）を探すのは、`WebApplication` の在る `sumset.web` と、その下のパッケージだけなので、層のパッケージはすべてこの下に置く。

### controller（`sumset.web.controller`）

ブラウザからのリクエストを受け取り、画面に渡す値を用意して、どの画面を出すかを決めるクラス。

### service（`sumset.web.service`）

業務の処理（判断・計算・複数の操作のまとまり）を置くクラス。Controller から呼ばれる。

### repository（`sumset.web.repository`）

DB を読み書きする窓口。

### entity（`sumset.web.entity`）

テーブルの 1 行を写すクラス。

### dto（`sumset.web.dto`）

Data Transfer Object の略。値を運ぶだけの入れ物。

### interceptor（`sumset.web.interceptor`）

controllerの前後に割り込み、共通処理を差し込む。

### config（`sumset.web.config`）

springへの設定（interceptorなど）の登録を行う。

## 3. 層を分ける理由

クラスを責務ごとの層に分けることで、変更に柔軟に対応できるようになる。

## 4. 決まり

### 呼ぶ向き

層の呼ぶ向きは、controller → service → repository の一本にする。Controller は Repository を持たない。DB の読み書きが要る時は、薄くても Service を作って通す。DB に触らない Controller（ホーム画面など）は、Service を持たなくてよい。守れているかは、`controller` のパッケージで `Repository` を検索して、0 件である事で確かめる。

### エンティティの書き方

エンティティには `@Table(name = "…")` を書き、全部の項目に `@Column(name = "…")` を書く。名前の対応を規則に任せず、列名でソースを検索できるようにするため。型は `db/migrations/` の定義に合わせる（TIMESTAMPTZ は `Instant`、BIGINT は `Long`）。起動時の照合（`ddl-auto=validate`）は、整数の大きさや NULL 可否の違いまでは見ないので、定義を見て合わせる。NULL が入る列は、`Integer` のように null を持てる型で受ける（`int` で受けても起動は通り、NULL の行を読んだ時に初めてエラーになる）。DB に在る列をエンティティに書き忘れても、起動は通る（照合が見るのは、エンティティに書いた列が DB に在るかどうかだけ）。

### 画面用の読み取り（一覧など）

- 複数の表をつないで読む時は、SQL をそのまま書き（`@NativeQuery`）、結果を画面用の record（`dto`）で受け取る。record の項目は、SELECT の列と同じ順番・同じ型で並べる（列の名前では結び付かない）
- SQL の中の表や列の名前の間違いは、ビルドでも起動でも見つからない（その SQL を流した時に、初めてエラーになる）。書いた SQL は、画面を開く所まで確かめる
- 期間の境目（その月の 1 日以上・翌月の 1 日未満）のような業務の決まりは Service に置く。Repository は「from 以上・to 未満」だけを受け取る
- 合計や、収入と支出の振り分けは Service で済ませる。テンプレートは、渡された物を順に出すだけにする
- 絞り込みのフォームは GET で送る（条件が URL に残る）。`_csrf` は POST のフォームにだけ足されるので、GET のフォームには付かない

### 入力フォーム

- フォームの欄と Java の項目は、フォームのクラス（form-backing object。`dto` に置く）で結ぶ。Controller がフォームのクラスのオブジェクトを作って初めの値を入れ、テンプレートは `th:object` と `th:field` で欄に結ぶ（`th:field` が、欄の `id`・`name`・`value` を作る）
- フォームのクラスは、record でなく、getter と setter の在るクラスにする。record だと、送られた値の型が合わない時にオブジェクトが作られず、打った値を持ったまま同じ画面へ戻せない。画面に渡すだけの値（選択肢の並びなど）は、record でよい
- フォームのクラスに入れ忘れた値は、エラーにならずに、初めの値（`boolean` なら `false`）のまま画面に出る。Controller で入れた値が、画面のどこに出るかを、画面を開いて確かめる
- 選択肢（マスタ）は、派生クエリ（メソッドの名前から Spring Data が SQL を作る）で読む。名前に書いた項目がエンティティに無い時は、起動で止まる
- 選択肢の文字（「ID : 名前」の形）は Service で作る。テンプレートは、渡された文字を順に出すだけにする
- 支出と収入は、リンクで切り替える（押すと、サーバーが画面を作り直す。JavaScript は使わない）。どちらのフォームかは、フォームのクラスの `income` が持ち、送る時は hidden で運ぶ
- 日付は、`yyyy-MM-dd` の形でやり取りする（`spring.mvc.format.date=iso`）。`type="date"` の欄の `value` が、この形だけを受け付けるため

### 登録と、入力の検査

- 登録は POST で受ける。登録できたら、画面を返さずに、同じ種類（支出か収入）の入力フォームへリダイレクトする
- 登録できた知らせは、フラッシュ属性（次の 1 回の画面にだけ渡る値）で運び、`<dialog open>` の箱で出す。箱は、中の `<form method="dialog">` の OK で閉じる（JavaScript は使わない。`method="dialog"` のフォームは、どこにも送らないので、`th:action` も `_csrf` も要らない）
- 入力の検査は、3 か所で順に行う。①ブラウザ（`required`・`pattern`・`maxlength`）②フォームのクラスのアノテーション（Bean Validation。Controller の引数に `@Valid`）③マスタとの照合（Service）。①は、打つ人に早く知らせるための物で、これに頼らない。最後の守りに、DB の制約が在る
- 金額は、フォームのクラスでは `String` で受けて、`@Pattern` で形（半角の数字だけ・先頭は 1〜9・12 桁まで）を見る。`BigDecimal` に変えるのは、検査を通った後の Service（[ADR-007](adr/ADR-007-amount-input-format.md)）
- カテゴリと、支払方法（収入の時は入金先口座）は、送られた文字（「ID : 名前」）を、Service が候補と丸ごと比べて、ID を決める。比べる相手は、画面に出した候補と同じ（削除されていない物・支出か収入の向きが合う物）。合う物が無い時は、どの欄かを持った例外（`UnknownChoiceException`）を投げ、Controller が、その欄のエラーにする
- 誤りが在る時は、登録せずに、リダイレクトしないで同じテンプレートを返す。打った値は、フォームのクラスに残っている。候補（`choices`）は、Controller が入れ直す。エラーの文は、欄のすぐ下に出す（`th:errors`）
- `BindingResult` は、`@Valid` を付けた引数のすぐ後ろに置く（離すと、検査の誤りが、画面に戻らずに HTTP 400 になる）
- 欄の値を、項目の型に変えられなかった時（日付の欄に `2026/12/27` など）の文は、`messages.properties` に、`typeMismatch.form.項目の名前` のキーで書く（無いと、英語の長い文が画面に出る）
- Java とテンプレートは、文字で書いた名前（`form`・`choices`・`message`・`target`・項目の名前）で結ばれている。コンパイラは見ないので、通しのテスト（7 節）で確かめる
- 決済日は、登録の時に `SettlementDateCalculator` が計算する（規則は [ADR-004](adr/ADR-004-settlement-date-calculation.md)）。計算は、DB にも Spring にも触らない static メソッドに分けて、単体テストで規則を固定する
- 作成日時と更新日時は、Spring Data JPA の監査機能が入れる（エンティティに `@EntityListeners(AuditingEntityListener.class)`、項目に `@CreatedDate`・`@LastModifiedDate`、設定クラスに `@EnableJpaAuditing`）。Service では、時刻を入れない
- エンティティに書いた項目は、INSERT の時に全部の列が送られるので、DB の `DEFAULT` は効かない。初めの値（`is_deleted` の false など）は、Java の側で持つ
- 取引のエンティティは、登録に要る値を、コンストラクタで一度に受け取る（setter は作らない。後から変える操作は、要る時に、名前の付いたメソッドを足す）

### 取り消し（論理削除）

- 取引の取り消しは、行を消さずに、`is_deleted` を true にする（論理削除）。物理削除のメソッド（`deleteById` など）は使わない。一覧の SQL は、`is_deleted = false` の行だけを読む
- DB を変える入口は、POST だけにする（`POST /transactions/{id}/delete`）。一覧の「取消」は GET のリンクで、`confirm` に取引の ID を付けて、一覧を開き直すだけ（DB は変えない）。開き直した一覧に、確認の箱（`<dialog open>`）が出て、箱の中の POST のフォームが取り消す。「やめる」は `<form method="dialog">` で、箱を閉じるだけ（JavaScript は使わない）
- 確認の箱に出す取引は、その月の一覧の中から、ID の合う行を探す（DB を、もう一度は読まない）。一覧に無い ID（取り消し済み・別の月・存在しない）の時は、箱を出さずに、一覧だけを出す
- `Long` 同士は、`equals` で比べる（`==` は、同じオブジェクトかどうかを比べるので、−128〜127 の外では、同じ値でも偽になる）
- 書き換えは、エンティティの名前の付いたメソッド（`Transaction.delete()`）で行う。`save` は呼ばない。読み込んだエンティティは、トランザクションの間、JPA が変更を見ていて、コミットの直前に UPDATE を送る（変更の検知＝dirty checking）。だから、書き換える Service のメソッドには、必ず `@Transactional` を付ける。無いと、エラーにならないまま、UPDATE が送られない
- 取り消し済みの取引を、もう一度取り消した時は、1 回目と同じ返事（同じ月の一覧へのリダイレクトと、同じ知らせ）を返す。値が変わらないので、UPDATE は送られず、`updated_at` も動かない。存在しない ID は、Service が例外（`TransactionNotFoundException`）を投げ、Controller が 404 にする
- 取り消した後は、その取引の月の一覧へリダイレクトして、知らせを出す（登録の知らせと同じ仕組み）。知らせの文と、戻り先の月は、取り消した取引から作る。そのために 1 件を読む SQL は、`is_deleted` で絞らない

## 5. ログインと、リクエストの検査

認証は、自前のセッションと BCrypt で作る（Spring Security は使わない。使うのは、ハッシュの部品 `spring-security-crypto` だけ）。

### ログイン

- パスワードは、BCrypt のハッシュで DB に持つ。照合は `AuthService` が行う
- ログインに成功したら、セッション ID を変えて（セッション固定攻撃への備え）、セッションに `loginUser`（ログイン中の利用者）と `csrfToken` を入れる
- エラーの文は、ユーザー名とパスワードのどちらが違うかを言わない
- POST の後は、画面を返さずにリダイレクトする（再読み込みで、同じ POST がもう一度送られないように）
- セッション ID は、cookie だけで運ぶ（URL に出さない）。cookie には `HttpOnly` と `SameSite=Lax` が付く
- ログアウトは POST で受け、セッションを捨てる

### インターセプタ

Controller のメソッドの前に、登録した順に呼ばれる（登録は `WebMvcConfig`）。

1. `LoginInterceptor`: セッションに `loginUser` が無ければ、`/login` へリダイレクトする。全部のパスに掛け、`/login`・`/error`・`/css/**` だけを外す（CSS を外さないと、ログイン前の画面に CSS が届かない）
2. `CsrfInterceptor`: POST の時に、セッションの `csrfToken` と、フォームから送られた `_csrf` を比べる。合わなければ 403 を返す。`/login` と `/error` は外す

### CSRF トークンと、テンプレートの決まり

- 更新系の操作は、POST に統一する
- フォームの中の hidden（`_csrf`）は、`CsrfRequestDataValueProcessor` が自動で足す。テンプレートには書かない
- そのため、POST のフォームは、必ず `th:action` で書く（素の `action` で書くと、hidden が足されず、送ると 403 になる）

## 6. 画面の共通の部品と CSS

### 共通の部品（`templates/fragments.html`）

各画面で使う部品を 1 か所に置き、`th:replace` で差し込む。差し込みは、画面を作るたびにサーバーの中で起きる。

- `head(title)`: `<head>` の中身（文字コード・スマホの幅の指定・画面の題・CSS の読み込み）。全部の画面で使う
- `rail(screen)`: 左の柱（名前・画面の名前・ログイン中の利用者・ログアウト）。スマホの幅では、上の帯になる。ログイン中の利用者はセッションから読むので、Controller で `Model` に入れなくてよい。未ログインで出す画面（ログイン画面）では使わない（セッションに利用者が無く、エラーになる）

### CSS（`static/css/`）

- `style.css` の 1 枚を、全部の画面で使う。色・余白・背景の模様は、先頭の `:root` の変数にまとめてある
- 背景の模様は SVG で、`stairs.svg` をログイン画面、`dots.svg` をログイン後の画面で使う
- 幅 700px 以下は、スマホ用の指定で上書きする
- 置き場は `static/css/` の下に限る。別の場所に置くと、`LoginInterceptor` の除外に入らず、ログイン前の画面に届かない

## 7. テスト

テストは、確かめる物ごとに、3 つの形に分ける。`./mvnw test` で全部が流れる（開発 DB が動いていて、migrations が流して在る事が要る）。

- 計算の単体テスト（`SettlementDateCalculatorTest`）: 表の 1 行が 1 ケース（取引日・締め日・支払日・月のずれ・期待する決済日）。Spring も DB も使わない。締め日ちょうど・締め日の翌日・年またぎ・その月に無い日（31 日・うるう年）を、行で固定する
- フォームの形のテスト（`TransactionFormTest`）: Bean Validation の検査の部品（`Validator`）だけを作って、金額に、通す値と、はじく値を並べる。Spring も DB も使わない
- 入口から DB までの通しのテスト（`TransactionControllerTest`）: アプリ全体を起こし（`@SpringBootTest`）、MockMvc で、ブラウザの代わりに POST を送り、保存された行を SQL で読んで確かめる。誤りの時は、同じ画面に戻って、その欄にエラーが付き、何も保存されない事を見る。取り消しは、取り消していない行・取り消し済みの行・別の月の行を SQL で入れてから、POST や GET を送って確かめる。テンプレートも実際に組み立てられるので、テンプレートの書き間違いも、ここで落ちる

通しのテストの決まり:

- テストに要る利用者とマスタは、テストが自分で入れる（seed に頼らない。CI の DB には、seed を流さないため）。ID は、本物と重ならない大きな番号にする
- テストのクラスに `@Transactional` を付けて、テストが 1 つ終わるたびに巻き戻す（DB に何も残さない。採番だけは進む）
- ログイン済みの状態は、セッションの属性（`loginUser`・`csrfToken`）と、`_csrf` のパラメータで作る
- 正常に登録できるケースと、はじくケースを、組で持つ。はじくケースだけでは、テスト用のデータの間違いに気づけない（何でもはじかれて、通ってしまう）
- テストの中に文字で書いた SQL や名前は、コンパイラが見ない。流して確かめる
- JPA が書き換えた行を、`JdbcTemplate` の SQL で読む前に、`EntityManager` の `flush()` を呼ぶ（テストの中ではコミットが起きないので、UPDATE が、まだ DB に送られていない事が在る）
- テストのクラスの `@Transactional` は、Service の `@Transactional` の付け忘れを隠す（テストの側のトランザクションが、代わりに包むため）。書き換えの入口を足した時は、アプリを動かして、DB の行を見る
- `@Test` を付け忘れたメソッドは、エラーにならずに、流れないだけになる。テストを足した後は、`Tests run` の数が、足した分だけ増えた事を見る
