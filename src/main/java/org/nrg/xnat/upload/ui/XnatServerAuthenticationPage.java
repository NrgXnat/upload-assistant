/*
 * upload-assistant: org.nrg.xnat.upload.ui.SelectSessionPage
 * XNAT http://www.xnat.org
 * Copyright (c) 2016, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */
package org.nrg.xnat.upload.ui;

import org.apache.commons.lang3.StringUtils;
import org.netbeans.spi.wizard.Wizard;
import org.netbeans.spi.wizard.WizardPage;
import org.netbeans.spi.wizard.WizardPanelNavResult;
import org.nrg.framework.ui.TraceableGridBagPanel;
import org.nrg.xnat.upload.net.RestServer;
import org.nrg.xnat.upload.net.XnatServer;
import org.nrg.xnat.upload.util.Messages;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public final class XnatServerAuthenticationPage extends WizardPage {
    public static final String PRODUCT_NAME = "*authentication*";

    public static String getDescription() {
        return Messages.getStepDescription(XnatServerAuthenticationPage.class);
    }

    public XnatServerAuthenticationPage(final UploadAssistantSettings settings, final RestServer xnat) throws Exception {
        setLayout(new BorderLayout());
        setLongDescription(Messages.getLongDescription(this.getClass()));

        _settings = settings;
        _xnat = xnat;

        _container = new TraceableGridBagPanel(false);
        add(_container);
    }

    /**
     * Renders the page. This is where controls can be set up and populated, etc.
     */
    @Override
    protected void renderingPage() {
        _serverList = new JComboBox<>();
        populateServerList();

        final JButton save = new JButton(Messages.getMessage("xnatserverauthenticationpage.controls.save"));
        final JButton delete = new JButton(Messages.getMessage("xnatserverauthenticationpage.controls.delete"));

        _url = new JTextField(_current == null ? "" : _current.getUrl().toString());
        final JLabel urlLabel = new JLabel(Messages.getMessage("xnatserverauthenticationpage.controls.address"));
        urlLabel.setLabelFor(_url);
        _allowInsecureHttps = new JCheckBox(Messages.getMessage("xnatserverauthenticationpage.controls.insecuressl"), false);
        _username = new JTextField(_current == null ? "" : _current.getUsername());
        final JLabel usernameLabel = new JLabel(Messages.getMessage("xnatserverauthenticationpage.controls.username"));
        usernameLabel.setLabelFor(_username);
        _password = new JPasswordField();
        final JLabel passwordLabel = new JLabel(Messages.getMessage("xnatserverauthenticationpage.controls.password"));
        passwordLabel.setLabelFor(_password);

        final Component parent = this;

        save.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(final ActionEvent e) {
                final XnatServer server = getXnatServerFromControls();
                if (server == null) {
                    final String url = _url.getText();
                    UIUtils.handleUserError(parent, Messages.getMessage("xnatserverauthenticationpage.invalidurl.message", url), Messages.getMessage("xnatserverauthenticationpage.invalidurl.title", url), JOptionPane.INFORMATION_MESSAGE);
                } else {
                    if (_settings.hasServer(server.getName())) {
                        _settings.saveServer(server);
                    } else {
                        _settings.saveServer(server);
                        populateServerList();
                    }
                    _current = server;
                    _serverList.setSelectedItem(server.getName());
                }
            }
        });

        delete.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(final ActionEvent e) {
                final String toBeDeleted = _current.getName();
                _settings.deleteServer(toBeDeleted);
                populateServerList();
            }
        });

        _serverList.addItemListener(new ItemListener() {
            @Override
            public void itemStateChanged(final ItemEvent event) {
                int index = _serverList.getSelectedIndex();
                final String server = _serverList.getItemAt(index);
                if (_current == null || !StringUtils.equals(_current.getName(), server)) {
                    _current = _settings.getXnatServer(server);
                    final URL url = _current.getUrl();
                    _url.setText(url.toString());
                    if (StringUtils.equals(url.getProtocol(), "https")) {
                        _allowInsecureHttps.setSelected(_current.isAllowInsecureHttps());
                    } else {
                        _allowInsecureHttps.setEnabled(false);
                    }
                    _username.setText(_current.getUsername());
                    save.setEnabled(true);
                    delete.setEnabled(true);
                }
            }
        });

        _url.addKeyListener(new KeyAdapter() {
            @Override
            public void keyTyped(final KeyEvent e) {
                final String url = _url.getText();
                if (StringUtils.isNotBlank(url)) {
                    if (url.startsWith("http:")) {
                        _allowInsecureHttps.setEnabled(false);
                    } else if (url.startsWith("https:")) {
                        _allowInsecureHttps.setEnabled(true);
                    }
                    save.setEnabled(true);
                    delete.setEnabled(true);
                }
            }
        });

        final JPanel buttonBar = new JPanel();
        buttonBar.add(save);
        buttonBar.add(delete);

        _container.add(_serverList, CONSTRAINTS_SPANNERS);
        _container.add(urlLabel, CONSTRAINTS_LABELS);
        _container.add(_url, CONSTRAINTS_FIELDS);
        _container.add(new JPanel(), CONSTRAINTS_LABELS);
        _container.add(_allowInsecureHttps, CONSTRAINTS_FIELDS);
        _container.add(usernameLabel, CONSTRAINTS_LABELS);
        _container.add(_username, CONSTRAINTS_FIELDS);
        _container.add(passwordLabel, CONSTRAINTS_LABELS);
        _container.add(_password, CONSTRAINTS_FIELDS);
        _container.add(buttonBar, CONSTRAINTS_FIELDS);

        _current = _settings.getCurrentXnatServer();
        if (_current != null) {
            _serverList.setSelectedItem(_current.getName());
            if (StringUtils.equals(_current.getUrl().getProtocol(), "https")) {
                _allowInsecureHttps.setSelected(_current.isAllowInsecureHttps());
            } else {
                _allowInsecureHttps.setEnabled(false);
            }
        } else {
            save.setEnabled(false);
            delete.setEnabled(false);
        }
    }

    /**
     * Indicates whether the user can proceed to the next page. For this page, the values in the various controls will
     * be used to authenticate against the target XNAT server. If authentication fails, the user is informed in a
     * message dialog and not allowed to proceed. If authentication is successful, the authentication information is
     * cached and set as the {@link UploadAssistantSettings#setCurrentXnatServer(String) current server}. The user is
     * allowed to proceed to the next page.
     *
     * @param stepName The name of the current step.
     * @param settings Any settings for the current step.
     * @param wizard   The current wizard.
     *
     * @return Returns <b>WizardPanelNavResult.REMAIN_ON_PAGE</b> if the user hasn't entered valid URL and
     * authentication credentials, <b>WizardPanelNavResult.PROCEED</b> otherwise.
     */
    @Override
    public WizardPanelNavResult allowNext(final String stepName, final Map settings, final Wizard wizard) {
        final String message = validateContents(this, null);
        if (message != null) {
            UIUtils.handleUserError(this, message, Messages.getMessage("xnatserverauthenticationpage.entercredentials.title"));
            return WizardPanelNavResult.REMAIN_ON_PAGE;
        }

        final XnatServer server = getXnatServerFromControls();
        if (server == null) {
            UIUtils.handleUserError(this, Messages.getMessage("xnatserverauthenticationpage.entercredentials.message"), Messages.getMessage("xnatserverauthenticationpage.entercredentials.title"));
            return WizardPanelNavResult.REMAIN_ON_PAGE;
        }

        _settings.setCurrentXnatServer(server);

        try {
            final String authentication = _xnat.getUserAuthMessage();
            if (StringUtils.isNotBlank(authentication)) {
                server.setSessionId(authentication);
                return WizardPanelNavResult.PROCEED;
            } else {
                UIUtils.handleUserError(this, Messages.getMessage("xnatserverauthenticationpage.entercredentials.message"), Messages.getMessage("xnatserverauthenticationpage.entercredentials.title"));
            }
        } catch (IOException e) {
            UIUtils.handleApplicationError(this, Messages.getMessage("xnatserverauthenticationpage.ioerror.message", server.getName()));
            _log.error("An unknown I/O error occurred", e);
        }

        return WizardPanelNavResult.REMAIN_ON_PAGE;
    }

    /**
     * Validates the contents of the page controls.
     */
    @Override
    protected String validateContents(final Component component, final Object event) {
        return hasAllAuthValues() ? null : Messages.getMessage("xnatserverauthenticationpage.entercredentials.message");
    }

    private XnatServer getXnatServerFromControls() {
        final String url = _url.getText();
        final boolean allowInsecureHttps = _allowInsecureHttps.isEnabled() && _allowInsecureHttps.isSelected();
        final String username = _username.getText();
        final char[] password = _password.getPassword();
        try {
            return new XnatServer(url, allowInsecureHttps, username, password);
        } catch (MalformedURLException e) {
            return null;
        }
    }

    /**
     * Clears the server list of all items, then re-populates from the list of stored servers.
     */
    private void populateServerList() {
        _serverList.removeAllItems();
        final List<String> servers = _settings.getXnatServerNames();
        if (servers.size() > 0) {
            _serverList.setEnabled(true);
            Collections.sort(servers);
            for (final String server : servers) {
                _serverList.addItem(server);
            }
            if (_current != null) {
                _serverList.setSelectedItem(_current.getName());
            } else {
                _serverList.setSelectedIndex(0);
                _current = _settings.setCurrentXnatServer(_serverList.getItemAt(0));
            }
        } else {
            _serverList.addItem(Messages.getMessage("xnatserverauthenticationpage.nosavedsites"));
            _serverList.setEnabled(false);
        }
    }

    private boolean hasAllAuthValues() {
        return StringUtils.isNotBlank(_url.getText()) && StringUtils.isNotBlank(_username.getText()) && _password.getPassword() != null && _password.getPassword().length > 0;
    }

    private static final Logger _log = LoggerFactory.getLogger(XnatServerAuthenticationPage.class);

    private static final GridBagConstraints CONSTRAINTS_SPANNERS = new GridBagConstraints() {{
        gridx = gridy = 0;
        gridwidth = 2;
        weightx = 1;
        anchor = GridBagConstraints.WEST;
        fill = GridBagConstraints.HORIZONTAL;
        insets = new Insets(5, 5, 5, 5);
    }};

    private final static GridBagConstraints CONSTRAINTS_LABELS = new GridBagConstraints() {{
        gridx = 0;
        anchor = GridBagConstraints.LINE_START;
        fill = GridBagConstraints.HORIZONTAL;
    }};

    private final static GridBagConstraints CONSTRAINTS_FIELDS = new GridBagConstraints() {{
        gridx = 1;
        weightx = 1;
        anchor = GridBagConstraints.LINE_END;
        fill = GridBagConstraints.HORIZONTAL;
    }};

    private final JPanel                  _container;
    private final UploadAssistantSettings _settings;
    private final RestServer              _xnat;
    private       XnatServer              _current;

    private JComboBox<String> _serverList;
    private JTextField        _url;
    private JCheckBox         _allowInsecureHttps;
    private JTextField        _username;
    private JPasswordField    _password;
}
