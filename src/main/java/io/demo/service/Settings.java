package io.demo.service;

import java.io.File;
import java.io.IOException;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Locale;

import org.apache.commons.io.FileUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import io.demo.Logger;
import io.demo.results.DateRange;
import io.demo.results.ReasoningEffortOption;
import jakarta.annotation.PostConstruct;;

/**
 * <p>
 * Server configuration defined in file {@code application.properties}
 * </p>
 * 
 * @author atolomei@novamens.com (Alejandro Tolomei)
 */
@Configuration
public class Settings {

	@SuppressWarnings("unused")
	static private Logger logger = Logger.getLogger(Settings.class.getName());

	private static final OffsetDateTime systemStarted = OffsetDateTime.now();

	/** APP ----------------------------------------------------------------- */

	@Value("${app.name:book}")
	protected String appName;

	@Value("${server.port:8080}")
	protected int port;

	/** WORK DIRECTORIES ---------------------------------------------------- */

	@Value("${work.dir:work}")
	protected String workDir;

	@Value("${output.dir:output}")
	protected String outputDir;

	@Value("${templates.dir:templates}")
	protected String templatesDir;

	@Value("${fonts.dir:fonts}")
	protected String fontsDir;

	@Value("${input.dir:input}")
	protected String inputDir;

	/** BOOK DIRECTORIES ---------------------------------------------------- */

	/** Directory containing the source PDF file(s) to process. */
	@Value("${book.src:work/src}")
	protected String bookSrcDir;

	/** Directory where per-page debug/inspection files are written. */
	@Value("${book.pdf.debug:work/debug}")
	protected String bookPdfDebugDir;

	/** Directory where the extracted JSON representation of the PDF is stored. */
	@Value("${book.pdf.parse:work/parse}")
	protected String bookPdfParseDir;

	/** Directory where images extracted from the PDF are saved. */
	@Value("${book.pdf.parse.images:work/parse/images}")
	protected String bookPdfParseImagesDir;

	/** Directory where the generated Markdown file is written. */
	@Value("${book.markdown:work/markdown}")
	protected String bookMarkdownDir;

	/** Directory where the final HTML output is written. */
	@Value("${book.html:work/html}")
	protected String bookHtmlDir;

	/** Source directory for the HTML site (templates, css, js masters). */
	@Value("${book.html.source:html-source}")
	protected String bookHtmlSourceDir;

	/** Output directory for the generated interactive HTML site. */
	@Value("${book.html.site:html}")
	protected String bookHtmlSiteDir;

	/** TRANSLATION --------------------------------------------------------- */

	@Value("${book.translate.enabled:false}")
	private boolean translateEnabled;

	@Value("${book.translate.target-lang:en}")
	private String translateTargetLang;

	/**
	 * Path to Google service-account JSON credentials. If empty, Application
	 * Default Credentials (gcloud/env) are used.
	 */
	@Value("${google.translate.credentials:}")
	private String googleTranslateAuthPath;

	/** KBEE RAG SERVER ------------------------------------------------------ */

	@Value("${kbee.rag.url:http://localhost}")
	protected String ragServerUrl;

	@Value("${kbee.rag.port:8081}")
	protected int ragServerPort;

	@Value("${kbee.rag.topk:20}")
	protected int ragTopK;

	@Value("${kbee.rag.user:admin}")
	protected String ragUser;

	@Value("${kbee.rag.password:kbeerag}")
	protected String ragPassword;

	/**
	 * When {@code true} the session user name is sent to the RAG server as
	 * {@code userId} (search requests) and used to filter the audit searches.
	 * Keep {@code false} for servers that do not support the userId parameter yet
	 * (e.g. https://search.kbee.io): the shared {@code kbee.rag.user} is used.
	 */
	@Value("${kbee.rag.userid.enabled:false}")
	protected String ragUserIdEnabledStr;

	/** KBEE API (documents server) ------------------------------------------ */

	@Value("${kbee.api.url:https://lex.kbee.io/api}")
	protected String kbeeApiUrl;

	/** must have the form user@domain (the domain is taken from the user) */
	@Value("${kbee.api.user:root@pjsf}")
	protected String kbeeApiUser;

