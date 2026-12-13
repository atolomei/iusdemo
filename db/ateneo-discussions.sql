-- ------------------------------------------------------------------------------------------------------------------------------
-- Ateneo discussions persistence on PostgreSQL (TEMPORARY, until the KBEE Server API is operational).
-- MANUAL installation: run once with psql, e.g.
--     psql -d <database> -f db/ateneo-discussions.sql
-- Requires ateneo-social.sql (sequence_id) and the users table. Not an automatic migration.
-- Run it BEFORE starting the application version that maps the new User columns (kbeeid, ...).
--
-- 1) users: hooks for the future mapping to KBEE Server users (additive, nullable).
-- 2) discussiongroup / discussiongroupmember / discussionpost / discussionresource / discussionreference.
--    kbeeid: id used by the application (a KBEE id when the KBEE API is connected).
--    All user references are FKs to users(id) (never the KBEE id).
-- ------------------------------------------------------------------------------------------------------------------------------
BEGIN;
SET client_encoding TO 'UTF8';

-- 1) users ------------------------------------------------------------------------------------------------------------------
ALTER TABLE users ADD COLUMN kbeeid        character varying(255);
ALTER TABLE users ADD COLUMN kbeesource    character varying(16);
ALTER TABLE users ADD COLUMN kbeesyncedat  timestamp with time zone;
ALTER TABLE users ADD COLUMN kbeeroles     character varying(1024);
CREATE UNIQUE INDEX uq_users_kbeeid ON users (kbeeid) WHERE kbeeid IS NOT NULL;

-- 2) groups -----------------------------------------------------------------------------------------------------------------
CREATE TABLE discussiongroup (
    id                  bigint                   NOT NULL DEFAULT nextval('sequence_id'::regclass),
    name                character varying(1024),
    created             timestamp with time zone NOT NULL DEFAULT now(),
    lastmodified        timestamp with time zone NOT NULL DEFAULT now(),
    lastmodifieduser    bigint                   NOT NULL,
    state               integer                  DEFAULT 1,
    kbeeid              character varying(255)   NOT NULL,
    description         text,
    active              boolean                  NOT NULL DEFAULT true,
    membergroupid       character varying(255),
    admingroupid        character varying(255),
    CONSTRAINT pk_discussiongroup PRIMARY KEY (id),
    CONSTRAINT fk_discussiongroup_lastmodifieduser FOREIGN KEY (lastmodifieduser) REFERENCES users(id) ON DELETE RESTRICT,
    CONSTRAINT uq_discussiongroup_kbeeid UNIQUE (kbeeid)
);

CREATE TABLE discussiongroupmember (
    id                  bigint                   NOT NULL DEFAULT nextval('sequence_id'::regclass),
    name                character varying(1024),
    created             timestamp with time zone NOT NULL DEFAULT now(),
    lastmodified        timestamp with time zone NOT NULL DEFAULT now(),
    lastmodifieduser    bigint                   NOT NULL,
    state               integer                  DEFAULT 1,
    groupid             bigint                   NOT NULL,
    userid              bigint                   NOT NULL,
    admin               boolean                  NOT NULL DEFAULT false,
    CONSTRAINT pk_discussiongroupmember PRIMARY KEY (id),
    CONSTRAINT fk_discussiongroupmember_lastmodifieduser FOREIGN KEY (lastmodifieduser) REFERENCES users(id) ON DELETE RESTRICT,
    CONSTRAINT fk_discussiongroupmember_group FOREIGN KEY (groupid) REFERENCES discussiongroup(id) ON DELETE CASCADE,
    CONSTRAINT fk_discussiongroupmember_user FOREIGN KEY (userid) REFERENCES users(id) ON DELETE RESTRICT,
    CONSTRAINT uq_discussiongroupmember_group_user UNIQUE (groupid, userid)
);
CREATE INDEX ix_discussiongroupmember_userid ON discussiongroupmember (userid);

