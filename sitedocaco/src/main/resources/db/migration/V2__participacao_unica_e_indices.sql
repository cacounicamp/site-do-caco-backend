-- 1. Uma participação por pessoa e evento. Cliques simultâneos gravavam linhas repetidas, e o evento passava a dar
--    erro para aquela pessoa. Das repetidas fica a mais recente.
DELETE FROM user_event
WHERE id IN (SELECT id
             FROM (SELECT id, row_number() OVER (PARTITION BY user_id, event_id ORDER BY saved_at DESC NULLS LAST, id) AS position
                   FROM user_event) ranked
             WHERE position > 1);

ALTER TABLE user_event ADD CONSTRAINT uk_user_event_user_event UNIQUE (user_id, event_id);

-- 2. O PostgreSQL não cria índice para chave estrangeira: listar ou excluir percorria a tabela inteira.
CREATE INDEX idx_user_event_event ON user_event (event_id);
CREATE INDEX idx_event_start ON event (start_date);
CREATE INDEX idx_event_location ON event (location_id);
CREATE INDEX idx_gallery_item_event_status ON event_gallery_item (event_id, status);
CREATE INDEX idx_gallery_item_status_created ON event_gallery_item (status, created_at);
CREATE INDEX idx_gallery_item_uploaded_by ON event_gallery_item (uploaded_by_id);
CREATE INDEX idx_gallery_report_reporter ON gallery_report (reporter_id);
CREATE INDEX idx_exam_subject ON exam (subject_code);
CREATE INDEX idx_exam_professor ON exam (professor_id);
CREATE INDEX idx_exam_type ON exam (type_id);
CREATE INDEX idx_exam_file_hash ON exam (file_hash);
CREATE INDEX idx_exam_report_exam_status ON exam_report (exam_id, status);
CREATE INDEX idx_exam_report_reporter ON exam_report (reporter_id);
CREATE INDEX idx_exam_submission_file_hash ON exam_submission (file_hash);
CREATE INDEX idx_bulletin_author ON bulletin (author_id);
CREATE INDEX idx_bulletin_publish_date ON bulletin (publish_date);
CREATE INDEX idx_sticker_origin_event ON sticker (origin_event_id);
CREATE INDEX idx_redemption_code_sticker ON redemption_code (sticker_id);

-- 3. O Hibernate criou um CHECK com os valores de cada enum e nunca o atualiza: um papel ou status novo seria recusado
--    pelo banco. Quem garante os valores é o enum em Java.
ALTER TABLE event DROP CONSTRAINT IF EXISTS event_importance_check;
ALTER TABLE event_gallery_item DROP CONSTRAINT IF EXISTS event_gallery_item_status_check;
ALTER TABLE event_gallery_item DROP CONSTRAINT IF EXISTS event_gallery_item_type_check;
ALTER TABLE exam_report DROP CONSTRAINT IF EXISTS exam_report_kind_check;
ALTER TABLE exam_report DROP CONSTRAINT IF EXISTS exam_report_reason_check;
ALTER TABLE exam_report DROP CONSTRAINT IF EXISTS exam_report_status_check;
ALTER TABLE user_event DROP CONSTRAINT IF EXISTS user_event_status_check;
ALTER TABLE user_profile DROP CONSTRAINT IF EXISTS user_profile_course_check;
ALTER TABLE users DROP CONSTRAINT IF EXISTS users_role_check;
ALTER TABLE warning DROP CONSTRAINT IF EXISTS warning_severity_level_check;
ALTER TABLE whatsapp_group DROP CONSTRAINT IF EXISTS whatsapp_group_course_check;