	@Value("${kbee.api.password:1Aqqqqqq}")
	protected String kbeeApiPassword;

	@Value("${kbee.api.application:pjsf}")
	protected String kbeeApiApplication;

	public String getKbeeApiUrl() {
		return kbeeApiUrl;
	}

	public String getKbeeApiUser() {
		return kbeeApiUser;
	}

	public String getKbeeApiPassword() {
		return kbeeApiPassword;
	}

	public String getKbeeApiApplication() {
		return kbeeApiApplication;
	}

	/** RECENT QUERIES CACHE -------------------------------------------------- */

	@Value("${recentqueries.enabled:true}")
	protected String recentQueriesEnabledStr;

	/** Minutes between polls of the RAG server. */
	@Value("${recentqueries.poll.minutes:5}")
	protected long recentQueriesPollMinutes;

	/** Number of recent queries requested to the server per snapshot (max 100). */
	@Value("${recentqueries.fetch.size:50}")
	protected int recentQueriesFetchSize;

	/** Minutes after which a user snapshot not requested is evicted. */
	@Value("${recentqueries.user.ttl.minutes:30}")
	protected long recentQueriesUserTtlMinutes;

	/** Maximum number of snapshots (users) kept in memory. */
	@Value("${recentqueries.max.users:500}")
	protected int recentQueriesMaxUsers;

	/** CACHE DIRECTORIES ---------------------------------------------------- */

	/** Directory where the query cache is persisted. */
	@Value("${cache.query.dir:work/cache/query}")
	protected String queryCacheDir;

	/** Directory where the document analyze cache is persisted. */
	@Value("${cache.documentanalyze.dir:work/cache/documentanalyze}")
	protected String documentAnalyzeCacheDir;

	/** Directory containing the test queries JSON files. */
	@Value("${testqueries.dir:work/testqueries}")
	protected String testQueriesDir;

	/** Directory containing the PJSF fallos downloaded to the file system. */
	@Value("${pjsf.fallos.dir:fallos}")
	protected String fallosDir;

	/** REGRESSION TEST ------------------------------------------------------ */

	/**
	 * When {@code true} the regression test is executed on startup and the JVM
	 * exits when done.
	 */
	@Value("${regressiontest.enabled:false}")
	protected String regressionTestEnabledStr;

	/** Directory where the regression test results (CSV) are written. */
	@Value("${regressiontest.dir:text}")
	protected String regressionTestDir;

	/**
	 * Comma-separated list of reasoning effort keys to test (low, medium, high,
	 * xhigh). Empty -> all options.
	 */
	@Value("${regressiontest.efforts:}")
	protected String regressionTestEfforts;

	/** DATABASE -------------------------------------------------------------- */

	@Value("${spring.datasource.url:jdbc:postgresql://localhost:5432/demo}")
	protected String databaseUrl;

	@Value("${spring.datasource.username:postgres}")
	protected String databaseUsername;

	@Value("${spring.datasource.password:}")
	protected String databasePassword;

	@Value("${spring.datasource.driver-class-name:org.postgresql.Driver}")
	protected String databaseDriver;

	/** LOCALE / TIMEZONE --------------------------------------------------- */

	@Value("${server.locale:en}")
	protected String localeStr;

	@Value("${server.zoneid:UTC}")
	protected String zoneid;

	/** ---------------------------------------------------------------------- */

	@Value("${help.dir:help}")
	protected String helpDir;

	@Value("${cache.queries.enabled:true}")
	protected String useCacheQueriesStr;

	@Value("${cache.document.analyze.enabled:true}")
	protected String useCacheDocumentAnalyzeStr;

	@Value("${llm:openrouter}")
	protected String llm;

	/** main llm used by the first "Por qué es relevante" panel */
	@Value("${mainLLM:openai}")
	protected String mainLLM;

	/** secondary llm used by the second "Por qué es relevante" panel */
	@Value("${secondaryLLM:openrouter}")
	protected String secondaryLLM;


	@Value("${mainmodel:gpt5.2}")
	protected String mainModel;

