-- ------------------------------------------------------------------------------------------------------------------------------

-- ------------------------------------------------------------------------------------------------------------------------------
BEGIN;
set client_encoding to 'utf8';
COMMIT;
END;



BEGIN;


CREATE TABLE resource (
	id                     	bigint primary key default nextval('sequence_id'),
 	bucketName    			character varying(255) not null,
 	objectName    			character varying(255) not null,
 	created			 		timestamp with time zone DEFAULT now() not null,
 	lastmodified		 	timestamp with time zone DEFAULT now() not null,
 	lastmodifieduser	    bigint references users(id) on delete restrict not null
)


CREATE TABLE  serverConfig (
 
 id                     bigint primary key default nextval('sequence_id'),
 name              	    character varying(256),
 tagline       			character varying(256),
 analytics  			text,
 matomo                 text,
 created			 	timestamp with time zone DEFAULT now() not null,
 lastmodified		 	timestamp with time zone DEFAULT now() not null,
 lastmodifieduser	    bigint references users(id) on delete restrict not null
);

alter table serverConfig add column state integer default 1;
alter table serverConfig add column if not exists url character varying(1024);
alter table serverConfig add column if not exists description text;
alter table serverConfig add column if not exists logo bigint references resource(id) on delete set null;

alter table serverconfig add column organization character varying (1024);



alter table serverconfig add column useExternalUrl boolean default false;
alter table serverconfig add column showResumen boolean default false;
alter table serverconfig add column showInformacion boolean default false;
alter table serverconfig add column showVotoDisidencia boolean default false;
alter table serverconfig add column showReferencias boolean default false;
alter table serverconfig add column showSumarios boolean default false;


alter table serverconfig add column adminUseExternalUrl boolean default true;
alter table serverconfig add column adminShowResumen boolean default true;
alter table serverconfig add column adminShowInformacion boolean default true;
alter table serverconfig add column adminShowVotoDisidencia boolean default true;
alter table serverconfig add column adminShowReferencias boolean default true;
alter table serverconfig add column adminShowSumarios boolean default true;


alter table stat add column if not exists documentId character varying(64);

alter table users add column internal boolean default false;
update users set internal = true where name like 'root%';


alter table users add column if not exists puesto character varying(256);



COMMIT;
END;







BEGIN;

-- Sentencia
-- Juez
-- Tribunal
-- Resumen
-- Sumario
-- Referencia
--


CREATE SEQUENCE public.sentencia_id
    START WITH 100
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


CREATE TABLE   sentenciakb (

					   id                     bigint primary key default nextval('sequence_id'),

												
						caratula   			 	character varying(2048),
						texto      			  	text,
					
						resumen 				text,
						resumeninference        character varying(64),

						kbeeid	       		    character varying(64),
						pjsfid	                character varying(64),

						fecha    			    timestamp with time zone,

						jsonsentencia           jsonb,

						name				    character varying(256),
						state 				 	integer default 1,
						created				 	timestamp with time zone DEFAULT now() not null,
						lastmodified		 	timestamp with time zone DEFAULT now() not null,
						lastmodifieduser	 	bigint references users(id) on delete restrict 

);


CREATE TABLE   sumariokb (

					    id                      bigint primary key default nextval('sequence_id'),

						kbeeid					   character varying(64),
						pjsfid					 character varying(64),

						texto 	                  text,

						inference                 character varying(64),
						jsontexto				  jsonb,
						
						name				     character varying(256),
						state 				 	 integer default 1,
						created				 	 timestamp with time zone DEFAULT now() not null,
						lastmodified		 	 timestamp with time zone DEFAULT now() not null,
						lastmodifieduser	 	 bigint references users(id) on delete restrict 
);






/**
CREATE TABLE   juez (

						id		 	 bigint primary key default nextval('sentencia_id'),

						nombre                  character varying( 1024),
						apellido				character varying( 1024),
						sex						character(1),	

						state 				 	integer default 1,
						created				 	timestamp with time zone DEFAULT now() not null,
						lastmodified		 	timestamp with time zone DEFAULT now() not null,
						lastmodifieduser	 	bigint references users(id) on delete restrict 

);


CREATE TABLE   sentenciajuez (
					sentencia_id bigint references sentencia(id) on delete cascade,
					juez_id  bigint references juez(id) on delete cascade,
					voto character varying(256)	
					
					PRIMARY KEY (sentencia_id, juez_id)
					
)




CREATE TABLE   tribunal (

						id		 	 bigint primary key default nextval('sentencia_id'),

						nombre                  character varying( 1024),
						materia                  character varying( 1024),

						state 				 	integer default 1,
						created				 	timestamp with time zone DEFAULT now() not null,
						lastmodified		 	timestamp with time zone DEFAULT now() not null,
						lastmodifieduser	 	bigint references users(id) on delete restrict 

);
*/
 



/**
CREATE TABLE   sumarioSentencia (
						id		 	 bigint primary key default nextval('sentencia_id'),
						sentencia_id bigint references sentencia(id) on delete cascade,
						sumarion_id  bigint references sumario(id) on delete cascade
);




CREATE TABLE   referencia (

						id		 	 bigint primary key default nextval('sentencia_id'),
						texto 	                 text,

						sentencia_id			bigint references sentencia(id) on delete cascade,
						state 				 	integer default 1,
						created				 	timestamp with time zone DEFAULT now() not null,
						lastmodified		 	timestamp with time zone DEFAULT now() not null,
						lastmodifieduser	 	bigint references users(id) on delete restrict 

);
**/





COMMIT;
END;

