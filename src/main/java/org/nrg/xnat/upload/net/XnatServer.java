package org.nrg.xnat.upload.net;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;
import org.nrg.xnat.upload.ui.UIUtils;

import javax.net.ssl.HttpsURLConnection;
import java.net.*;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Contains data about an XNAT server instance.
 */
public class XnatServer {
    @JsonCreator
    public XnatServer(@JsonProperty("url") final String url, @JsonProperty("allowInsecureHttps") final boolean allowInsecureHttps, @JsonProperty("username") final String username) throws MalformedURLException {
        this(url, allowInsecureHttps, username, null);
    }

    public XnatServer(final String url, final boolean allowInsecureHttps, final String username, final char[] password) throws MalformedURLException {
        this(new URL(url), allowInsecureHttps, username, password);
    }

    public XnatServer(final URL url, final boolean allowInsecureHttps, final String username, final char[] password) throws MalformedURLException {
        _url = UIUtils.validateXnatServerUrl(url);
        if (StringUtils.equals(url.getProtocol(), "https")) {
            _allowInsecureHttps = allowInsecureHttps;
        } else {
            _allowInsecureHttps = null;
        }

        if (StringUtils.isNotBlank(username)) {
            _username = username;
            _password = password;
        } else {
            final String userInfo = url.getUserInfo();
            if (StringUtils.isBlank(userInfo)) {
                _username = null;
                _password = null;
            } else {
                final Matcher matcher = USER_INFO_PATTERN.matcher(userInfo);
                if (matcher.matches()) {
                    _username = matcher.group(1);
                    _password = matcher.group(2).toCharArray();
                } else {
                    _username = null;
                    _password = null;
                }
            }
        }
        _name = UIUtils.formatXnatServerName(_url, _username);
    }

    public XnatServer(final HttpURLConnection connection, final boolean allowInsecureHttps, final String username, final char[] password) throws MalformedURLException {
        this(connection.getURL(), allowInsecureHttps, username, password);
        setSessionCookies(connection);
        setUsingInsecureHttps(connection);
    }

    /**
     * Gets the name of the server configuration. The name can't be set and is calculated based on the username and
     * server address without the protocol. For example, the URL <b>https://xnatdev.xnat.org</b> and username
     * <b>admin</b> would give a name like "admin @ xnatdev.xnat.org".
     *
     * @return Returns the server name.
     */
    @JsonIgnore
    public String getName() {
        return _name;
    }

    /**
     * Gets the URL for the configured server address.
     *
     * @return Returns the URL for the server.
     */
    public URL getUrl() {
        return _url;
    }

    /**
     * Gets the user for the configured server.
     *
     * @return Returns the username for the server.
     */
    public String getUsername() {
        return _username;
    }

    /**
     * Gets the "allow insecure HTTPS" flag. This lets transactions ignore warnings about expired, self-signed, or
     * untrusted certificates when calling secure connections. This should only be used in development environments or
     * in circumstances where you are certain that the security certificate has not been compromised.
     *
     * If the {@link #getUrl() URL for the server instance} uses HTTP rather than HTTPS, this method will always return
     * null.
     *
     * @return Returns <b>true</b> for servers using the HTTPS protocol if insecure HTTPS transactions are allowed and
     * <b>false</b> if not. Returns null if the URL is configured to use HTTP.
     */
    public Boolean isAllowInsecureHttps() {
        return _allowInsecureHttps;
    }

    /**
     * Indicates whether the connection to the server was made using insecure HTTPS. Like {@link #isAllowInsecureHttps()},
     * this method returns null when the URL does not use the HTTPS protocol. This is set to <b>true</b> when {@link
     * #isAllowInsecureHttps()} is set to <b>true</b> <i>and</i> the connection to the server required failing over to
     * an insecure HTTPS connection.
     *
     * @return Returns <b>true</b> if the server required using insecure HTTPS to connect.
     */
    @JsonIgnore
    public Boolean getUsingInsecureHttps() {
        return _usingInsecureHttps;
    }

    /**
     * Sets whether the connection was made using insecure HTTPS.
     *
     * @param connection The connection to set the insecure HTTPS flag from.
     */
    public void setUsingInsecureHttps(final HttpURLConnection connection) {
        _usingInsecureHttps = _allowInsecureHttps != null && _allowInsecureHttps && RestServer.isInsecureConnection(connection);
    }

    /**
     * Sets the password. Unlike the other properties on the server object, the password is transient, i.e. it is not
     * persisted with the server definition when saved. Note that you can't get the password from the object directly.
     * To get the password, call the {@link #getPasswordAuthentication()} method.
     *
     * @param password The password for accessing the XNAT server.
     */
    public void setPassword(final char[] password) {
        _password = password;
    }