	/** secondary llm used by the second "Por qué es relevante" panel */
	@Value("${secondarymodel:qwen/qwen3.5-122b-a10b}")
	protected String secondaryModel;

	
	
	
	
	
	@Value("${defaultReasoningEffortOption:high}")
	protected String defaultReasoningEffortOptionStr;
	private ReasoningEffortOption defaultReasoningEffortOption;

	@Value("${dateRange:3}")
	private String dateRangeStr;

	private DateRange dateRange;

	
	
	
	
	
	
	@Value("${defaultpassword:pjsf}")
	protected String defaultpassword;

	/** EMAIL (Mailgun) ------------------------------------------------------- */

	@Value("${email.sender.enabled:false}")
	protected String emailSenderEnabledStr;

	@Value("${email.mailgun.api.key:}")
	protected String emailApiKey;

	@Value("${email.mailgun.baseurl:}")
	protected String emailBaseurl;

	@Value("${email.mailgun.from:}")
	protected String emailFrom;

	@Value("${email.support:}")
	protected String emailSupport;

	/** NOTIFICATIONS QUEUE (exponential backoff) ------------------------------ */

	/** max processing attempts before a notification is marked FAILED */
	@Value("${notifications.maxAttempts:5}")
	protected int notificationsMaxAttempts;

	/** delay before the 2nd attempt; doubles on every following failure */
	@Value("${notifications.retryDelaySeconds:30}")
	protected long notificationsRetryDelaySeconds;

	/** upper bound of the delay between attempts */
	@Value("${notifications.maxDelaySeconds:900}")
	protected long notificationsMaxDelaySeconds;

	/** max seconds the worker sleeps when there is nothing to do */
	@Value("${notifications.idleSleepSeconds:60}")
	protected long notificationsIdleSleepSeconds;

	
	@Value("${detail.source.external:false}")
	protected String externalSourceStr;
	
	@Value("${discussionGroupsStr:true}")
	protected String discussionGroupsStr;
	
	
	

	/** TOKEN USAGE COLLECTION ------------------------------------------------ */

	@Value("${tokenusage.enabled:false}")
	protected String tokenUsageEnabledStr;

	/** hours between collections */
	@Value("${tokenusage.interval.hours:6}")
	protected long tokenUsageIntervalHours;

	/** first day to collect (yyyy-MM-dd, UTC) */
	@Value("${tokenusage.start.date:2026-11-01}")
	protected String tokenUsageStartDate;

	/** OpenAI admin key (organization usage / costs API) */
	@Value("${tokenusage.openai.admin.key:}")
	protected String tokenUsageOpenAIKey;

	@Value("${tokenusage.openai.baseurl:https://api.openai.com/v1}")
	protected String tokenUsageOpenAIBaseUrl;

	/** comma-separated OpenAI project ids to collect (empty -> all projects) */
	@Value("${tokenusage.openai.projectid:}")
	protected String tokenUsageOpenAIProjectId;

	public String getTokenUsageOpenAIProjectId() {
		return tokenUsageOpenAIProjectId;
	}

	/** OpenRouter management key (activity API) */
	@Value("${tokenusage.openrouter.management.key:}")
	protected String tokenUsageOpenRouterKey;

	@Value("${tokenusage.openrouter.baseurl:https://openrouter.ai/api/v1}")
	protected String tokenUsageOpenRouterBaseUrl;

	public boolean isTokenUsageEnabled() {
		return tokenUsageEnabledStr != null && tokenUsageEnabledStr.equalsIgnoreCase("true");
	}

	public long getTokenUsageIntervalHours() {
		return Math.max(1, tokenUsageIntervalHours);
	}

	public java.time.LocalDate getTokenUsageStartDate() {
		try {
			return java.time.LocalDate.parse(tokenUsageStartDate.trim());
		} catch (Exception e) {
			return java.time.LocalDate.of(2026, 11, 1);
		}
	}

	public String getTokenUsageOpenAIKey() {
		return tokenUsageOpenAIKey;
	}

	public String getTokenUsageOpenAIBaseUrl() {
		return tokenUsageOpenAIBaseUrl;
	}

	public String getTokenUsageOpenRouterKey() {
		return tokenUsageOpenRouterKey;
	}

