-- ------------------------------------------------------------------------------------------------------------------------------
-- Ateneo social persistence, part 2: highlights. MANUAL installation: run once with psql, e.g.
--     psql -d <database> -f db/ateneo-social-2.sql
-- Requires ateneo-social.sql (sequence_id and users table). Not an automatic migration.
-- Single table for posts (discussions) and responses: contentid is the canonical KBEE id of the post/response.
-- kind: 'ADMIN' (highlighted by an admin) | 'POST_AUTHOR' (highlighted by the author of the post, responses only).
-- userid: external KBEE id of the user that highlighted. At most one row per (contentid, kind).
-- ------------------------------------------------------------------------------------------------------------------------------
BEGIN;


alter table serverconfig add column defaultPassword character varying(256);

COMMIT;
