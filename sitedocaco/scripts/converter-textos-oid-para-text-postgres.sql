-- PostgreSQL: a descrição dos eventos e o conteúdo dos informes eram criados como oid (large object).
-- Só é preciso em bancos PostgreSQL criados antes dessa correção; no MySQL nada muda.
-- Rode com a aplicação parada, ANTES de subir a versão nova. O texto é copiado para a coluna nova e o
-- large object antigo é apagado. Tudo acontece numa transação: se algo falhar, nada muda.
BEGIN;

ALTER TABLE event ADD COLUMN description_text text;
UPDATE event SET description_text = convert_from(lo_get(description), 'UTF8') WHERE description IS NOT NULL;
SELECT count(lo_unlink(description)) FROM event WHERE description IS NOT NULL;
ALTER TABLE event DROP COLUMN description;
ALTER TABLE event RENAME COLUMN description_text TO description;

ALTER TABLE bulletin ADD COLUMN content_text text;
UPDATE bulletin SET content_text = convert_from(lo_get(content), 'UTF8') WHERE content IS NOT NULL;
SELECT count(lo_unlink(content)) FROM bulletin WHERE content IS NOT NULL;
ALTER TABLE bulletin DROP COLUMN content;
ALTER TABLE bulletin RENAME COLUMN content_text TO content;

COMMIT;
