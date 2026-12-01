# Search 

The kbee server is becoming too large and we are in the process of porting some of its functionality into other applications, which interact with
the server via its REST API or via its Java SDK.
Our current task is to provide the demo application with a search functionality similar to the one the kbee server offers in
SearcherResultsPage, SearcherResultsBrowser, and other classes.
The demo client will query kbee Server using the kbee-api SDK
and offer an interactive user interface like the one provided by SearcherResultsPage.
All search queries will be executed by the server and called via the client sdk.
The interaction will be manage be demo.
the first step is to define the architecture on the demo side.

## demo UI 
demo UI will be similar to the List browser :
. One or more forms to specify the initial Query to execute
. ListBrowser with results of the Query returned by the Server
and a FiltersPanel to present Filters returned by the Server for the ResultSet
users will be able to dynamically apply filters to narrow down
the resultSet.
Do not design classes for a Tree Browser or Grid browser like we have 
on the kbee server, the
only supported UI on the demo app will be List by the moment.

## Demo design
Plan the architecture and classes 
there will be a lower data management layer (DM layer) 
to interact with the kbee server and manage the data model required by the UI upper classes.
UI classes will not interact with the kbee client directly,
it will use the DM layer services to populated its components
Ideally the UI components will not be tied to the kbee-server, the 
object class model should be as clean and decoupled as possible.





## Model
- Create Class ServerConfiguration mapped to Hibernate
Based on this PostgreSQL table:
CREATE TABLE  serverConfig (
 
 id                     bigint primary key default nextval('sequence_id'),
 name              	    character varying(256),
 tagline       			character varying(256),
 analytics  			    text,
 matomo                 text,
 created			 	    timestamp with time zone DEFAULT now() not null,
 lastmodified		 	timestamp with time zone DEFAULT now() not null,
 lastmodifieduser	    bigint references users(id) on delete restrict not null
);

- Create Repository and Service for Data Management 


## Server Configuration Page
Add Page ServerConfigurationPage to edit server configuration
Create ServerConfigurationEditor to edit server configuration, only root user can edit the info


## MainMenu
Add entry in MainManu under "Configuración" to open the ServerConfiguration page


## Analytics or Matomo js
In BasePage add the code to render the Analytics (default) or Matomo snippet code if ServerConfiguration has some of these fields not null

# -----



