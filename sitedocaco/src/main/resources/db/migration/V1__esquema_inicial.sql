-- O esquema como o Hibernate o criava (ddl-auto=update) antes do Flyway. Bancos que já existiam são marcados como
-- "versão 1" sem executar este arquivo (spring.flyway.baseline-*); ele só roda em bancos vazios.
-- Não edite: mudanças vão em arquivos novos, V<próximo número>__descricao.sql.

CREATE TABLE banner (
    id uuid NOT NULL,
    active boolean,
    display_order integer,
    image_url varchar(255),
    target_link varchar(255),
    title varchar(255)
);

CREATE TABLE blocked_file (
    hash varchar(64) NOT NULL,
    blocked_at timestamp(6)
);

CREATE TABLE bulletin (
    id uuid NOT NULL,
    content text,
    publish_date timestamp(6),
    slug varchar(255) NOT NULL,
    summary varchar(255),
    title varchar(255) NOT NULL,
    author_id uuid
);

CREATE TABLE event (
    id uuid NOT NULL,
    cover_image varchar(255),
    description text,
    end_date timestamp(6),
    importance varchar(255),
    slug varchar(255) NOT NULL,
    start_date timestamp(6),
    title varchar(255),
    location_id uuid,
    CONSTRAINT event_importance_check CHECK (importance IN ('MAJOR', 'MINOR'))
);

CREATE TABLE event_gallery_item (
    id uuid NOT NULL,
    anonymous boolean DEFAULT false NOT NULL,
    caption text,
    created_at timestamp(6),
    failure_reason varchar(255),
    media_url varchar(255),
    private_key varchar(255),
    private_thumbnail_key varchar(255),
    status varchar(20) DEFAULT 'APPROVED' NOT NULL,
    thumbnail_url varchar(255),
    type varchar(255),
    upload_size_bytes bigint,
    event_id uuid,
    uploaded_by_id uuid,
    CONSTRAINT event_gallery_item_status_check CHECK (status IN ('UPLOADING', 'PROCESSING', 'PENDING', 'APPROVED', 'REJECTED', 'FAILED')),
    CONSTRAINT event_gallery_item_type_check CHECK (type IN ('IMAGE', 'VIDEO'))
);

CREATE TABLE exam (
    id uuid NOT NULL,
    file_hash varchar(64),
    file_url varchar(255) NOT NULL,
    year integer,
    professor_id uuid,
    subject_code varchar(255) NOT NULL,
    type_id uuid
);

CREATE TABLE exam_report (
    id uuid NOT NULL,
    created_at timestamp(6),
    exam_id uuid NOT NULL,
    exam_title varchar(255) NOT NULL,
    explanation varchar(1000) NOT NULL,
    kind varchar(255) NOT NULL,
    new_professor_name varchar(255),
    new_subject_code varchar(255),
    new_subject_name varchar(255),
    new_type_name varchar(255),
    no_professor boolean NOT NULL,
    no_year boolean NOT NULL,
    professor_id uuid,
    reason varchar(255),
    resolved_at timestamp(6),
    response varchar(500),
    status varchar(255) NOT NULL,
    subject_code varchar(255),
    type_id uuid,
    year integer,
    reporter_id uuid NOT NULL,
    CONSTRAINT exam_report_kind_check CHECK (kind IN ('CORRECTION', 'REMOVAL')),
    CONSTRAINT exam_report_reason_check CHECK (reason IN ('PERSONAL_DATA', 'COPYRIGHT', 'WRONG_FILE', 'DUPLICATE', 'OTHER')),
    CONSTRAINT exam_report_status_check CHECK (status IN ('OPEN', 'RESOLVED', 'DISMISSED'))
);

CREATE TABLE exam_submission (
    id uuid NOT NULL,
    file_hash varchar(64) NOT NULL,
    file_key varchar(255) NOT NULL,
    new_professor_name varchar(255),
    new_subject_code varchar(255),
    new_subject_name varchar(255),
    new_type_name varchar(255),
    note varchar(500),
    professor_id uuid,
    subject_code varchar(255),
    submitted_on date NOT NULL,
    type_id uuid,
    year integer
);

CREATE TABLE exam_submission_quota (
    id varchar(255) NOT NULL,
    count integer NOT NULL,
    day date NOT NULL
);

