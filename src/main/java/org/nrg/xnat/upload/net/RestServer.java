/*
 * upload-assistant: org.nrg.xnat.upload.net.RestServer
 * XNAT http://www.xnat.org
 * Copyright (c) 2017, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */
package org.nrg.xnat.upload.net;

import com.google.common.base.Joiner;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Maps;
import org.apache.commons.lang3.StringUtils;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.json.JSONTokener;
import org.netbeans.spi.wizard.ResultProgressHandle;
import org.nrg.IOUtils;
import org.nrg.dicom.dicomedit.functions.utils.Base64;
import org.nrg.xnat.upload.ui.AboutAction;
import org.nrg.xnat.upload.ui.UploadAssistantSettings;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.net.ssl.*;
import java.io.*;
import java.net.*;
import java.net.HttpURLConnection;
import java.security.KeyManagementException;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.util.*;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static java.net.HttpURLConnection.*;
import static org.nrg.xnat.upload.net.XnatConnectionException.Failure.InsecureHttps;
import static org.nrg.xnat.upload.net.XnatConnectionException.Failure.InvalidAddress;

public class RestServer {
    public RestServer(final UploadAssistantSettings settings) {
        _settings = settings;
        _defaultHeaders = ImmutableMap.of("User-Agent", StringUtils.remove(_settings.getProperty(AboutAction.APPLICATION_NAME), " ") + "/" + _settings.getProperty(AboutAction.APPLICATION_VERSION), "Accept", "*/*");
    }

    public Map<String, String> getConfigurationProperties(final String path, String... properties) throws IOException {
        try {
            final JSONConfigurationExtractor extractor = new JSONConfigurationExtractor();
            doGet(path, extractor);
            final Map<String, String> configuration = new HashMap<>(properties.length);
            for (final String property : properties) {
                if (extractor.containsKey(property)) {
                    configuration.put(property, extractor.get(property).toString());
                } else {
                    configuration.put(property, "");
                }
            }
            return configuration;
        } catch (HttpException e) {
            if (e.getResponseCode() == 404) {
                return null;
            }
            throw e;
        }
    }

    public LinkedHashMap<String, String> getSeriesImportFilter(final String path) throws IOException, JSONException {
        final String query;
        if (!path.contains("format=json")) {
            try {
                URI uri = new URI(path);
                if (StringUtils.isBlank(uri.getQuery())) {
                    query = "?format=json";
                } else {
                    query = "&format=json";
                }
            } catch (URISyntaxException ignored) {
                // Not going to work about this because it's internal use.
                throw new IOException("There was an error processing the series import filter path: " + path, ignored);
            }
        } else {
            query = "";
        }

        final JSONConfigurationExtractor extractor = new JSONConfigurationExtractor();
        doGet(path + query, extractor);
        final LinkedHashMap<String, String> filter = new LinkedHashMap<>();
        for (final String key : extractor.keySet()) {
            final Object value = extractor.get(key);
            filter.put(key, convertObjectToJSON(value));
        }
        return filter;
    }

    public boolean isSiteWideAnonScriptEnabled() throws IOException, JSONException {
        try {
            final JSONConfigurationExtractor extractor = new JSONConfigurationExtractor();
            extractor.put("status", "disabled");
            extractor.put("contents", "");
            doGet("/data/config/anon/script?format=json", extractor);
            boolean enabled = extractor.get("status").equals("enabled");
            if (enabled) {
                final String siteWideAnonScript = (String) extractor.get("contents");
                _settings.getCurrentXnatServer().setSiteWideAnonScript(siteWideAnonScript);
            } else {
                _settings.getCurrentXnatServer().setSiteWideAnonScript(null);
            }
            return enabled;
        } catch (HttpException e) {
            if (e.getResponseCode() == 404) {
                return false;
            }
            throw e;
        }
    }

    public String getSiteWideAnonScript() {
        try {
            isSiteWideAnonScriptEnabled();
        } catch (IOException e) {
            logger.error("An error occurred trying to check whether the site-wide anon script is enabled for " + _settings.getCurrentXnatServer().getName(), e);
        }
        return StringUtils.defaultIfBlank(_settings.getCurrentXnatServer().getSiteWideAnonScript(), "");
    }