    /**
     * Returns a password authentication object containing the username and password. Note that if either the username
     * or the password is blank, this method returns <b>null</b>.
     *
     * @return A password authentication object if the username and password are both specified, <b>null</b> otherwise.
     */
    @JsonIgnore
    public PasswordAuthentication getPasswordAuthentication() {
        if (StringUtils.isNotBlank(_username) && ArrayUtils.isNotEmpty(_password)) {
            return new PasswordAuthentication(_username, _password);
        }
        return null;
    }

    /**
     * Gets the saved session cookies for the current server.
     *
     * @return A list of saved session cookies.
     */
    @JsonIgnore
    public List<HttpCookie> getSessionCookies() {
        return Lists.newArrayList(_cookies.values());
    }

    /**
     * Sets the session cookies for the current server from the submitted connection. Any cookies on the connection that
     * already exist in the server's session cookie store will be overwritten.
     *
     * @param connection The connection from which cookies should be pulled.
     */
    public void setSessionCookies(final HttpURLConnection connection) {
        final Map<String, List<String>> fields = connection.getHeaderFields();
        final List<String> cookies = Lists.newArrayList();
        if (fields.containsKey("Cookie")) {
            cookies.addAll(fields.get("Cookie"));
        }
        if (fields.containsKey("Set-Cookie")) {
            cookies.addAll(fields.get("Set-Cookie"));
        }
        if (cookies.size() > 0) {
            for (final String cookie : cookies) {
                final List<HttpCookie> parsedCookies = HttpCookie.parse(cookie);
                for (final HttpCookie parsedCookie : parsedCookies) {
                    _cookies.put(parsedCookie.getName(), parsedCookie);
                }
            }
        }
    }

    /**
     * Indicates whether the server currently has a session ID cookie. Note that this doesn't guarantee that the session
     * cookie is still valid!
     *
     * @return Returns <b>true</b> if a session ID cookie is found, <b>false</b> otherwise.
     */
    public boolean hasSessionId() {
        return _cookies.containsKey("JSESSIONID");
    }

    /**
     * Sets the submitted session ID as the current session ID cookie for the server.
     *
     * @param jSessionId The session ID to set.
     */
    public void setSessionId(final String jSessionId) {
        _cookies.put("JSESSIONID", new HttpCookie("JSESSIONID", jSessionId));
    }

    /**
     * Gets the site-wide anonymization script for the current configured XNAT server.
     *
     * @return The site-wide anonymization script.
     */
    @JsonIgnore
    public String getSiteWideAnonScript() {
        return _siteWideAnonScript;
    }

    /**
     * Sets the site-wide anonymization script to the submitted value.
     *
     * @param siteWideAnonScript The script to set,.
     */
    public void setSiteWideAnonScript(final String siteWideAnonScript) {
        _siteWideAnonScript = siteWideAnonScript;
    }

    /**
     * Checks whether the submitted information matches the current server configuration.
     *
     * @param url                The URL to test.
     * @param allowInsecureHttps The insecure HTTPS flag to test.
     * @param username           The username to test.
     *
     * @return Returns true if the URL, insecure HTTPS flag, and username match the current server configuration
     * <i>if</i> the URL protocol is "https". Otherwise returns true if the URL and username match the current server
     * configuration.
     */
    public boolean matches(final String url, final Boolean allowInsecureHttps, final String username) {
        // Only test the allowInsecureHttps flag if the URL is secure.
        return _url.getProtocol().equals("https")
               ? new EqualsBuilder().append(_url.toString(), url).append(_allowInsecureHttps, allowInsecureHttps).append(_username, username).isEquals()
               : new EqualsBuilder().append(_url.toString(), url).append(_username, username).isEquals();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean equals(final Object object) {
        if (this == object) {
            return true;
        }

        if (!(object instanceof XnatServer)) {
            return false;
        }

        final XnatServer other = (XnatServer) object;

        return new EqualsBuilder()
                .append(isAllowInsecureHttps(), other.isAllowInsecureHttps())
                .append(getUrl(), other.getUrl())
                .append(getUsername(), other.getUsername())
                .append(getName(), other.getName())
                .isEquals();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int hashCode() {
        return new HashCodeBuilder(17, 37)
                .append(getUrl())
                .append(isAllowInsecureHttps())
                .append(getUsername())
                .append(getName())
                .toHashCode();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String toString() {
        return getName();
    }

    private static final Pattern USER_INFO_PATTERN = Pattern.compile("(?<username>[^:@/]*):(?<password>[^:@]*)");

    private final URL     _url;
    private final Boolean _allowInsecureHttps;
    private       Boolean _usingInsecureHttps;
    private final String  _username;
    private final String  _name;
    private       char[]  _password;
    private       String  _siteWideAnonScript;

    private final Map<String, HttpCookie> _cookies = Maps.newHashMap();
}
