-- Transforma o antigo enum "exam.type" em registros da tabela "exam_type" (MySQL 8).
--
-- Quando rodar: UMA vez, depois de subir a versão nova (o Hibernate cria "exam_type" e "exam.type_id"
-- na subida, mas não move os dados). Faça um backup antes.

START TRANSACTION;

INSERT IGNORE INTO exam_type (id, name, display_order)
VALUES (UUID_TO_BIN(UUID()), 'P1', 1),
       (UUID_TO_BIN(UUID()), 'P2', 2),
       (UUID_TO_BIN(UUID()), 'P3', 3),
       (UUID_TO_BIN(UUID()), 'Exame', 4),
       (UUID_TO_BIN(UUID()), 'Testinho', 5),
       (UUID_TO_BIN(UUID()), 'Sub', 6),
       (UUID_TO_BIN(UUID()), 'Outros', 7);

UPDATE exam e
    JOIN exam_type t ON UPPER(t.name) = CAST(e.type AS CHAR)
SET e.type_id = t.id
WHERE e.type_id IS NULL;

COMMIT;

-- Deve retornar 0. Depois de conferir as provas no site, remova a coluna antiga.
SELECT COUNT(*) AS provas_sem_tipo FROM exam WHERE type_id IS NULL;
-- ALTER TABLE exam DROP COLUMN type;
