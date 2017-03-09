package org.nrg.xnat.upload.net;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.StringUtils;
import org.nrg.xnat.upload.ui.UIUtils;

import java.net.HttpCookie;
import java.net.MalformedURLException;
import java.net.PasswordAuthentication;
import java.net.URL;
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
        this(UIUtils.getUrlExtrapolateProtocol(url), allowInsecureHttps, username, password);
    }

    public XnatServer(final URL url) throws MalformedURLException {
        this(url, false, null, null);
    }

    public XnatServer(final URL url, final boolean allowInsecureHttps, final String username) throws MalformedURLException {
        this(url, allowInsecureHttps, username, null);
    }

    public XnatServer(final URL url, final boolean allowInsecureHttps, final String username, final char[] password) throws MalformedURLException {
        _url = UIUtils.validateXnatServerUrl(url);
        _allowInsecureHttps = allowInsecureHttps;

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

    public boolean isAllowInsecureHttps() {
        return _allowInsecureHttps;
    }

    public void setAllowInsecureHttps(final boolean allowInsecureHttps) {
        _allowInsecureHttps = allowInsecureHttps;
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
    public HttpCookie getSessionCookie() {
        if (StringUtils.isNotBlank(_jSessionId)) {
            return new HttpCookie("JSESSIONID", _jSessionId);
        }
        return null;
    }

    public void setSessionId(final String jSessionId) {
        _jSessionId = jSessionId;
    }

    @JsonIgnore
    public String getSiteWideAnonScript() {
        return _siteWideAnonScript;
    }

    public void setSiteWideAnonScript(final String siteWideAnonScript) {
        _siteWideAnonScript = siteWideAnonScript;
    }

    @Override
    public String toString() {
        return getName();
    }

    private static final Pattern USER_INFO_PATTERN = Pattern.compile("(?<username>[^:@/]*):(?<password>[^:@]*)");

    private final URL     _url;
    private       boolean _allowInsecureHttps;
    private final String  _username;
    private final String  _name;
    private       char[]  _password;
    private       String  _jSessionId;
    private       String  _siteWideAnonScript;
}