    public InputStream getSiteWideAnonScriptAsStream() {
        return new ByteArrayInputStream(getSiteWideAnonScript().getBytes());
    }

    public void doGet(final String path, final HttpURLConnectionProcessor processor)
            throws Exception {
        request(path, GET, processor);
    }

    public void doGet(final String path, final JSONDecoder decoder)
            throws IOException, JSONException {
        try {
            doGet(path, new JSONResultExtractor(decoder));
        } catch (IOException | RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public void doPost(final String path, final HttpURLConnectionProcessor processor)
            throws Exception {
        request(path, POST, processor);
    }

    @SuppressWarnings("unused")
    public void doPut(final String path, final HttpURLConnectionProcessor processor) throws Exception {
        request(path, PUT, processor);
    }

    /**
     * Performs a POST request with empty entity.
     *
     * @param path Path to POST resource.
     *
     * @throws IOException When error occurs during server I/O.
     */
    @SuppressWarnings("unused")
    public void doPost(final String path) throws IOException {
        request(path, POST);
    }

    /**
     * Performs a PUT request with empty entity.
     *
     * @param path Path to PUT resource.
     *
     * @throws IOException When error occurs during server I/O.
     */
    @SuppressWarnings("unused")
    public void doPut(final String path) throws IOException {
        request(path, PUT);
    }

    @SuppressWarnings("unused")
    public void doPut(final String path, final File f, final String mimeMediaType, final ResultProgressHandle progress) throws IOException {
        request(path, PUT, f, mimeMediaType, progress);
    }

    public Collection<Object> getValues(final String path, final String key)
            throws IOException, JSONException {
        final JSONValuesExtractor extractor = new JSONValuesExtractor(new LinkedHashSet<>(), key);
        doGet(path, extractor);
        return extractor.getValues();
    }

    public Map<String, String> getAliases(final String path, final String aliasKey, final String idKey) throws IOException, JSONException {
        final JSONAliasesExtractor extractor = new JSONAliasesExtractor(new LinkedHashMap<String, String>(), aliasKey, idKey);
        doGet(path, extractor);
        return extractor.getAliases();
    }

    /**
     * Adds an authorization-equivalent header to the provided request: a JSESSION cookie if
     * that's available, or Authorization: Basic otherwise.
     *
     * @param connection The connection to which basic authentication should be added.
     *
     * @return connection The initialized connection.
     */
    public HttpURLConnection addAuthorization(final HttpURLConnection connection) {
        setConnectionHeaders(connection, getConnectionHeaders());
        return connection;
    }

    public void updateSessionCookies(final HttpURLConnection connection) {
        _settings.getCurrentXnatServer().setSessionCookies(connection);
    }

    public HttpURLConnection verifyServer(final String address, final boolean allowInsecureHttps, final String username, final char[] password) throws XnatConnectionException {
        if (StringUtils.isBlank(address)) {
            throw new XnatConnectionException(XnatConnectionException.Failure.EmptyAddress);
        }

        final PasswordAuthentication authentication = new PasswordAuthentication(username, password);
        try {
            if (address.matches("http[s]?://")) {
                return getConnection(new URL(address), authentication, allowInsecureHttps);
            } else {
                try {
                    return getConnection(new URL("https://" + address), authentication, allowInsecureHttps);
                } catch (ConnectException e) {
                    return getConnection(new URL("http://" + address), authentication, allowInsecureHttps);
                }
            }
        } catch (MalformedURLException e) {
            throw new XnatConnectionException(InvalidAddress, address);
        } catch (ConnectException e) {
            throw new XnatConnectionException(XnatConnectionException.Failure.Unknown, address, e);
        }
    }

    private HttpURLConnection getConnection(final URL url, final PasswordAuthentication authentication, final boolean allowInsecureHttps) throws XnatConnectionException, ConnectException {
        try {
            try {
                final HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setDoInput(true);
                connection.setDoOutput(true);
                connection.setUseCaches(false);
                final Map<String, String> headers = Maps.newLinkedHashMap(_defaultHeaders);
                addBasicAuthorizationToHeaderMap(headers, authentication);
                setConnectionHeaders(connection, getConnectionHeaders());
                final int response = connection.getResponseCode();
                logger.debug("Got response {} authenticating against {} with username {}", response, url.toString(), authentication.getUserName());
                return connection;
            } catch (SSLHandshakeException e) {
                if (allowInsecureHttps) {
                    try {
                        makeInsecure();
                        return getConnection(url, authentication, true);
                    } finally {
                        makeSecure();
                    }
                } else {
                    throw new XnatConnectionException(InsecureHttps, url);
                }
            } catch (ProtocolException e) {
                throw new XnatConnectionException(InvalidAddress, url, e);
            } catch (ConnectException e) {
                throw e;
            } catch (IOException e) {
                throw new XnatConnectionException(XnatConnectionException.Failure.Unknown, url, e);
            }
        } catch (NoSuchAlgorithmException | KeyManagementException e) {
            throw new XnatConnectionException(XnatConnectionException.Failure.Unsupported, url, e);
        }
    }

    static JSONObject extractJSONEntity(final InputStream in)
            throws IOException, JSONException {
        return new JSONObject(new JSONTokener(new InputStreamReader(in)));
    }

    static JSONArray extractResultFromEntity(final JSONObject entity)
            throws JSONException {
        try {
            return entity.getJSONObject("ResultSet").getJSONArray("Result");
        } catch (JSONException e) {
            final String message = e.getMessage();
            if (message.contains("JSONObject[\"ResultSet\"] not found.")) {
                final JSONArray array = new JSONArray();
                array.put(entity);
                return array;
            }
            throw e;
        }
    }

    private static String makeBasicAuthorization(final PasswordAuthentication auth) {
        return "Basic " + Base64.encode(auth.getUserName() + ":" + new String(auth.getPassword()));
    }

    private static void addBasicAuthorizationToHeaderMap(final Map<String, String> headers, final PasswordAuthentication authentication) {
        headers.put(AUTHORIZATION_HEADER, makeBasicAuthorization(authentication));
    }

    private static void addBasicAuthorization(final URLConnection connection, final PasswordAuthentication authentication) {
        final String value = makeBasicAuthorization(authentication);
        final String header = connection.getRequestProperty(AUTHORIZATION_HEADER);
        if (StringUtils.isNotBlank(header)) {
            if (StringUtils.equals(value, header)) {
                return;
            }
            connection.setRequestProperty(AUTHORIZATION_HEADER, value);
        } else {
            connection.addRequestProperty(AUTHORIZATION_HEADER, value);
        }
    }

    /**
     * This method converts a value of an unknown type into a valid JSON string. This works around issues where
     * calling the <b>toString()</b> method on, e.g., a map object resulted in invalid JSON.
     *
     * @param value The object to be converted to JSON.
     *
     * @return A string representing a valid JSON serialization for the submitted object.
     */
    private static String convertObjectToJSON(final Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof String) {
            return (String) value;
        }
        if (value instanceof Map) {
            final Map map = (Map) value;
            final JSONObject jsonObject = new JSONObject();
            for (final Object key : map.keySet()) {
                jsonObject.put(key.toString(), map.get(key));
            }
            return jsonObject.toString();
        }
        if (value instanceof List) {
            return new JSONArray((List) value).toString();
        }
        // This tells you if you have an array of objects as opposed to an array of primitives
        // (which are a pain to work with and probably shouldn't even happen in this context,
        // so we're going to ignore them.
        if (value instanceof Object[] && value.getClass().isArray()) {
            return new JSONArray(Arrays.asList((Object[]) value)).toString();
        }
        // At this point, we have no idea what kind of nonsense someone threw over the fence
        // to us, so just give it back to them as a string.
        return value.toString();
    }

    private void request(final String path, final String method, final HttpURLConnectionProcessor processor) throws Exception {
        final XnatServer server = _settings.getCurrentXnatServer();
        final StringBuilder sb = new StringBuilder(server.getUrl().toString());
        if ('/' != path.charAt(0)) {
            sb.append('/');
        }
        sb.append(path);
        final URL url = new URL(sb.toString());
        logger.trace("{} preparing request {}", this, url);
        if (logger.isTraceEnabled()) {
            final Callable<List<String>> callable = new Callable<List<String>>() {
                public List<String> call() throws IOException, URISyntaxException {
                    final CookieHandler ch = CookieHandler.getDefault();
                    final Map<String, List<String>> h = ch.get(url.toURI(), new HashMap<String, List<String>>());
                    return h.get("Cookie");
                }
            };
            final ExecutorService es = Executors.newSingleThreadExecutor();
            try {
                final List<String> cookies = es.invokeAny(Collections.singleton(callable), 10, TimeUnit.SECONDS);
                logger.trace("session cookies: {}", cookies);
            } catch (Exception e) {
                logger.error("Unable to query cookie store", e);
            }
        }

        final Map<String, String> headers = getConnectionHeaders();

        logger.trace("opening connection to {}", url);

        HttpURLConnection connection = null;
        int attempts = 0;
        TRY_PUT:
        for (; ; ) {
            try {
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod(method);
                connection.setDoInput(true);
                connection.setDoOutput(true);
                connection.setUseCaches(false);
                setConnectionHeaders(connection, headers);

                processor.prepare(connection);
                final int responseCode = connection.getResponseCode();
                updateSessionCookies(connection);

                switch (responseCode) {
                    case HTTP_ACCEPTED:
                    case HTTP_NOT_AUTHORITATIVE:
                    case HTTP_NO_CONTENT:
                    case HTTP_RESET:
                    case HTTP_PARTIAL:
                    case HTTP_MOVED_PERM:
                        logger.trace(connection.getRequestMethod() + " to {} returned "
                                     + responseCode + " ({})",
                                     url, connection.getResponseMessage());

                    case HTTP_OK:
                    case HTTP_CREATED:
                        processor.process(connection);
                        return;

                    // Handle 302, at least temporarily: Spring auth redirects to login page,
                    // so assume that's what's happened when we see a redirect at this point.
                    case HTTP_MOVED_TEMP:
                    case HTTP_UNAUTHORIZED:
                        if (logger.isDebugEnabled()) {
                            logger.debug("Received status code " + (responseCode == HTTP_MOVED_TEMP ? "302 (Redirect)" : "401 (Unauthorized)"));
                            for (final Map.Entry<String, List<String>> me : connection.getHeaderFields().entrySet()) {
                                logger.trace("Header {} : {}", me.getKey(), me.getValue());
                            }
                            logger.debug("Will request credentials for {}", url);
                        }
                        addBasicAuthorizationToHeaderMap(headers, getPasswordAuthentication(server));

                        if (attempts++ < 3) {
                            continue TRY_PUT;
                        }
                        throw new HttpException(responseCode, "Unable to connect to " + url.toString(), "Ugh");

                    case HTTP_CONFLICT:
                        throw new ConflictHttpException(getErrorEntity(connection));

                    default:
                        final StringBuilder message = new StringBuilder();
                        message.append(connection.getRequestMethod());
                        message.append(" to ").append(url).append(" failed ");
                        try {
                            final String entity = getErrorEntity(connection);
                            if (null != entity) {
                                message.append(": ").append(entity);
                            }
                        } catch (Throwable t) {
                            message.append(" - ").append(t.getMessage());
                        }
                        throw new HttpException(responseCode, connection.getResponseMessage(), message.toString());
                }
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
        }
    }

    private Map<String, String> getConnectionHeaders() {
        final XnatServer server = _settings.getCurrentXnatServer();
        final Map<String, String> headers = Maps.newLinkedHashMap(_defaultHeaders);
        if (server != null) {
            if (server.hasSessionId()) {
                headers.put("Cookie", Joiner.on("; ").join(server.getSessionCookies()));
            } else {
                addBasicAuthorizationToHeaderMap(headers, server.getPasswordAuthentication());
            }
        }
        return headers;
    }

    private static void setConnectionHeaders(final HttpURLConnection connection, final Map<String, String> headers) {
        for (final Map.Entry<String, String> header : headers.entrySet()) {
            if (!connection.getRequestProperties().containsKey(header.getKey())) {
                connection.setRequestProperty(header.getKey(), header.getValue());
            }
        }
    }

    private static String getErrorEntity(final HttpURLConnection connection) throws IOException {
        final InputStream errorStream = connection.getErrorStream();
        try {
            if (null != errorStream) {
                final ByteArrayOutputStream stream = new ByteArrayOutputStream();
                IOUtils.copy(stream, errorStream);
                if (stream.size() > 0) {
                    return stream.toString();
                }
            }
            return null;
        } finally {
            if (errorStream != null) {
                try {
                    errorStream.close();
                } catch (IOException ignored) {
                    // Just ignore this if it happens. This will allow exceptions from the top through and just not say
                    // anything if the close fails. Java gets unhappy about throwing exceptions from finally blocks.
                }
            }
        }
    }

    private void request(final String path, final String method) throws IOException {
        try {
            request(path, method, new EmptyRequest());
        } catch (IOException | RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private void request(final String path, final String method,
                         final InputStream in, final String mimeMediaType, final Integer contentLength,
                         final ResultProgressHandle progress)
            throws IOException {
        try {
            request(path, method, new StreamUploadProcessor(in, mimeMediaType, contentLength, progress));
        } catch (IOException | RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private void request(final String path, final String method,
                         final File f, final String mimeMediaType, final ResultProgressHandle progress)
            throws IOException {
        request(path, method, new FileInputStream(f),
                mimeMediaType, Long.valueOf(f.length()).intValue(), progress);
    }

    private PasswordAuthentication getPasswordAuthentication(final XnatServer server) {
        final PasswordAuthentication cached = server.getPasswordAuthentication();
        if (cached != null) {
            return cached;
        }
        final URL url = server.getUrl();
        final String prompt = "Enter credentials for the XNAT server at " + url;
        final PasswordAuthentication collected = Authenticator.requestPasswordAuthentication(url.getHost(), null, url.getPort(), url.getProtocol(), prompt, url.getProtocol());
        server.setPassword(collected.getPassword());
        return collected;
    }

    private static void makeInsecure() throws KeyManagementException, NoSuchAlgorithmException {
        // Install the all-trusting socket factory and host verifier
        final SSLContext context = SSLContext.getInstance("SSL");
        context.init(null, TRUSTING_MANAGER, new SecureRandom());

        HttpsURLConnection.setDefaultSSLSocketFactory(context.getSocketFactory());
        HttpsURLConnection.setDefaultHostnameVerifier(TRUSTING_VERIFIER);
    }

    private static void makeSecure() throws KeyManagementException, NoSuchAlgorithmException {
        // Install the all-trusting socket factory and host verifier
        HttpsURLConnection.setDefaultSSLSocketFactory(DEFAULT_SOCKET_FACTORY);
        HttpsURLConnection.setDefaultHostnameVerifier(DEFAULT_VERIFIER);
    }

    private static final HostnameVerifier DEFAULT_VERIFIER       = HttpsURLConnection.getDefaultHostnameVerifier();
    private static final SSLSocketFactory DEFAULT_SOCKET_FACTORY = HttpsURLConnection.getDefaultSSLSocketFactory();

    private static final TrustManager[] TRUSTING_MANAGER = new TrustManager[]{new X509TrustManager() {
        public X509Certificate[] getAcceptedIssuers() {
            return null;
        }

        public void checkClientTrusted(final X509Certificate[] certs, final String authType) {
        }

        public void checkServerTrusted(final X509Certificate[] certs, final String authType) {
        }
    }};

    // Create all-trusting host name verifier
    private static final HostnameVerifier TRUSTING_VERIFIER = new HostnameVerifier() {
        public boolean verify(String hostname, SSLSession session) {
            return true;
        }
    };

    private static final Logger logger = LoggerFactory.getLogger(RestServer.class);
    private static final String GET    = "GET", PUT = "PUT", POST = "POST";
    private static final String AUTHORIZATION_HEADER = "Authorization";

    private final UploadAssistantSettings _settings;
    private final Map<String, String>     _defaultHeaders;
}
