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

import java.net.*;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Contains data about an XNAT server instance.
 */
public class XnatServer {
    public XnatServer(final String url) throws MalformedURLException {
        this(url, false, null, null);
    }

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

    @JsonIgnore
    public String getName() {
        return _name;
    }

    public URL getUrl() {
        return _url;
    }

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
     * Sets the "allow insecure HTTPS" flag. This lets transactions ignore warnings about expired, self-signed, or
     * untrusted certificates when calling secure connections. This should only be used in development environments or
     * in circumstances where you are certain that the security certificate has not been compromised.
     *
     * If the {@link #getUrl() URL for the server instance} uses HTTP rather than HTTPS, the value set for this is
     * ignored.
     *
     * @param allowInsecureHttps Whether to allow insecure transactions.
     */
    public void setAllowInsecureHttps(final Boolean allowInsecureHttps) {
        if (_allowInsecureHttps != null) {
            _allowInsecureHttps = allowInsecureHttps;
        }
    }

    @JsonIgnore
    public char[] getPassword() {
        return _password;
    }

    public void setPassword(final char[] password) {
        _password = password;
    }

    @JsonIgnore
    public PasswordAuthentication getPasswordAuthentication() {
        if (StringUtils.isNotBlank(_username) && ArrayUtils.isNotEmpty(_password)) {
            return new PasswordAuthentication(_username, _password);
        }
        return null;
    }

    @JsonIgnore
    public List<HttpCookie> getSessionCookies() {
        return Lists.newArrayList(_cookies.values());
    }

    public void setSessionCookies(final String... cookies) {
        final List<HttpCookie> parsed = Lists.newArrayList();
        for (final String cookie : cookies) {
            parsed.addAll(HttpCookie.parse(cookie));
        }
        setSessionCookies(parsed);
    }

    public void setSessionCookies(final List<HttpCookie> cookies) {
        for (final HttpCookie cookie : cookies) {
            _cookies.put(cookie.getName(), cookie);
        }
    }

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
            setSessionCookies(cookies.toArray(new String[cookies.size()]));
        }
    }

    public boolean hasSessionId() {
        return _cookies.containsKey("JSESSIONID");
    }

    public void setSessionId(final String jSessionId) {
        setJSessionIdCookie(jSessionId);
    }

    @JsonIgnore
    public String getSiteWideAnonScript() {
        return _siteWideAnonScript;
    }

    public void setSiteWideAnonScript(final String siteWideAnonScript) {
        _siteWideAnonScript = siteWideAnonScript;
    }

    @Override
    public boolean equals(final Object o) {
        if (this == o) {
            return true;
        }

        if (!(o instanceof XnatServer)) {
            return false;
        }

        final XnatServer server = (XnatServer) o;

        return new EqualsBuilder()
                .append(isAllowInsecureHttps(), server.isAllowInsecureHttps())
                .append(getUrl(), server.getUrl())
                .append(getUsername(), server.getUsername())
                .append(getName(), server.getName())
                .isEquals();
    }

    @Override
    public int hashCode() {
        return new HashCodeBuilder(17, 37)
                .append(getUrl())
                .append(isAllowInsecureHttps())
                .append(getUsername())
                .append(getName())
                .toHashCode();
    }

    @Override
    public String toString() {
        return getName();
    }

    public boolean matches(final String url, final Boolean allowInsecureHttps, final String username) {
        return new EqualsBuilder().append(_url.toString(), url).append(_allowInsecureHttps, allowInsecureHttps).append(_username, username).isEquals();
    }

    private void setJSessionIdCookie(final String jSessionId) {
        _cookies.put("JSESSIONID", new HttpCookie("JSESSIONID", jSessionId));
    }

    private static final Pattern USER_INFO_PATTERN = Pattern.compile("(?<username>[^:@/]*):(?<password>[^:@]*)");

    private final URL     _url;
    private       Boolean _allowInsecureHttps;
    private final String  _username;
    private final String  _name;
    private       char[]  _password;
    private       String  _siteWideAnonScript;

    private final Map<String, HttpCookie> _cookies = Maps.newHashMap();
}
