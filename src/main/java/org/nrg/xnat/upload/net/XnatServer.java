package org.nrg.xnat.upload.net;

/**
 * Contains data about an XNAT server instance.
 */
public class XnatServer {
    public XnatServer(final String name, final String url, final String username) {
        _name = name;
        _url = url;
        _username = username;
    }

    public XnatServerSaveInfo getSaveInfo() {
        return _saveInfo;
    }

    public void setSaveInfo(final XnatServerSaveInfo saveInfo) {
        _saveInfo = saveInfo;
    }

    public String getName() {
        return _name;
    }

    public String getUrl() {
        return _url;
    }

    public String getUsername() {
        return _username;
    }

    private final String             _name;
    private final String             _url;
    private final String             _username;
    private       XnatServerSaveInfo _saveInfo;
}
