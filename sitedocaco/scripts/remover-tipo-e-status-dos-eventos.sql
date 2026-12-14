-- O tipo do evento deixou de existir e o status passou a ser calculado pelas datas (MySQL 8).
--
-- Opcional: a aplicação nova ignora as duas colunas. Rode depois de conferir a versão nova no ar,
-- com backup, porque os valores antigos são apagados.

ALTER TABLE event DROP COLUMN type, DROP COLUMN status;
