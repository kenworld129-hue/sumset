-- 外部キー列の型が、参照先の列の型と一致するかを pg_catalog から検査する
-- 実行: psql -h localhost -p 15432 -U sumset001 -d sumset -f db/checks/fk_types.sql
-- 合格: 外部キーの本数分の行がでて (001_initial_schema.sql では 7 本) 、type_matches がすべて t
-- 前提: 外部キーはすべて単一列 (conkey[1] / confkey[1] だけを見る)
SELECT
    con.conname                              AS constraint_name,
    src.relname || '.' || sa.attname         AS referencing,
    format_type(sa.atttypid, sa.atttypmod)   AS referencing_type,
    dst.relname || '.' || da.attname         AS referenced,
    format_type(da.atttypid, da.atttypmod)   AS referenced_type,
    sa.atttypid = da.atttypid                AS type_matches
FROM pg_constraint con
JOIN pg_class     src ON src.oid = con.conrelid
JOIN pg_class     dst ON dst.oid = con.confrelid
JOIN pg_attribute sa  ON sa.attrelid = con.conrelid  AND sa.attnum = con.conkey[1]
JOIN pg_attribute da  ON da.attrelid = con.confrelid AND da.attnum = con.confkey[1]
WHERE con.contype = 'f'
ORDER BY src.relname, con.conname;