CREATE TABLE exam_type (
    id uuid NOT NULL,
    display_order integer NOT NULL,
    name varchar(60) NOT NULL
);

CREATE TABLE form (
    id uuid NOT NULL,
    allow_edit_after_submit boolean NOT NULL,
    allow_multiple_submissions boolean NOT NULL,
    created_at timestamp(6),
    description varchar(1000),
    max_submissions_per_user integer,
    name varchar(150) NOT NULL,
    slug varchar(80) NOT NULL,
    status varchar(10) NOT NULL,
    updated_at timestamp(6),
    CONSTRAINT form_status_check CHECK (status IN ('DRAFT', 'OPEN', 'CLOSED'))
);

CREATE TABLE form_answer (
    id uuid NOT NULL,
    file_name varchar(255),
    file_url varchar(1024),
    text_value varchar(2000),
    question_id uuid NOT NULL,
    submission_id uuid NOT NULL
);

CREATE TABLE form_answer_option (
    id uuid NOT NULL,
    free_text varchar(200),
    answer_id uuid NOT NULL,
    option_id uuid NOT NULL
);

CREATE TABLE form_option (
    id uuid NOT NULL,
    active boolean NOT NULL,
    allows_free_text boolean NOT NULL,
    code varchar(60) NOT NULL,
    display_order integer NOT NULL,
    label varchar(150) NOT NULL,
    option_set_id uuid NOT NULL
);

CREATE TABLE form_option_set (
    id uuid NOT NULL,
    name varchar(120) NOT NULL,
    slug varchar(60) NOT NULL
);

CREATE TABLE form_question (
    id uuid NOT NULL,
    active boolean NOT NULL,
    code varchar(60) NOT NULL,
    display_order integer NOT NULL,
    help_text varchar(500),
    max_file_size_bytes integer,
    max_value integer,
    min_value integer,
    prompt varchar(300) NOT NULL,
    required boolean NOT NULL,
    section varchar(60),
    text_format varchar(10),
    type varchar(20) NOT NULL,
    form_id uuid NOT NULL,
    option_set_id uuid,
    show_if_option_id uuid,
    show_if_question_id uuid,
    CONSTRAINT form_question_text_format_check CHECK (text_format IN ('INTEGER', 'EMAIL')),
    CONSTRAINT form_question_type_check CHECK (type IN ('TEXT', 'LONG_TEXT', 'SINGLE_CHOICE', 'MULTIPLE_CHOICE', 'FILE'))
);

CREATE TABLE form_question_allowed_extension (
    question_id uuid NOT NULL,
    extension varchar(10) NOT NULL
);

CREATE TABLE form_submission (
    id uuid NOT NULL,
    created_at timestamp(6),
    submitted_at timestamp(6),
    updated_at timestamp(6),
    form_id uuid NOT NULL,
    user_id uuid NOT NULL
);

CREATE TABLE gallery_report (
    id uuid NOT NULL,
    created_at timestamp(6),
    reason varchar(1000) NOT NULL,
    item_id uuid NOT NULL,
    reporter_id uuid NOT NULL
);

CREATE TABLE location (
    id uuid NOT NULL,
    address varchar(500),
    location_url varchar(1000),
    name varchar(255) NOT NULL
);

CREATE TABLE professor (
    id uuid NOT NULL,
    name varchar(255) NOT NULL
);

CREATE TABLE redemption_code (
    code varchar(12) NOT NULL,
    created_at timestamp(6) NOT NULL,
    expires_at timestamp(6),
    is_one_time_use boolean NOT NULL,
    is_used boolean NOT NULL,
    used_at timestamp(6),
    version bigint,
    sticker_id uuid NOT NULL
);

CREATE TABLE sticker (
    id uuid NOT NULL,
    created_at timestamp(6) NOT NULL,
    description varchar(600),
    image_url varchar(255) NOT NULL,
    name varchar(255) NOT NULL,
    origin_event_id uuid
);

CREATE TABLE subject (
    subject_code varchar(255) NOT NULL,
    name varchar(255) NOT NULL
);

CREATE TABLE user_event (
    id uuid NOT NULL,
    saved_at timestamp(6),
    status varchar(255),
    event_id uuid NOT NULL,
    user_id uuid NOT NULL,
    CONSTRAINT user_event_status_check CHECK (status IN ('INTERESTED', 'GOING', 'NOT_GOING'))
);