	public String getTokenUsageOpenRouterBaseUrl() {
		return tokenUsageOpenRouterBaseUrl;
	}

	public String getMainModel() {
	 	return mainModel;
	}
	

	public String getRagLlm() {
		return llm;
	}

	public String getMainLlm() {
		return mainLLM;
	}

	public String getSecondaryLlm() {
		return secondaryLLM;
	}

	
	public String getSecondaryModel() {
	 	return this.secondaryModel;
	}
	
	
	public boolean isUseCacheDocumentAnalyzeQueries() {
		return useCacheDocumentAnalyzeStr != null && useCacheDocumentAnalyzeStr.equalsIgnoreCase("true");
	}

	public boolean isUseCacheQueries() {
		return useCacheQueriesStr != null && useCacheQueriesStr.equalsIgnoreCase("true");
	}

	public String getHelpDir() {
		return helpDir;
	}

	public DateRange getDefaultDateRange() {
		return dateRange;
	}

	public Settings() {
	}

	@PostConstruct
	protected void onInitialize() {
		checkDirs();
		defaultReasoningEffortOption = ReasoningEffortOption.fromKey(defaultReasoningEffortOptionStr);
		try {
			dateRange = DateRange.fromOrdinal(Integer.parseInt(dateRangeStr));
		} catch (Exception e) {
			dateRange = DateRange.getDefault();
		}
	}

	/** Getters -------------------------------------------------------------- */

	public OffsetDateTime getSystemStartTime() {
		return systemStarted;
	}

	public String getAppName() {
		return appName;
	}

	public int getPort() {
		return port;
	}

	public String getWorkDir() {
		return workDir;
	}

	public String getOutputDir() {
		return outputDir;
	}

	public String getTemplatesDir() {
		return templatesDir;
	}

	public String getFontsDir() {
		return fontsDir;
	}

	public String getInputDir() {
		return inputDir;
	}

	public String getBookSrcDir() {
		return bookSrcDir;
	}

	public String getBookPdfDebugDir() {
		return bookPdfDebugDir;
	}

	public String getBookPdfParseDir() {
		return bookPdfParseDir;
	}

	public String getBookPdfParseImagesDir() {
		return bookPdfParseImagesDir;
	}

	public String getBookMarkdownDir() {
		return bookMarkdownDir;
	}

	public String getBookHtmlDir() {
		return bookHtmlDir;
	}

	public String getBookHtmlSourceDir() {
		return bookHtmlSourceDir;
	}

	public String getBookHtmlSiteDir() {
		return bookHtmlSiteDir;
	}

	public boolean isTranslateEnabled() {
		return translateEnabled;
	}

	public String getTranslateTargetLang() {
		return translateTargetLang;
	}

	public String getGoogleTranslateAuthPath() {
		return googleTranslateAuthPath;
	}

	public String getRagServerUrl() {
		return ragServerUrl;
	}

	public int getRagServerPort() {
		return ragServerPort;
	}

	public int getRagTopK() {
		return ragTopK;
	}

	public String getRagUser() {
		return ragUser;
	}

	public String getRagPassword() {
		return ragPassword;
	}

	public boolean isRagUserIdEnabled() {
		return ragUserIdEnabledStr != null && ragUserIdEnabledStr.equalsIgnoreCase("true");
	}

	public boolean isRecentQueriesEnabled() {
		return recentQueriesEnabledStr != null && recentQueriesEnabledStr.equalsIgnoreCase("true");
	}

	public long getRecentQueriesPollMinutes() {
		return recentQueriesPollMinutes;
	}

	public int getRecentQueriesFetchSize() {
		return recentQueriesFetchSize;
	}

	public long getRecentQueriesUserTtlMinutes() {
		return recentQueriesUserTtlMinutes;
	}

	public int getRecentQueriesMaxUsers() {
		return recentQueriesMaxUsers;
	}

	public String getDatabaseUrl() {
		return databaseUrl;
	}

	public String getDatabaseUsername() {
		return databaseUsername;
	}

	public String getDatabasePassword() {
		return databasePassword;
	}

