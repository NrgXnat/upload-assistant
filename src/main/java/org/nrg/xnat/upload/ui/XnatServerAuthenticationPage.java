/*
 * upload-assistant: org.nrg.xnat.upload.ui.SelectSessionPage
 * XNAT http://www.xnat.org
 * Copyright (c) 2016, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */
package org.nrg.xnat.upload.ui;

import org.netbeans.spi.wizard.Wizard;
import org.netbeans.spi.wizard.WizardPage;
import org.netbeans.spi.wizard.WizardPanelNavResult;
import org.nrg.framework.net.JSESSIONIDCookie;
import org.nrg.xnat.upload.net.ApplicationAuthenticator;
import org.nrg.xnat.upload.net.RestServer;
import org.nrg.xnat.upload.util.Messages;

import java.awt.*;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.prefs.Preferences;

public final class XnatServerAuthenticationPage extends WizardPage {
    public static final  String PRODUCT_NAME     = "*authentication*";
    private static final String STEP_DESCRIPTION = "Log into XNAT";
    private static final String LONG_DESCRIPTION = "You can select an XNAT server that's already been defined or specify the address and credentials for a new XNAT server.";

    private Map<String, Map<String, String>> _servers;

    private XnatServerAuthenticationPanel _current;
    private RestServer                    _xnat;

    public static String getDescription() {
        return STEP_DESCRIPTION;
    }

    private final ExecutorService executor = LoggingThreadPoolExecutor.newCachedThreadPool();

    private ApplicationAuthenticator _authenticator = null;

    public XnatServerAuthenticationPage(final Preferences preferences) throws Exception {
        setLayout(new BorderLayout());
        setLongDescription(LONG_DESCRIPTION);


    }

    /**
     * Controls whether the user should be allowed to click the Next button. The primary condition for this is that the
     * user entered an XNAT server address and was authenticated with the specified credentials.
     *
     * @param stepName The name of the current wizard step.
     * @param settings Any settings for the wizard.
     * @param wizard   The wizard reference object.
     *
     * @return {@link WizardPanelNavResult#PROCEED} if the user has properly authenticated.
     */
    @Override
    public WizardPanelNavResult allowNext(String stepName, Map settings, Wizard wizard) {
        return _authenticator == null ? WizardPanelNavResult.REMAIN_ON_PAGE : WizardPanelNavResult.PROCEED;
    }

    /*
     * (non-Javadoc)
     * @see org.netbeans.spi.wizard.WizardPage#recycle()
     */
    @Override
    protected void recycle() {
        removeAll();
    }

    /*
     * (non-Javadoc)
     * @see org.netbeans.spi.wizard.WizardPage#renderingPage()
     */
    @Override
    protected void renderingPage() {
        if (_authenticator == null) {
        }
    }

    /*
     * (non-Javadoc)
     * @see org.netbeans.spi.wizard.WizardPage#validateContents(java.awt.Component, java.lang.Object)
     */
    @Override
    protected String validateContents(final Component component, final Object event) {
        return _authenticator == null ? Messages.getMessage("Please enter the URL for an XNAT server and valid credentials.") : null;
    }
}