-- 3) posts (discussions and responses). name = title; created = createdAt; lastmodified = updatedAt ---------------------------
CREATE TABLE discussionpost (
    id                  bigint                   NOT NULL DEFAULT nextval('sequence_id'::regclass),
    name                character varying(1024),
    created             timestamp with time zone NOT NULL DEFAULT now(),
    lastmodified        timestamp with time zone NOT NULL DEFAULT now(),
    lastmodifieduser    bigint                   NOT NULL,
    state               integer                  DEFAULT 1,
    kbeeid              character varying(255)   NOT NULL,
    kind                character varying(16)    NOT NULL,
    markdown            text,
    authorid            bigint                   NOT NULL,
    groupid             bigint                   NOT NULL,
    discussionid        bigint,
    replytoid           bigint,
    status              character varying(16),
    closereason         character varying(32),
    closedat            timestamp with time zone,
    lastactivityat      timestamp with time zone,
    duplicateofid       character varying(255),
    CONSTRAINT pk_discussionpost PRIMARY KEY (id),
    CONSTRAINT fk_discussionpost_lastmodifieduser FOREIGN KEY (lastmodifieduser) REFERENCES users(id) ON DELETE RESTRICT,
    CONSTRAINT fk_discussionpost_author FOREIGN KEY (authorid) REFERENCES users(id) ON DELETE RESTRICT,
    CONSTRAINT fk_discussionpost_group FOREIGN KEY (groupid) REFERENCES discussiongroup(id) ON DELETE RESTRICT,
    CONSTRAINT fk_discussionpost_discussion FOREIGN KEY (discussionid) REFERENCES discussionpost(id) ON DELETE CASCADE,
    CONSTRAINT fk_discussionpost_replyto FOREIGN KEY (replytoid) REFERENCES discussionpost(id) ON DELETE SET NULL,
    CONSTRAINT ck_discussionpost_kind CHECK (kind IN ('DISCUSSION', 'RESPONSE')),
    CONSTRAINT ck_discussionpost_status CHECK (status IS NULL OR status IN ('OPEN', 'CLOSED')),
    CONSTRAINT uq_discussionpost_kbeeid UNIQUE (kbeeid)
);
CREATE INDEX ix_discussionpost_group_kind ON discussionpost (groupid, kind, lastactivityat DESC);
CREATE INDEX ix_discussionpost_discussion ON discussionpost (discussionid, created) WHERE discussionid IS NOT NULL;
CREATE INDEX ix_discussionpost_authorid ON discussionpost (authorid);

-- 4) resources and references (metadata only; the markdown body is inline in discussionpost) ------------------------------------
CREATE TABLE discussionresource (
    id                  bigint                   NOT NULL DEFAULT nextval('sequence_id'::regclass),
    name                character varying(1024),
    created             timestamp with time zone NOT NULL DEFAULT now(),
    lastmodified        timestamp with time zone NOT NULL DEFAULT now(),
    lastmodifieduser    bigint                   NOT NULL,
    state               integer                  DEFAULT 1,
    postid              bigint                   NOT NULL,
    kbeeid              character varying(255)   NOT NULL,
    filename            character varying(1024),
    contenttype         character varying(255),
    href                character varying(2048),
    size                bigint,
    role                character varying(16)    NOT NULL,
    CONSTRAINT pk_discussionresource PRIMARY KEY (id),
    CONSTRAINT fk_discussionresource_lastmodifieduser FOREIGN KEY (lastmodifieduser) REFERENCES users(id) ON DELETE RESTRICT,
    CONSTRAINT fk_discussionresource_post FOREIGN KEY (postid) REFERENCES discussionpost(id) ON DELETE CASCADE,
    CONSTRAINT ck_discussionresource_role CHECK (role IN ('BODY', 'ATTACHMENT'))
);
CREATE INDEX ix_discussionresource_postid ON discussionresource (postid);

CREATE TABLE discussionreference (
    id                  bigint                   NOT NULL DEFAULT nextval('sequence_id'::regclass),
    name                character varying(1024),
    created             timestamp with time zone NOT NULL DEFAULT now(),
    lastmodified        timestamp with time zone NOT NULL DEFAULT now(),
    lastmodifieduser    bigint                   NOT NULL,
    state               integer                  DEFAULT 1,
    postid              bigint                   NOT NULL,
    targetcontentid     character varying(255),
    label               character varying(1024),
    type                character varying(32)    NOT NULL,
    href                character varying(2048),
    CONSTRAINT pk_discussionreference PRIMARY KEY (id),
    CONSTRAINT fk_discussionreference_lastmodifieduser FOREIGN KEY (lastmodifieduser) REFERENCES users(id) ON DELETE RESTRICT,
    CONSTRAINT fk_discussionreference_post FOREIGN KEY (postid) REFERENCES discussionpost(id) ON DELETE CASCADE,
    CONSTRAINT ck_discussionreference_type CHECK (type IN ('JURISPRUDENCE', 'SUMMARY', 'LEGISLATION', 'DISCUSSION', 'EXTERNAL'))
);
CREATE INDEX ix_discussionreference_postid ON discussionreference (postid);

COMMIT;