CREATE TABLE user_profile (
    id uuid NOT NULL,
    course varchar(255) NOT NULL,
    created_at timestamp(6),
    entry_year integer NOT NULL,
    other_course_name varchar(50),
    user_id uuid NOT NULL,
    CONSTRAINT user_profile_course_check CHECK (course IN ('CIENCIAS_DA_COMPUTACAO', 'ENGENHARIA_DA_COMPUTACAO', 'OUTRO'))
);

CREATE TABLE user_sticker (
    id uuid NOT NULL,
    obtained_at timestamp(6) NOT NULL,
    sticker_id uuid NOT NULL,
    user_id uuid NOT NULL
);

CREATE TABLE users (
    id uuid NOT NULL,
    avatar_url varchar(255),
    created_at timestamp(6),
    email varchar(255) NOT NULL,
    role varchar(255),
    suspended boolean NOT NULL,
    username varchar(50) NOT NULL,
    CONSTRAINT users_role_check CHECK (role IN ('STUDENT', 'EDITOR', 'ADMIN', 'SUPER_ADMIN'))
);

CREATE TABLE warning (
    id uuid NOT NULL,
    expires_at timestamp(6) NOT NULL,
    markdown_text text NOT NULL,
    severity_level varchar(255),
    starts_at timestamp(6) NOT NULL,
    CONSTRAINT warning_severity_level_check CHECK (severity_level IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL'))
);

CREATE TABLE whatsapp_group (
    id uuid NOT NULL,
    course varchar(255) NOT NULL,
    created_at timestamp(6),
    entry_year integer NOT NULL,
    updated_at timestamp(6),
    whatsapp_link varchar(512) NOT NULL,
    CONSTRAINT whatsapp_group_course_check CHECK (course IN ('CIENCIAS_DA_COMPUTACAO', 'ENGENHARIA_DA_COMPUTACAO', 'OUTRO'))
);

ALTER TABLE banner ADD CONSTRAINT banner_pkey PRIMARY KEY (id);

ALTER TABLE blocked_file ADD CONSTRAINT blocked_file_pkey PRIMARY KEY (hash);

ALTER TABLE bulletin ADD CONSTRAINT bulletin_pkey PRIMARY KEY (id);

ALTER TABLE event_gallery_item ADD CONSTRAINT event_gallery_item_pkey PRIMARY KEY (id);

ALTER TABLE event ADD CONSTRAINT event_pkey PRIMARY KEY (id);

ALTER TABLE exam ADD CONSTRAINT exam_pkey PRIMARY KEY (id);

ALTER TABLE exam_report ADD CONSTRAINT exam_report_pkey PRIMARY KEY (id);

ALTER TABLE exam_submission ADD CONSTRAINT exam_submission_pkey PRIMARY KEY (id);

ALTER TABLE exam_submission_quota ADD CONSTRAINT exam_submission_quota_pkey PRIMARY KEY (id);

ALTER TABLE exam_type ADD CONSTRAINT exam_type_pkey PRIMARY KEY (id);

ALTER TABLE form_answer_option ADD CONSTRAINT form_answer_option_pkey PRIMARY KEY (id);

ALTER TABLE form_answer ADD CONSTRAINT form_answer_pkey PRIMARY KEY (id);

ALTER TABLE form_option ADD CONSTRAINT form_option_pkey PRIMARY KEY (id);

ALTER TABLE form_option_set ADD CONSTRAINT form_option_set_pkey PRIMARY KEY (id);

ALTER TABLE form ADD CONSTRAINT form_pkey PRIMARY KEY (id);

ALTER TABLE form_question_allowed_extension ADD CONSTRAINT form_question_allowed_extension_pkey PRIMARY KEY (question_id, extension);

ALTER TABLE form_question ADD CONSTRAINT form_question_pkey PRIMARY KEY (id);

ALTER TABLE form_submission ADD CONSTRAINT form_submission_pkey PRIMARY KEY (id);

ALTER TABLE gallery_report ADD CONSTRAINT gallery_report_pkey PRIMARY KEY (id);

ALTER TABLE location ADD CONSTRAINT location_pkey PRIMARY KEY (id);

ALTER TABLE professor ADD CONSTRAINT professor_pkey PRIMARY KEY (id);

ALTER TABLE redemption_code ADD CONSTRAINT redemption_code_pkey PRIMARY KEY (code);

ALTER TABLE sticker ADD CONSTRAINT sticker_pkey PRIMARY KEY (id);

ALTER TABLE subject ADD CONSTRAINT subject_pkey PRIMARY KEY (subject_code);

ALTER TABLE users ADD CONSTRAINT uk6dotkott2kjsp8vw4d0m25fb7 UNIQUE (email);

ALTER TABLE sticker ADD CONSTRAINT uk85tgbfifff4xea39c5j8xe6yt UNIQUE (name);

ALTER TABLE form_answer_option ADD CONSTRAINT uk_form_answer_option_answer_option UNIQUE (answer_id, option_id);

ALTER TABLE form_answer ADD CONSTRAINT uk_form_answer_submission_question UNIQUE (submission_id, question_id);

ALTER TABLE form_option ADD CONSTRAINT uk_form_option_set_code UNIQUE (option_set_id, code);

ALTER TABLE form_option_set ADD CONSTRAINT uk_form_option_set_slug UNIQUE (slug);

ALTER TABLE form_question ADD CONSTRAINT uk_form_question_form_code UNIQUE (form_id, code);

ALTER TABLE form ADD CONSTRAINT uk_form_slug UNIQUE (slug);

ALTER TABLE user_sticker ADD CONSTRAINT uk_user_sticker_user_sticker UNIQUE (user_id, sticker_id);

ALTER TABLE gallery_report ADD CONSTRAINT uke39eqs9cvxbbyuna59iywox3 UNIQUE (item_id, reporter_id);

ALTER TABLE user_profile ADD CONSTRAINT ukebc21hy5j7scdvcjt0jy6xxrv UNIQUE (user_id);

ALTER TABLE whatsapp_group ADD CONSTRAINT ukgde9e7bt0o4u9713ve6fc4c74 UNIQUE (course, entry_year);

ALTER TABLE exam_type ADD CONSTRAINT ukgksn550gjdnp9pugu1yinnd1i UNIQUE (name);

ALTER TABLE bulletin ADD CONSTRAINT uki9j64k4wb2pvhxar1lujom1ej UNIQUE (slug);

ALTER TABLE event ADD CONSTRAINT ukppgu97swfvbahnquygsqbrupa UNIQUE (slug);

ALTER TABLE professor ADD CONSTRAINT uktrxml995ewnhr753t0ugihprv UNIQUE (name);

ALTER TABLE user_event ADD CONSTRAINT user_event_pkey PRIMARY KEY (id);

ALTER TABLE user_profile ADD CONSTRAINT user_profile_pkey PRIMARY KEY (id);

ALTER TABLE user_sticker ADD CONSTRAINT user_sticker_pkey PRIMARY KEY (id);

ALTER TABLE users ADD CONSTRAINT users_pkey PRIMARY KEY (id);

ALTER TABLE warning ADD CONSTRAINT warning_pkey PRIMARY KEY (id);

ALTER TABLE whatsapp_group ADD CONSTRAINT whatsapp_group_pkey PRIMARY KEY (id);

CREATE INDEX idx_user_sticker_sticker ON user_sticker (sticker_id);

CREATE INDEX idx_user_sticker_user ON user_sticker (user_id);

ALTER TABLE form_option ADD CONSTRAINT fk3vqlc05sk6bfxlcs3kd1hs8bt FOREIGN KEY (option_set_id) REFERENCES form_option_set(id);

ALTER TABLE form_question_allowed_extension ADD CONSTRAINT fk4uxf0xa2v2tubmoqdec7ejwnr FOREIGN KEY (question_id) REFERENCES form_question(id);

ALTER TABLE exam ADD CONSTRAINT fk54ge0px8gv4a8a95t366e3n3y FOREIGN KEY (type_id) REFERENCES exam_type(id);

ALTER TABLE sticker ADD CONSTRAINT fk5hyqnid6dtt10c7e3i8exfg4u FOREIGN KEY (origin_event_id) REFERENCES event(id);

ALTER TABLE event_gallery_item ADD CONSTRAINT fk7xlhchgguvam2qqalatmcablx FOREIGN KEY (event_id) REFERENCES event(id);

ALTER TABLE event_gallery_item ADD CONSTRAINT fkannwgtopf0uvncp1253xoxdai FOREIGN KEY (uploaded_by_id) REFERENCES users(id);

ALTER TABLE form_submission ADD CONSTRAINT fkb6fohkg2i9d6a5dd5c1thw005 FOREIGN KEY (user_id) REFERENCES users(id);

ALTER TABLE event ADD CONSTRAINT fkbb6c0h5nhs5og47iem617ehrl FOREIGN KEY (location_id) REFERENCES location(id);

ALTER TABLE exam ADD CONSTRAINT fkbxumcfc3b14fou5w37aka0oqs FOREIGN KEY (subject_code) REFERENCES subject(subject_code);

ALTER TABLE exam ADD CONSTRAINT fkeglmy3nn07nhivwykhftddfwe FOREIGN KEY (professor_id) REFERENCES professor(id);

ALTER TABLE user_sticker ADD CONSTRAINT fkffamd5pfop9f904r60ebwgfsd FOREIGN KEY (user_id) REFERENCES users(id);

ALTER TABLE user_sticker ADD CONSTRAINT fkgevnax5kbxt1eld5hemx32nk3 FOREIGN KEY (sticker_id) REFERENCES sticker(id);

ALTER TABLE redemption_code ADD CONSTRAINT fkh2kbkhc08v60wpwd78uy3vl60 FOREIGN KEY (sticker_id) REFERENCES sticker(id);

ALTER TABLE form_answer ADD CONSTRAINT fkh8yxfyqe2oiabl2uy44ojncuv FOREIGN KEY (question_id) REFERENCES form_question(id);

ALTER TABLE form_question ADD CONSTRAINT fkimi4s3jbaxl7glu4m9ml41h9x FOREIGN KEY (form_id) REFERENCES form(id);

ALTER TABLE user_event ADD CONSTRAINT fkk4yivyy0xvsm1l9kupdggqd2r FOREIGN KEY (user_id) REFERENCES users(id);

ALTER TABLE form_question ADD CONSTRAINT fkkgerw2y5fhrh9rmvcuhrq79qk FOREIGN KEY (show_if_option_id) REFERENCES form_option(id);

ALTER TABLE form_answer_option ADD CONSTRAINT fkkujjd9jl3jhswjhjwfrje2snn FOREIGN KEY (option_id) REFERENCES form_option(id);

ALTER TABLE bulletin ADD CONSTRAINT fkl8j59k2tw7cu1ofi0cleruemv FOREIGN KEY (author_id) REFERENCES users(id);

ALTER TABLE gallery_report ADD CONSTRAINT fkljt22hdr0tya52i3ka13qgc11 FOREIGN KEY (reporter_id) REFERENCES users(id);

ALTER TABLE gallery_report ADD CONSTRAINT fkph77656bnej7phuvl4b0kjak FOREIGN KEY (item_id) REFERENCES event_gallery_item(id);

ALTER TABLE form_question ADD CONSTRAINT fkq6je4dty9g25kaun2uxsin2mb FOREIGN KEY (show_if_question_id) REFERENCES form_question(id);

ALTER TABLE form_answer_option ADD CONSTRAINT fkr3iah49779ewk5au5nr4y4igu FOREIGN KEY (answer_id) REFERENCES form_answer(id);

ALTER TABLE form_question ADD CONSTRAINT fkrsrdmeosrya3i6ebe261o848h FOREIGN KEY (option_set_id) REFERENCES form_option_set(id);

ALTER TABLE form_submission ADD CONSTRAINT fks1mua9sngjjjxss662bpwpoe9 FOREIGN KEY (form_id) REFERENCES form(id);

ALTER TABLE exam_report ADD CONSTRAINT fkshiq7ti7wsdbhq7e3gfr5a8kq FOREIGN KEY (reporter_id) REFERENCES users(id);

ALTER TABLE user_event ADD CONSTRAINT fkspe8srtv69gubpphvrnd7wekt FOREIGN KEY (event_id) REFERENCES event(id);

ALTER TABLE form_answer ADD CONSTRAINT fkt7qr8w50kl4l0dg8mh1o458xr FOREIGN KEY (submission_id) REFERENCES form_submission(id);

ALTER TABLE user_profile ADD CONSTRAINT fkuganfwvnbll4kn2a3jeyxtyi FOREIGN KEY (user_id) REFERENCES users(id);
