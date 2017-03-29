/*
 * upload-assistant: org.nrg.xnat.upload.ui.SelectSessionPage
 * XNAT http://www.xnat.org
 * Copyright (c) 2016, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */
package org.nrg.xnat.upload.ui;

import com.google.common.collect.Lists;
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

import javax.swing.*;
import javax.swing.event.ListDataEvent;
import javax.swing.event.ListDataListener;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.net.PasswordAuthentication;
import java.util.Collections;
import java.util.Comparator;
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
        _unsavedComparator = new Comparator<String>() {
            @Override
            public int compare(final String first, final String second) {
                final boolean isFirstBlank = StringUtils.isBlank(first);
                final boolean isSecondBlank = StringUtils.isBlank(second);
                if (isFirstBlank && isSecondBlank) {
                    return 0;
                }
                if (isFirstBlank) {
                    return -1;
                }
                if (isSecondBlank) {
                    return 1;
                }
                final Matcher firstMatcher = _unsavedTemplate.matcher(first);
                final Matcher secondMatcher = _unsavedTemplate.matcher(second);
                final boolean isFirstUnsaved = firstMatcher.matches();
                final boolean isSecondUnsaved = secondMatcher.matches();
                if (isFirstUnsaved && !isSecondUnsaved) {
                    return 1;
                } else if (!isFirstUnsaved && isSecondUnsaved) {
                    return -1;
                }
                return first.compareTo(second);
            }
        };

        final JPanel container = new TraceableGridBagPanel(false);

        _serverList = new JComboBox<>();
        _address = new JTextField();
        _allowUnverifiedHttps = new JCheckBox(Messages.getMessage("xnatserverauthenticationpage.controls.unverifiedssl"));
        _username = new JTextField();
        _password = new JPasswordField();

        final Component parent = this;

        _save = new JButton(Messages.getMessage("xnatserverauthenticationpage.controls.save")) {{
            addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(final ActionEvent event) {
                    final XnatServer server = getXnatServerFromControls();
                    if (server == null) {
                        final String address = _address.getText();
                        UIUtils.handleUserError(parent, Messages.getMessage("xnatserverauthenticationpage.invalidserver.message", address), Messages.getMessage("xnatserverauthenticationpage.invalidserver.title", address), JOptionPane.INFORMATION_MESSAGE);
                    } else {
                        _settings.saveServer(server);
                        populateServerList();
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
                    final List<String> servers = _settings.getXnatServerNames();
                    if (servers.size() > 0) {
                        _settings.setCurrentXnatServer(servers.get(0));
                        final XnatServer server = _settings.getCurrentXnatServer();
                        _address.setText(server.getAddress());
                        configureAllowUnverifiedHttpsCheckbox(server.isAllowUnverifiedHttps());
                        _username.setText(server.getUsername());
                        final PasswordAuthentication authentication = server.getPasswordAuthentication();
                        if (authentication != null) {
                            _password.setText(new String(authentication.getPassword()));
                        }
                    } else {
                        clearSettings();
                    }
                    populateServerList();
                }
            });
        }};

        final JLabel urlLabel = new JLabel(Messages.getMessage("xnatserverauthenticationpage.controls.address"));
        urlLabel.setLabelFor(_address);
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
        container.add(_address, CONSTRAINTS_FIELDS);
        container.add(new JPanel(), CONSTRAINTS_LABELS);
        container.add(_allowUnverifiedHttps, CONSTRAINTS_FIELDS);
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
        final XnatServer server = getXnatServerFromControls();
        try {
            _xnat.verifyServer(server);
            _settings.setCurrentXnatServer(server);
            return WizardPanelNavResult.PROCEED;
        } catch (XnatConnectionException e) {
            final String address = server.getAddress();
            final String message, title;
            switch (e.getFailure()) {
                case AuthenticationFailed:
                    message = Messages.getMessage("xnatserverauthenticationpage.authenticationfailed.message", address);
                    title = Messages.getMessage("xnatserverauthenticationpage.authenticationfailed.title");
                    break;

                case Unauthorized:
                    message = Messages.getMessage("xnatserverauthenticationpage.unauthorized.message", address);
                    title = Messages.getMessage("xnatserverauthenticationpage.unauthorized.title");
                    break;

                case NotAnXnatServer:
                    message = Messages.getMessage("xnatserverauthenticationpage.notanxnat.message", address);
                    title = Messages.getMessage("xnatserverauthenticationpage.notanxnat.title");
                    break;

                case UnverifiedHttps:
                    message = Messages.getMessage("xnatserverauthenticationpage.unverified.message", address);
                    title = Messages.getMessage("xnatserverauthenticationpage.unverified.title");
                    break;

                case EmptyAddress:
                case InvalidAddress:
                    message = Messages.getMessage("xnatserverauthenticationpage.invalidserver.message", address);
                    title = Messages.getMessage("xnatserverauthenticationpage.invalidserver.title");
                    break;

                case Unsupported:
                    message = Messages.getMessage("xnatserverauthenticationpage.unsupported.message", address, e.getMessage());
                    title = Messages.getMessage("xnatserverauthenticationpage.unsupported.title");
                    break;

                case SystemError:
                    message = Messages.getMessage("xnatserverauthenticationpage.systemerror.message", address, e.getMessage());
                    title = Messages.getMessage("xnatserverauthenticationpage.systemerror.title");
                    break;

                default:
                    message = Messages.getMessage("xnatserverauthenticationpage.unknown.message", address, e.getMessage());
                    title = Messages.getMessage("xnatserverauthenticationpage.unknown.title");
                    break;
            }

            JOptionPane.showMessageDialog(this, message, title, JOptionPane.WARNING_MESSAGE);
            setProblem(message);
            return WizardPanelNavResult.REMAIN_ON_PAGE;
        }
    }

    /**
     * Renders the page. This is where controls can be set up and populated, etc.
     */
    @Override
    protected void renderingPage() {
        populateServerList();

        final XnatServer current = _settings.getCurrentXnatServer();

        if (current != null) {
            _address.setText(current.getAddress());
            configureAllowUnverifiedHttpsCheckbox(current.isAllowUnverifiedHttps());
            _username.setText(current.getUsername());
            _delete.setEnabled(true);
        } else {
            _address.setText("");
            configureAllowUnverifiedHttpsCheckbox(false);
            _username.setText("");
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
        if (component instanceof JComboBox && event instanceof ActionEvent) {
            final ActionEvent actionEvent = (ActionEvent) event;
            if (StringUtils.equals("comboBoxChanged", actionEvent.getActionCommand())) {
                final String selected = (String) _serverList.getSelectedItem();
                if (StringUtils.isNotBlank(selected)) {
                    final Matcher matcher = _unsavedTemplate.matcher(selected);
                    final String stripped = matcher.matches() ? matcher.group("server") : selected;
                    final XnatServer server = _settings.setCurrentXnatServer(stripped);
                    if (server != null) {
                        final XnatServer current = _settings.getCurrentXnatServer();
                        _address.setText(current.getAddress());
                        configureAllowUnverifiedHttpsCheckbox(current.isAllowUnverifiedHttps());
                        _username.setText(current.getUsername());
                        final PasswordAuthentication authentication = current.getPasswordAuthentication();
                        if (authentication != null) {
                            // TODO: We may not want to do this due to security concerns.
                            _password.setText(new String(authentication.getPassword()));
                        } else {
                            _password.setText("");
                        }
                        _delete.setEnabled(true);
                    } else {
                        _delete.setEnabled(false);
                    }
                }
                _save.setEnabled(false);
            }
        }

        configureAllowUnverifiedHttpsCheckbox(null);

        final boolean completeInfo = isCompleteInfo();
        if (!completeInfo) {
            if (_save.isEnabled()) {
                _save.setEnabled(false);
            }
        } else {
            final XnatServer configured = getXnatServerFromControls();
            final String name = configured.getName();
            if (_settings.hasServer(name)) {
                final XnatServer stored = _settings.getXnatServer(name);
                _serverList.setSelectedItem(name);
                _settings.setCurrentXnatServer(configured);
                _save.setEnabled(!stored.equals(configured));
            } else {
                populateServerList();
                _save.setEnabled(true);
            }
        }
        return completeInfo && ArrayUtils.isNotEmpty(_password.getPassword()) ? null : Messages.getMessage("xnatserverauthenticationpage.incomplete.message");
    }

    /**
     * Gets a transient instance of {@link XnatServer} based on the values currently specified in the page controls. If
     * invalid values are specified (e.g. malformed URL), this method returns null.
     *
     * @return A transient instance of {@link XnatServer} if valid values are specified, null otherwise.
     */
    protected XnatServer getXnatServerFromControls() {
        final String address = _address.getText();
        final Boolean allowUnverifiedHttps = _allowUnverifiedHttps.isEnabled() && _allowUnverifiedHttps.isSelected();
        final String username = _username.getText();
        final char[] password = _password.getPassword();

        final XnatServer configuredXnatServer = new XnatServer(address, allowUnverifiedHttps, username, password);
        final String name = configuredXnatServer.getName();
        if (_settings.hasServer(name)) {
            _settings.getXnatServer(name).setPassword(password);
        }
        return configuredXnatServer;
    }

    /**
     * Clears the server list of all items, then re-populates from the list of stored servers. If the current values in
     * the address and username boxes don't match an existing server definition, they will be added to the server list
     * as an unsaved option.
     */
    protected void populateServerList() {
        // The name and isSaved tells us if we'll set the configured or current server in the list.
        final String name;
        final boolean isSaved;
        if (isCompleteInfo()) {
            final XnatServer configured = getXnatServerFromControls();
            isSaved = _settings.hasServer(configured.getName());
            if (!isSaved) {
                name = Messages.getMessage("xnatserverauthenticationpage.unsavedsite", configured.getName());
            } else {
                name = configured.getName();
            }
        } else {
            final XnatServer current = _settings.getCurrentXnatServer();
            if (current != null) {
                name = current.getName();
                isSaved = true;
            } else {
                name = null;
                isSaved = false;
            }
        }

        final List<String> servers = _settings.getXnatServerNames();
        if (StringUtils.isNotBlank(name) && !servers.contains(name)) {
            servers.add(name);
        }
        Collections.sort(servers, _unsavedComparator);

        if (servers.size() > 0) {
            _serverList.setModel(new ServerListComboBoxModel(servers, name));
            _serverList.setEnabled(servers.size() > 1);

            if (isSaved && StringUtils.isNotBlank(name)) {
                _settings.setCurrentXnatServer(name);
            } else {
                _settings.unsetCurrentXnatServer();
            }
        } else {
            _serverList.setModel(new ServerListComboBoxModel(Messages.getMessage("xnatserverauthenticationpage.nosavedsites")));
            _serverList.setEnabled(false);
        }
        _save.setEnabled(!isSaved);
    }

    private void clearSettings() {
        _address.setText("");
        _allowUnverifiedHttps.setSelected(false);
        _allowUnverifiedHttps.setEnabled(false);
        _username.setText("");
        _password.setText("");
    }

    /**
     * If the current value for the {@link #_address Address text box} is specified as an HTTP URL, the {@link
     * #_allowUnverifiedHttps Allow Unverified HTTPS checkbox} is disabled. Otherwise, the checkbox is enabled and set to
     * the submitted value.
     */
    private void configureAllowUnverifiedHttpsCheckbox(final Boolean allowUnverifiedHttps) {
        final String address = _address.getText();
        if (StringUtils.isNotBlank(address) && !address.startsWith("http:")) {
            if (!_allowUnverifiedHttps.isEnabled()) {
                _allowUnverifiedHttps.setEnabled(true);
            }
            if (allowUnverifiedHttps != null && _allowUnverifiedHttps.isSelected() != allowUnverifiedHttps) {
                _allowUnverifiedHttps.setSelected(allowUnverifiedHttps);
            }
        } else {
            _allowUnverifiedHttps.setSelected(false);
            _allowUnverifiedHttps.setEnabled(false);
        }
    }

    /**
     * Indicates whether the server info can be saved. This attempts to create an {@link XnatServer} instance from the
     * current control values. If that fails, this indicates the current info isn't valid and thus can't be saved. If
     * the instance is created, but equals the values set for the {@link UploadAssistantSettings#getCurrentXnatServer()}
     * instance, save is also not allowed since nothing would change. This does not consider whether the password field
     * has been populated.
     *
     * @return Returns <b>true</b> if the server can be saved, <b>false</b> otherwise.
     */
    private boolean isCompleteInfo() {
        return StringUtils.isNoneBlank(_address.getText(), _username.getText());
    }

    private static class ServerListComboBoxModel implements ComboBoxModel<String> {
        ServerListComboBoxModel(final List<String> servers, final String name) {
            _servers = servers;
            _index = StringUtils.isNotBlank(name) && _servers.contains(name) ? _servers.indexOf(name) : 0;
        }

        ServerListComboBoxModel(final String message) {
            _servers = Lists.newArrayList(message);
            _index = 0;
        }

        @Override
        public void setSelectedItem(final Object name) {
            final String server = (String) name;
            final int start = _index;
            if (!_servers.contains(server)) {
                _servers.add(server);
                Collections.sort(_servers);
            }
            _index = _servers.indexOf(server);

            for (final ListDataListener listener : _listeners) {
                listener.contentsChanged(new ListDataEvent(this, ListDataEvent.CONTENTS_CHANGED, start, _index));
            }
        }

        @Override
        public Object getSelectedItem() {
            return _servers.get(_index);
        }

        @Override
        public int getSize() {
            return _servers.size();
        }

        @Override
        public String getElementAt(final int index) {
            return _servers.get(index);
        }

        @Override
        public void addListDataListener(final ListDataListener listener) {
            _listeners.add(listener);
        }

        @Override
        public void removeListDataListener(final ListDataListener listener) {
            _listeners.remove(listener);
        }

        private       int          _index;
        private final List<String> _servers;
        private final List<ListDataListener> _listeners = Lists.newArrayList();
    }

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
    private final Comparator<String>      _unsavedComparator;

    private final JComboBox<String> _serverList;
    private final JTextField        _address;
    private final JCheckBox         _allowUnverifiedHttps;
    private final JTextField        _username;
    private final JPasswordField    _password;
    private final JButton           _save;
    private final JButton           _delete;
}
