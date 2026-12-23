# アーキテクチャ（web）

- 作成: 2026-12-14
- 更新: 2026-12-23（入力フォームの決まりを追記）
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

- フォームの欄と Java の項目は、入れ物のクラス（form-backing object。`dto` に置く）で結ぶ。Controller が入れ物を作って初めの値を入れ、テンプレートは `th:object` と `th:field` で欄に結ぶ（`th:field` が、欄の `id`・`name`・`value` を作る）
- 入れ物は、record でなく、getter と setter の在るクラスにする。record だと、送られた値の型が合わない時（金額に文字など）に入れ物が作られず、打った値を持ったまま同じ画面へ戻せない。画面に渡すだけの値（選択肢の並びなど）は、record でよい
- 入れ物に入れ忘れた値は、エラーにならずに、初めの値（`boolean` なら `false`）のまま画面に出る。Controller で入れた値が、画面のどこに出るかを、画面を開いて確かめる
- 選択肢（マスタ）は、派生クエリ（メソッドの名前から Spring Data が SQL を作る）で読む。名前に書いた項目がエンティティに無い時は、起動で止まる
- 選択肢の文字（「ID : 名前」の形）は Service で作る。テンプレートは、渡された文字を順に出すだけにする
- 支出と収入は、リンクで切り替える（押すと、サーバーが画面を作り直す。JavaScript は使わない）。どちらのフォームかは、入れ物の `income` が持ち、送る時は hidden で運ぶ
- 日付は、`yyyy-MM-dd` の形でやり取りする（`spring.mvc.format.date=iso`）。`type="date"` の欄の `value` が、この形だけを受け付けるため
- 入力の検査は、今はブラウザの側（`required`・`pattern`）だけ。サーバーの側の検査は、登録の処理と一緒に作る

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
