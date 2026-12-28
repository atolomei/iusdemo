-- ------------------------------------------------------------------------------------------------------------------------------
-- Ateneo social persistence, part 2: highlights. MANUAL installation: run once with psql, e.g.
--     psql -d <database> -f db/ateneo-social-2.sql
-- Requires ateneo-social.sql (sequence_id and users table). Not an automatic migration.
-- Single table for posts (discussions) and responses: contentid is the canonical KBEE id of the post/response.
-- kind: 'ADMIN' (highlighted by an admin) | 'POST_AUTHOR' (highlighted by the author of the post, responses only).
-- userid: external KBEE id of the user that highlighted. At most one row per (contentid, kind).
-- ------------------------------------------------------------------------------------------------------------------------------
BEGIN;
SET client_encoding TO 'UTF8';




alter table serverconfig add column defaultPassword character varying(256);

alter table users add column responseNotifications boolean default false;


CREATE SEQUENCE public.sequence_notification_id
    START WITH 100
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;
    

create table notification   (
	id                  bigint                   primary key DEFAULT nextval('sequence_notification_id'::regclass),
    metadata		    jsonb,
    created             timestamp with time zone NOT NULL DEFAULT now(),
    lastmodified        timestamp with time zone NOT NULL DEFAULT now(),
    lastmodifieduser    bigint                   references users(id) on delete cascade,
    state               integer                  DEFAULT 1
);


alter table notification add column ntype character varying(32);
alter table notification add column status character varying(32);
alter table notification add column attempts integer;
alter table notification add column  nextAttemptAt  timestamp with time zone;
alter table notification add column lastError character varying(2048);


ALTER TABLE query ADD COLUMN IF NOT EXISTS subjectid VARCHAR(32);
ALTER TABLE query ADD COLUMN IF NOT EXISTS juezid    VARCHAR(32);
ALTER TABLE query ADD COLUMN IF NOT EXISTS daterangekey VARCHAR(8);

ALTER TABLE userpreferences ADD COLUMN IF NOT EXISTS recentjudges TEXT;

alter table userpreferences add column name character varying(256);
alter table userpreferences add column state integer default 1;

ALTER TABLE query ADD COLUMN IF NOT EXISTS daterangekey VARCHAR(8);

 
LTER TABLE documentanalyze ADD COLUMN IF NOT EXISTS llm varchar(64);

-- existing rows were generated with the previous default llm (Settings "llm", default openrouter)
UPDATE documentanalyze SET llm = 'openai' WHERE llm IS NULL;

CREATE INDEX IF NOT EXISTS idx_documentanalyze_doc_question_llm
    ON documentanalyze (rag_document_id, question, llm, created DESC);


    alter table documentanalyze add column model character varying(54);
    
    alter table serverconfig add column if not exists discussionGroupsEnabled boolean default true;
    alter table serverconfig add column if not exists llmdefault character varying(256) default 'qwen';
    
    
COMMIT;
