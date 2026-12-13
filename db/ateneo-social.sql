-- ------------------------------------------------------------------------------------------------------------------------------
-- Ateneo social persistence (plan 02). MANUAL installation: run once with psql, e.g.
--     psql -d <database> -f db/ateneo-social.sql
-- Creates only new tables. Requires the existing sequence_id and users table.
-- Not an automatic migration. Do not run on a database that already has these tables.
-- Columns follow the mapping of DemoDBObject (id, name, created, lastmodified, lastmodifieduser, state).
-- state: 1 = ObjectState.EDITION (default of the existing schema).
-- ------------------------------------------------------------------------------------------------------------------------------
BEGIN;
SET client_encoding TO 'UTF8';

CREATE TABLE contentupvote (
    id                  bigint                   NOT NULL DEFAULT nextval('sequence_id'::regclass),
    name                character varying(1024),
    created             timestamp with time zone NOT NULL DEFAULT now(),
    lastmodified        timestamp with time zone NOT NULL DEFAULT now(),
    lastmodifieduser    bigint                   NOT NULL,
    state               integer                  DEFAULT 1,
    contentid           character varying(255)   NOT NULL,
    userid              character varying(255)   NOT NULL,
    CONSTRAINT pk_contentupvote PRIMARY KEY (id),
    CONSTRAINT fk_contentupvote_lastmodifieduser FOREIGN KEY (lastmodifieduser) REFERENCES users(id) ON DELETE RESTRICT,
    CONSTRAINT uq_contentupvote_content_user UNIQUE (contentid, userid)
);

CREATE TABLE contentreaction (
    id                  bigint                   NOT NULL DEFAULT nextval('sequence_id'::regclass),
    name                character varying(1024),
    created             timestamp with time zone NOT NULL DEFAULT now(),
    lastmodified        timestamp with time zone NOT NULL DEFAULT now(),
    lastmodifieduser    bigint                   NOT NULL,
    state               integer                  DEFAULT 1,
    contentid           character varying(255)   NOT NULL,
    userid              character varying(255)   NOT NULL,
    emoji               character varying(32)    NOT NULL,
    CONSTRAINT pk_contentreaction PRIMARY KEY (id),
    CONSTRAINT fk_contentreaction_lastmodifieduser FOREIGN KEY (lastmodifieduser) REFERENCES users(id) ON DELETE RESTRICT,
    CONSTRAINT uq_contentreaction_content_user_emoji UNIQUE (contentid, userid, emoji)
);
CREATE INDEX ix_contentreaction_content_emoji ON contentreaction (contentid, emoji);

CREATE TABLE contentbookmark (
    id                  bigint                   NOT NULL DEFAULT nextval('sequence_id'::regclass),
    name                character varying(1024),
    created             timestamp with time zone NOT NULL DEFAULT now(),
    lastmodified        timestamp with time zone NOT NULL DEFAULT now(),
    lastmodifieduser    bigint                   NOT NULL,
    state               integer                  DEFAULT 1,
    contentid           character varying(255)   NOT NULL,
    userid              character varying(255)   NOT NULL,
    CONSTRAINT pk_contentbookmark PRIMARY KEY (id),
    CONSTRAINT fk_contentbookmark_lastmodifieduser FOREIGN KEY (lastmodifieduser) REFERENCES users(id) ON DELETE RESTRICT,
    CONSTRAINT uq_contentbookmark_content_user UNIQUE (contentid, userid)
);
CREATE INDEX ix_contentbookmark_userid ON contentbookmark (userid);

CREATE TABLE contentsubscription (
    id                  bigint                   NOT NULL DEFAULT nextval('sequence_id'::regclass),
    name                character varying(1024),
    created             timestamp with time zone NOT NULL DEFAULT now(),
    lastmodified        timestamp with time zone NOT NULL DEFAULT now(),
    lastmodifieduser    bigint                   NOT NULL,
    state               integer                  DEFAULT 1,
    contentid           character varying(255)   NOT NULL,
    userid              character varying(255)   NOT NULL,
    CONSTRAINT pk_contentsubscription PRIMARY KEY (id),
    CONSTRAINT fk_contentsubscription_lastmodifieduser FOREIGN KEY (lastmodifieduser) REFERENCES users(id) ON DELETE RESTRICT,
    CONSTRAINT uq_contentsubscription_content_user UNIQUE (contentid, userid)
);
CREATE INDEX ix_contentsubscription_userid ON contentsubscription (userid);

CREATE TABLE contentmention (
    id                  bigint                   NOT NULL DEFAULT nextval('sequence_id'::regclass),
    name                character varying(1024),
    created             timestamp with time zone NOT NULL DEFAULT now(),
    lastmodified        timestamp with time zone NOT NULL DEFAULT now(),
    lastmodifieduser    bigint                   NOT NULL,
    state               integer                  DEFAULT 1,
    contentid           character varying(255)   NOT NULL,
    mentioneduserid     character varying(255)   NOT NULL,
    CONSTRAINT pk_contentmention PRIMARY KEY (id),
    CONSTRAINT fk_contentmention_lastmodifieduser FOREIGN KEY (lastmodifieduser) REFERENCES users(id) ON DELETE RESTRICT,
    CONSTRAINT uq_contentmention_content_user UNIQUE (contentid, mentioneduserid)
);
CREATE INDEX ix_contentmention_mentioneduserid ON contentmention (mentioneduserid);

COMMIT;
