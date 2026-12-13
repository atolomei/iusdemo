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

CREATE TABLE contenthighlight (
    id                  bigint                   NOT NULL DEFAULT nextval('sequence_id'::regclass),
    name                character varying(1024),
    created             timestamp with time zone NOT NULL DEFAULT now(),
    lastmodified        timestamp with time zone NOT NULL DEFAULT now(),
    lastmodifieduser    bigint                   NOT NULL,
    state               integer                  DEFAULT 1,
    contentid           character varying(255)   NOT NULL,
    kind                character varying(32)    NOT NULL,
    userid              character varying(255)   NOT NULL,
    CONSTRAINT pk_contenthighlight PRIMARY KEY (id),
    CONSTRAINT fk_contenthighlight_lastmodifieduser FOREIGN KEY (lastmodifieduser) REFERENCES users(id) ON DELETE RESTRICT,
    CONSTRAINT ck_contenthighlight_kind CHECK (kind IN ('ADMIN', 'POST_AUTHOR')),
    CONSTRAINT uq_contenthighlight_content_kind UNIQUE (contentid, kind)
);
CREATE INDEX ix_contenthighlight_contentid ON contenthighlight (contentid);

COMMIT;
