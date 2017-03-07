package org.nrg.xnat.upload.net;

import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.StringUtils;
import org.nrg.xnat.upload.ui.UIUtils;

import java.net.HttpCookie;
import java.net.MalformedURLException;
import java.net.PasswordAuthentication;
import java.net.URL;
import java.util.prefs.Preferences;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Contains data about an XNAT server instance.
 */
public class XnatServer {
    public XnatServer(final String url) throws MalformedURLException {
        this(url, null, null);
    }

    public XnatServer(final String url, final String username) throws MalformedURLException {
        this(url, username, null);
    }

    @Override
    public String toString() {
        return _name;
    }

    public XnatServer(final String url, final String username, final char[] password) throws MalformedURLException {
        this(UIUtils.getCleanUrl(UIUtils.getUrlExtrapolateProtocol(url)), username, password);
    }

    public XnatServer(final URL url) {
        this(url, null, null);
    }

    public XnatServer(final URL url, final String username) {
        this(url, username, null);
    }

    public XnatServer(final URL url, final String username, final char[] password) {
        _url = UIUtils.getCleanUrl(url);

        // TODO: For now, use the URL host as a stand-in for a readable name.
        _name = _url.getHost();

        if (StringUtils.isNotBlank(username)) {
            _username = username;
            _password = password;
        } else {
            final String userInfo = url.getUserInfo();
            if (userInfo != null) {
                final Matcher matcher = USER_INFO_PATTERN.matcher(userInfo);
                if (matcher.matches()) {
                    _username = matcher.group(1);
                    _password = matcher.group(2).toCharArray();
                }
            }
        }
    }

    public String getName() {
        return _name;
    }

    public URL getUrl() {
        return _url;
    }

    public String getUsername() {
        return _username;
    }

    public void setUsername(final String username) {
        _username = username;
    }

    public char[] getPassword() {
        return _password;
    }

    public void setPassword(final char[] password) {
        _password = password;
    }

    public PasswordAuthentication getPasswordAuthentication() {
        if (StringUtils.isNotBlank(_username) && ArrayUtils.isNotEmpty(_password)) {
            return new PasswordAuthentication(_username, _password);
        }
        return null;
    }

    public HttpCookie getSessionCookie() {
        if (StringUtils.isNotBlank(_jSessionId)) {
            return new HttpCookie("JSESSIONID", _jSessionId);
        }
        return null;
    }

    public void setSessionId(final String jSessionId) {
        _jSessionId = jSessionId;
    }

    public String getSiteWideAnonScript() {
        return _siteWideAnonScript;
    }

    public void setSiteWideAnonScript(final String siteWideAnonScript) {
        _siteWideAnonScript = siteWideAnonScript;
    }

    public void persist(final Preferences preferences) {
        preferences.put("url", _url.toString());
        preferences.put("username", _username);
    }

    private static final Pattern USER_INFO_PATTERN = Pattern.compile("([^:@/]*):([^:@]*)");

    private final String _name;
    private final URL    _url;
    private       String _username;
    private       char[] _password;
    private       String _jSessionId;
    private       String _siteWideAnonScript;
}
