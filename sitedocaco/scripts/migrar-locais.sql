-- Copia os locais que estavam dentro de "event" para a tabela "location" (MySQL 8).
--
-- Quando rodar: UMA vez, depois de subir a versão nova (o Hibernate cria "location" e
-- "event.location_id" na subida, mas não move os dados). Faça um backup antes.

START TRANSACTION;

INSERT INTO location (id, name, location_url)
SELECT UUID_TO_BIN(UUID()), name, location_url
FROM (SELECT DISTINCT COALESCE(NULLIF(TRIM(location), ''), 'Local sem nome') AS name,
                      NULLIF(location_url, '') AS location_url
      FROM event
      WHERE NULLIF(TRIM(location), '') IS NOT NULL
         OR NULLIF(location_url, '') IS NOT NULL) AS antigos;

UPDATE event e
    JOIN location l
        ON l.name = COALESCE(NULLIF(TRIM(e.location), ''), 'Local sem nome')
        AND l.location_url <=> NULLIF(e.location_url, '')
SET e.location_id = l.id
WHERE NULLIF(TRIM(e.location), '') IS NOT NULL
   OR NULLIF(e.location_url, '') IS NOT NULL;

COMMIT;

-- Depois de conferir os eventos no site, remova as colunas antigas:
-- ALTER TABLE event DROP COLUMN location, DROP COLUMN location_url;
