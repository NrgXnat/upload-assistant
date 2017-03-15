/*
 * upload-assistant: org.nrg.xnat.upload.ui.SelectSessionPage
 * XNAT http://www.xnat.org
 * Copyright (c) 2016, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */
package org.nrg.xnat.upload.ui;

import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.StringUtils;
import org.netbeans.spi.wizard.Wizard;
import org.netbeans.spi.wizard.WizardPage;
import org.netbeans.spi.wizard.WizardPanelNavResult;
import org.nrg.framework.ui.TraceableGridBagPanel;
import org.nrg.xnat.upload.net.RestServer;
import org.nrg.xnat.upload.net.XnatConnectionException;
import org.nrg.xnat.upload.net.XnatServer;
import org.nrg.xnat.upload.util.Messages;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.IOException;
import java.net.URL;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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
        _unsavedTemplate = Pattern.compile("^" + Messages.getMessage("xnatserverauthenticationpage.unsavedsite", "(?<server>.*)") + "$");

        final JPanel container = new TraceableGridBagPanel(false);

        _serverList = new JComboBox<String>() {{
            addItemListener(new ItemListener() {
                @Override
                public void itemStateChanged(final ItemEvent event) {
                    switch (event.getStateChange()) {
                        case ItemEvent.DESELECTED:
                            _settings.unsetCurrentXnatServer();
                            _save.setEnabled(false);
                            _delete.setEnabled(false);
                            break;

                        case ItemEvent.SELECTED:
                            final String selected = (String) event.getItem();
                            final Matcher matcher = _unsavedTemplate.matcher(selected);
                            final String stripped = matcher.matches() ? matcher.group("server") : selected;
                            final XnatServer server = _settings.setCurrentXnatServer(stripped);
                            if (server != null) {
                                final URL url = _settings.getCurrentXnatServer().getUrl();
                                _url.setText(url.toString());
                                if (_settings.getCurrentXnatServer().isAllowInsecureHttps() != null) {
                                    _allowInsecureHttps.setSelected(_settings.getCurrentXnatServer().isAllowInsecureHttps());
                                } else {
                                    _allowInsecureHttps.setEnabled(false);
                                }
                                _username.setText(_settings.getCurrentXnatServer().getUsername());
                                _delete.setEnabled(true);
                            } else {
                                _delete.setEnabled(false);
                            }
                            _save.setEnabled(false);
                            break;
                    }
                    alertThePosse(_serverList, event);
                }
            });
        }};

        _url = new JTextField() {{
            addKeyListener(new KeyAdapter() {
                @Override
                public void keyReleased(final KeyEvent event) {
                    final String url = _url.getText();
                    if (StringUtils.isNotBlank(url)) {
                        if (url.startsWith("http:")) {
                            _allowInsecureHttps.setEnabled(false);
                        } else if (url.startsWith("https:")) {
                            _allowInsecureHttps.setEnabled(true);
                        }
                    }
                    _save.setEnabled(canSaveXnatServer());
                    alertThePosse(_url, event);
                }
            });
        }};

        _allowInsecureHttps = new JCheckBox(Messages.getMessage("xnatserverauthenticationpage.controls.insecuressl")) {{
            addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(final ActionEvent event) {
                    _save.setEnabled(canSaveXnatServer());
                    alertThePosse(_allowInsecureHttps, event);
                }
            });
        }};

        _username = new JTextField() {{
            addKeyListener(new KeyAdapter() {
                @Override
                public void keyReleased(final KeyEvent event) {
                    _save.setEnabled(canSaveXnatServer());
                    alertThePosse(_username, event);
                }
            });
        }};

        _password = new JPasswordField() {{
            addKeyListener(new KeyAdapter() {
                @Override
                public void keyReleased(final KeyEvent event) {
                    _save.setEnabled(canSaveXnatServer());
                    alertThePosse(_password, event);
                }
            });
        }};

        final Component parent = this;

        _save = new JButton(Messages.getMessage("xnatserverauthenticationpage.controls.save")) {{
            addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(final ActionEvent event) {
                    try {
                        final XnatServer server = getXnatServerFromControls();
                        if (server == null) {
                            final String url = _url.getText();
                            UIUtils.handleUserError(parent, Messages.getMessage("xnatserverauthenticationpage.invalidserver.message", url), Messages.getMessage("xnatserverauthenticationpage.invalidserver.title", url), JOptionPane.INFORMATION_MESSAGE);
                        } else {
                            if (_settings.hasServer(server.getName())) {
                                _settings.saveServer(server);
                            } else {
                                _settings.saveServer(server);
                                populateServerList();
                            }
                            _settings.setCurrentXnatServer(server);
                            _serverList.setSelectedItem(server.getName());
                        }
                    } catch (IOException e) {
                        final String errorMessage = Messages.getMessage("xnatserverauthenticationpage.ioerror.message", e.getMessage());
                        UIUtils.handleApplicationError(parent, errorMessage);
                        _log.error(errorMessage, e);
                    }
                }
            });
        }};

        _delete = new JButton(Messages.getMessage("xnatserverauthenticationpage.controls.delete")) {{
            addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(final ActionEvent e) {
                    final String toBeDeleted = _settings.getCurrentXnatServer().getName();
                    _settings.deleteServer(toBeDeleted);
                    populateServerList();
                }
            });
        }};

        final JLabel urlLabel = new JLabel(Messages.getMessage("xnatserverauthenticationpage.controls.address"));
        urlLabel.setLabelFor(_url);
        final JLabel usernameLabel = new JLabel(Messages.getMessage("xnatserverauthenticationpage.controls.username"));
        usernameLabel.setLabelFor(_username);
        final JLabel passwordLabel = new JLabel(Messages.getMessage("xnatserverauthenticationpage.controls.password"));
        passwordLabel.setLabelFor(_password);

        final JPanel buttonBar = new JPanel() {{
            add(_save);
            add(_delete);
        }};

        container.add(_serverList, CONSTRAINTS_SPANNERS);
        container.add(urlLabel, CONSTRAINTS_LABELS);
        container.add(_url, CONSTRAINTS_FIELDS);
        container.add(new JPanel(), CONSTRAINTS_LABELS);
        container.add(_allowInsecureHttps, CONSTRAINTS_FIELDS);
        container.add(usernameLabel, CONSTRAINTS_LABELS);
        container.add(_username, CONSTRAINTS_FIELDS);
        container.add(passwordLabel, CONSTRAINTS_LABELS);
        container.add(_password, CONSTRAINTS_FIELDS);
        container.add(buttonBar, CONSTRAINTS_FIELDS);

        add(container);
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
        try {
            final XnatServer server = getXnatServerFromControls();
            if (server != null) {
                _settings.setCurrentXnatServer(server);
                return WizardPanelNavResult.PROCEED;
            } else {
                return WizardPanelNavResult.REMAIN_ON_PAGE;
            }
        } catch (IOException e) {
            final String errorMessage = Messages.getMessage("xnatserverauthenticationpage.ioerror.message", e.getMessage());
            UIUtils.handleApplicationError(this, errorMessage);
            _log.error(errorMessage, e);
            return WizardPanelNavResult.REMAIN_ON_PAGE;
        }
    }

    /**
     * Renders the page. This is where controls can be set up and populated, etc.
     */
    @Override
    protected void renderingPage() {
        populateServerList();

        _url.setText(_settings.getCurrentXnatServer() == null ? "" : _settings.getCurrentXnatServer().getUrl().toString());
        _username.setText(_settings.getCurrentXnatServer() == null ? "" : _settings.getCurrentXnatServer().getUsername());

        _save.setEnabled(false);

        if (_settings.getCurrentXnatServer() != null) {
            _serverList.setSelectedItem(_settings.getCurrentXnatServer().getName());
            if (StringUtils.equals(_settings.getCurrentXnatServer().getUrl().getProtocol(), "https")) {
                _allowInsecureHttps.setSelected(_settings.getCurrentXnatServer().isAllowInsecureHttps());
            } else {
                _allowInsecureHttps.setEnabled(false);
            }
            _delete.setEnabled(true);
        } else {
            _delete.setEnabled(false);
        }
    }

    /**
     * Validates the contents of the page controls. This checks to see if all authentication values have been provided.
     *
     * @param component The component that triggered the validation check.
     * @param event     The event that triggered the validation check.
     *
     * @return Returns <b>null</b> if the contents are valid, otherwise returns a message indicating that the user needs
     * to provide complete authentication information.
     */
    @Override
    protected String validateContents(final Component component, final Object event) {
        return hasAllAuthValues() ? null : Messages.getMessage("xnatserverauthenticationpage.incomplete.message");
    }

    /**
     * This is required to propagate input events to the wizard framework on controls where we've added our own
     * listeners.
     *
     * @param component The component that the user interacted with (if it can be determined from the event) or null
     * @param event     The event that occurred.
     */
    private void alertThePosse(final Component component, final Object event) {
        userInputReceived(component, event);
    }

    /**
     * Gets a transient instance of {@link XnatServer} based on the values currently specified in the page controls. If
     * invalid values are specified (e.g. malformed URL), this method returns null.
     *
     * @return A transient instance of {@link XnatServer} if valid values are specified, null otherwise.
     */
    private XnatServer getXnatServerFromControls() throws IOException {
        final String url = _url.getText();
        final Boolean allowInsecureHttps = _allowInsecureHttps.isEnabled() && _allowInsecureHttps.isSelected();
        final String username = _username.getText();
        final char[] password = _password.getPassword();

        try {
            final XnatServer configuredXnatServer = _xnat.verifyServer(url, allowInsecureHttps, username, password);
            if (configuredXnatServer.equals(_settings.getCurrentXnatServer())) {
                _settings.getCurrentXnatServer().setPassword(password);
            } else if (_settings.getXnatServerNames().contains(configuredXnatServer.getName())) {
                _serverList.setSelectedItem(configuredXnatServer.getName());
            } else {
                populateServerList(configuredXnatServer.getName());
            }
            return configuredXnatServer;
        } catch (XnatConnectionException e) {
            switch (e.getFailure()) {
                case InsecureHttps:
                    final String insecureServerMessage = Messages.getMessage("xnatserverauthenticationpage.insecure.message", url);
                    JOptionPane.showMessageDialog(this, insecureServerMessage, Messages.getMessage("xnatserverauthenticationpage.insecure.title"), JOptionPane.WARNING_MESSAGE);
                    setProblem(insecureServerMessage);
                    break;

                case EmptyAddress:
                case InvalidAddress:
                    final String invalidServerMessage = Messages.getMessage("xnatserverauthenticationpage.invalidserver.message", url);
                    JOptionPane.showMessageDialog(this, invalidServerMessage, Messages.getMessage("xnatserverauthenticationpage.invalidserver.title"), JOptionPane.WARNING_MESSAGE);
                    setProblem(invalidServerMessage);
                    break;

                case Unsupported:
                    final String unsupportedMessage = Messages.getMessage("xnatserverauthenticationpage.unsupported.message", url, e.getMessage());
                    JOptionPane.showMessageDialog(this, unsupportedMessage, Messages.getMessage("xnatserverauthenticationpage.unsupported.title"), JOptionPane.WARNING_MESSAGE);
                    setProblem(unsupportedMessage);
                    break;

                case Unknown:
                    final String unknownMessage = Messages.getMessage("xnatserverauthenticationpage.unknown.message", url, e.getMessage());
                    JOptionPane.showMessageDialog(this, unknownMessage, Messages.getMessage("xnatserverauthenticationpage.unknown.title"), JOptionPane.WARNING_MESSAGE);
                    setProblem(unknownMessage);
                    break;
            }
            return null;
        }
    }

    /**
     * Indicates whether the server info can be saved. This attempts to create an {@link XnatServer} instance from the
     * current control values. If that fails, this indicates the current info isn't valid and thus can't be saved. If
     * the instance is created, but equals the values set for the {@link UploadAssistantSettings#getCurrentXnatServer()}
     * instance, save is also not allowed since nothing would change.
     *
     * @return Returns <b>true</b> if the server can be saved, <b>false</b> otherwise.
     */
    private boolean canSaveXnatServer() {
        final String url = _url.getText();
        final Boolean allowInsecureHttps = _allowInsecureHttps.isEnabled() && _allowInsecureHttps.isSelected();
        final String username = _username.getText();
        final char[] password = _password.getPassword();
        final boolean isComplete = StringUtils.isNoneBlank(url, username) && ArrayUtils.isNotEmpty(password);
        if (!isComplete) {
            return false;
        }
        final XnatServer current = _settings.getCurrentXnatServer();
        return current == null || !current.matches(url, allowInsecureHttps, username);
    }

    /**
     * Clears the server list of all items, then re-populates from the list of stored servers.
     */
    private void populateServerList() {
        populateServerList(null);
    }

    /**
     * Clears the server list of all items, adds the unsaved server name to the top of the list, then re-populates from
     * the list of stored servers.
     *
     * @param unsaved The name of the current unsaved server.
     */
    private void populateServerList(final String unsaved) {
        _serverList.removeAllItems();

        final List<String> servers = _settings.getXnatServerNames();
        Collections.sort(servers);

        final boolean addedUnsaved = StringUtils.isNotBlank(unsaved);
        if (addedUnsaved) {
            servers.add(0, Messages.getMessage("xnatserverauthenticationpage.unsavedsite", unsaved));
        }
        if (servers.size() > 0) {
            _serverList.setEnabled(servers.size() > 1);
            for (final String server : servers) {
                _serverList.addItem(server);
            }
            if (!addedUnsaved && _settings.getCurrentXnatServer() != null) {
                _serverList.setSelectedItem(_settings.getCurrentXnatServer().getName());
            } else {
                _serverList.setSelectedIndex(0);
                _settings.setCurrentXnatServer(addedUnsaved ? unsaved : _serverList.getItemAt(0));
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

    private final UploadAssistantSettings _settings;
    private final RestServer              _xnat;
    private final Pattern                 _unsavedTemplate;

    private final JComboBox<String> _serverList;
    private final JTextField        _url;
    private final JCheckBox         _allowInsecureHttps;
    private final JTextField        _username;
    private final JPasswordField    _password;
    private final JButton           _save;
    private final JButton           _delete;

}