	public String getDatabaseDriver() {
		return databaseDriver;
	}

	public Locale getDefaultLocale() {
		return Locale.forLanguageTag(localeStr);
	}

	public ZoneId getDefaultZoneId() {
		return ZoneId.of(zoneid);
	}

	/** Directory bootstrap -------------------------------------------------- */

	private void checkDirs() {

		for (String path : new String[] { workDir, outputDir, inputDir, bookSrcDir, bookPdfDebugDir, bookPdfParseDir, bookPdfParseImagesDir, bookMarkdownDir, bookHtmlDir, queryCacheDir, documentAnalyzeCacheDir, testQueriesDir,
				regressionTestDir }) {
			try {
				File dir = new File(path);
				if (!dir.exists() || !dir.isDirectory())
					FileUtils.forceMkdir(dir);
			} catch (IOException e) {
				throw new RuntimeException("Failed to create directory: " + path, e);
			}
		}
	}

	public int getQueryCacheInitialCapacity() {
		return 100;
	}

	public long getCacheQueryDurationMinutes() {
		return 60 * 24 * 30;
	}

	public long getQueryCacheMaxCapacity() {
		return 10000;
	}

	/** Directory where the query cache is persisted ("query"). */
	public String getQueryCacheDir() {
		return queryCacheDir;
	}

	/**
	 * Directory where the document analyze cache is persisted ("documentanalyze").
	 */
	public String getDocumentAnalyzeCacheDir() {
		return documentAnalyzeCacheDir;
	}

	/** Directory containing the test queries JSON files ("testqueries"). */
	public String getTestQueriesDir() {
		return testQueriesDir;
	}

	/** Directory containing the PJSF fallos downloaded to the file system ("fallos"). */
	public String getFallosDir() {
		return fallosDir;
	}

	/** whether the regression test runs on startup */
	public boolean isRegressionTestEnabled() {
		return regressionTestEnabledStr != null && regressionTestEnabledStr.equalsIgnoreCase("true");
	}

	/** Directory where the regression test results are written ("text"). */
	public String getRegressionTestDir() {
		return regressionTestDir;
	}

	/** Comma-separated reasoning effort keys to test. Empty -> all. */
	public String getRegressionTestEfforts() {
		return regressionTestEfforts;
	}

	public boolean isEmailSenderEnabled() {
		return emailSenderEnabledStr != null && emailSenderEnabledStr.equalsIgnoreCase("true");
	}

	public String getEmailFrom() {
		return emailFrom;
	}

	public String getEmailApiKey() {
		return emailApiKey;
	}

	public String getEmailBaseurl() {
		return emailBaseurl;
	}

	/** Support email address (e.g. shown to users / used as fallback sender). */
	public String getEmailSupport() {
		return emailSupport;
	}

	public String getBasePJSFUrl() {
		return "https://portal.justiciasantafe.gov.ar/bdj/index.php?pg=bus&m=busqueda&c=busqueda&a=get&id=";
	}

	public long getSearchTimeOutMinutes() {
		return 5;
	}

	public ReasoningEffortOption getDefaultReasoningEffortOption() {
		return defaultReasoningEffortOption;

	}

	public String getDefaultPassword() {
		return defaultpassword;
	}

	public void setExternalSource(boolean b) {
		this.externalSourceStr = b?"true":"false";
	}
	
	public boolean isUseExternalDetailSource() {
		return externalSourceStr != null && externalSourceStr.equalsIgnoreCase("true");
	}

	public int getNotificationsMaxAttempts() {
		return Math.max(1, notificationsMaxAttempts);
	}

	public long getNotificationsRetryDelaySeconds() {
		return Math.max(1, notificationsRetryDelaySeconds);
	}

	public long getNotificationsMaxDelaySeconds() {
		return Math.max(getNotificationsRetryDelaySeconds(), notificationsMaxDelaySeconds);
	}

	public long getNotificationsIdleSleepSeconds() {
		return Math.max(1, notificationsIdleSleepSeconds);
	}

	public boolean isDiscussionGroupsEnabled() {
		return discussionGroupsStr != null && discussionGroupsStr.equalsIgnoreCase("true");
	}


}
