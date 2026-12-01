# Server configuration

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


Option A: base path in the app (what PJSF asked for)

The app is served at demo.kbee.io/jurisprudencia/, and PJSF reverse-proxies portal.justiciasantafe.gov.ar/jurisprudencia to it. Because the prefix is the same on both sides, no path rewriting is needed.

For a Wicket app on Spring Boot, the work is:

	1. Servlet context path. Set server.servlet.context-path=/jurisprudencia in application.properties. If it runs as a WAR on Tomcat, deploy it as jurisprudencia.war or set the context path instead.
	2. Wicket URLs. Wicket builds relative URLs, so it usually works with a context path. Check these:
	3. Absolute links written by hand, such as /css/..., /img/... or /api/... in HTML or JS. Use contextRelative URLs or getRequest().getContextPath() for these.
	4. Resources loaded through UrlResourceReference, as in getImageSrc() in DemoObjectListItemPanel. If these return paths that start with /, they need the prefix.
	5. Redirects and Url.parse(...) with absolute paths.
	6. Any Spring Security, filter or static resource mappings that assume /.
	7. Apache on your server. Keep it simple, with no rewrite needed:
	
	
	

   #------


ProxyPreserveHost On
   ProxyPass        /jurisprudencia/ http://localhost:8080/jurisprudencia/
   ProxyPassReverse /jurisprudencia/ http://localhost:8080/jurisprudencia/
   
   
   #------
   
   The app is now set up to run under /jurisprudencia. I haven't compiled or run it, and the Apache config below isn't applied anywhere yet.

Changes

	•  `config/application.properties`: added server.servlet.context-path=/jurisprudencia and server.servlet.session.cookie.path=/jurisprudencia. For local development, start with --server.servlet.context-path=/.
	•  `BasePage.getServerUrl()` and `ForgotPasswordPage.getServerUrl()`: both now append the context path. Without this, the password-reset link in emails would have pointed to /password-reset/... and returned a 404.
	•  `ForgotPasswordPage.html/.java` and `PasswordResetEditor.html/.java`: replaced the hardcoded <a href="/signin"> links with BookmarkablePageLinks to LoginPage, so they include the prefix. I also fixed the misnested </div></a> in the Forgot Password markup, because Wicket doesn't accept it on a component with a wicket:id.

No change needed

	•  @MountPath("/signin"), /home and /help/images/... are relative to the Wicket filter, so they sit under the context path automatically.
	•  The app has no custom Spring Security config.
	•  No other absolute URLs turned up in the code. My text search timed out, so the scan relied on a delegated search and a few greps. Check the browser network tab for 404s on /-rooted paths.

Apache on demo.kbee.io