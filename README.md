# sumset — Household Finance Data Platform

家庭の財務データを記録・検証・集計・配信する、個人運用の小さなデータ基盤。ChatGPT 貼り付け製だった旧版（kakeibo / kakeibo_batch）を設計から自力で作り直しています。

## 設計文書

- [DB 再設計ノート](docs/db_redesign_notes.md): 旧版のスキーマの棚卸し（Before）と、R1 で作る 6 テーブルの設計方針・ER 図
- [ADR](docs/adr/): 設計判断の記録

## 開発 DB の起動

PostgreSQL 17 を Docker で動かします。ホストの localhost:15432 で待ち受けます。

```bash
cp .env.example .env    # POSTGRES_PASSWORD を書き換える
docker compose up -d
docker compose ps    # STATUS(healthy) を確認
psql -h localhost -p 15432 -U sumset -d sumset
```

止めるときは `docker compose down`。データは Docker の volume に残ります。

## DB の作成（migrations）

`db/migrations/` の SQL を番号順に psql で適用します。`-1` は 1 ファイルを 1 トランザクションで流す指定（途中で失敗すれば全部戻る）、`-v ON_ERROR_STOP=1` は最初のエラーで止める指定です。一度適用したファイルは書き換えず、変更は次の番号のファイルで行います。

```bash
psql -h localhost -p 15432 -U sumset -d sumset -v ON_ERROR_STOP=1 -1 -f db/migrations/001_initial_schema.sql
psql -h localhost -p 15432 -U sumset -d sumset -f db/checks/fk_types.sql    # 外部キーの型が参照先と一致するか検査（type_matches がすべて t）
```

やり直すときは DB を空にしてから再適用します（消えるのは sumset データベースの中身だけ）。

```bash
dropdb -h localhost -p 15432 -U sumset sumset && createdb -h localhost -p 15432 -U sumset sumset
```
