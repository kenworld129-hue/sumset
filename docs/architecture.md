# アーキテクチャ（web）

- 作成: 2026-12-14
- 対象: `web/`（Spring Boot のアプリ）
- 位置づけ: リクエストが画面になって返るまでの流れと、パッケージ（層）の分け方を残す。コードの構成を変えた時に、一緒に更新する

## 1. リクエストの流れ

ブラウザからのリクエスト 1 回が、画面になって返るまでの流れ。確認用の画面 `/hello` を例にする（本物の画面が出来たら、例を差し替える）。

1. ブラウザが `GET /hello` を送る
2. Spring の受付役（`DispatcherServlet`）がリクエストを受け、`@GetMapping("/hello")` の付いた Controller のメソッドを呼ぶ
3. メソッドが、画面に出す値を `Model` に入れ、画面の名前（`"hello"`）を返す
4. Thymeleaf が `templates/hello.html`（`web/src/main/resources/templates/` の下）を読み、`th:` の付いた所を `Model` の値に置き換える
5. 出来上がった HTML が、ブラウザに返る

2〜4 は、すべてサーバー（このアプリ）の中で起きる。ブラウザに届くのは置き換えの済んだ HTML だけで、`th:` の属性も `Model` も届かない。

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

## 3. 層を分ける理由

クラスを責務ごとの層に分けることで、変更に柔軟に対応できるようになる。
