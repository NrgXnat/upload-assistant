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
import org.netbeans.spi.wizard.WizardPage;
import org.nrg.framework.ui.TraceableGridBagPanel;
import org.nrg.xnat.upload.net.XnatServer;
import org.nrg.xnat.upload.util.Messages;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.net.MalformedURLException;
import java.util.Collections;
import java.util.List;

public final class XnatServerAuthenticationPage extends WizardPage {
    public static final  String PRODUCT_NAME     = "*authentication*";
    private static final String STEP_DESCRIPTION = "Log into XNAT";
    private static final String LONG_DESCRIPTION = "Select an XNAT server that's already been defined or add credentials for a new server.";
    private static final String SELECT_A_SERVER  = "(Select a server...)";

    private static final Logger _log = LoggerFactory.getLogger(XnatServerAuthenticationPage.class);

    private final JPanel                  _container;
    private final UploadAssistantSettings _settings;
    private       XnatServer              _current;

    public static String getDescription() {
        return STEP_DESCRIPTION;
    }

    public XnatServerAuthenticationPage(final UploadAssistantSettings settings) throws Exception {
        setLayout(new BorderLayout());
        setLongDescription(LONG_DESCRIPTION);

        _settings = settings;
        _container = new TraceableGridBagPanel(false);
        add(_container);
    }

    /*
     * (non-Javadoc)
     * @see org.netbeans.spi.wizard.WizardPage#renderingPage()
     */
    @Override
    protected void renderingPage() {
        _serverList = new JComboBox<>();
        populateServerList();

        final JButton save = new JButton("Save");
        final JButton delete = new JButton("Delete");

        _url = new JTextField(_current == null ? "" : _current.getUrl().toString());
        final JLabel urlLabel = new JLabel("Server Address:");
        urlLabel.setLabelFor(_url);
        _username = new JTextField(_current == null ? "" : _current.getUsername());
        final JLabel usernameLabel = new JLabel("Username:");
        usernameLabel.setLabelFor(_username);
        _password = new JPasswordField();
        final JLabel passwordLabel = new JLabel("Password:");
        passwordLabel.setLabelFor(_password);

        save.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(final ActionEvent e) {
                final String url = _url.getText();
                final String username = _username.getText();
                final char[] password = _password.getPassword();
                try {
                    final XnatServer server;
                    if (_settings.hasServer(url)) {
                        server = _settings.getXnatServer(url);
                        server.setUsername(username);
                        server.setPassword(password);
                        _settings.saveServer(server);
                    } else {
                        server = new XnatServer(url, username, password);
                        _settings.saveServer(server);
                        _serverList.removeAllItems();
                        populateServerList();
                    }
                    _current = server;
                    _serverList.setSelectedItem(server.getName());
                } catch (MalformedURLException e1) {
                    setProblem(Messages.getMessage("authenticationpage.invalidurl", url));
                }
            }
        });

        delete.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(final ActionEvent e) {
                _settings.deleteServer(_current.getName());
                final int index = _serverList.getSelectedIndex();
                _serverList.removeItem(_current.getName());
                final int itemCount = _serverList.getItemCount();
                if (itemCount > 1) {
                    if (index < itemCount) {
                        _serverList.setSelectedIndex(index - 1);
                    } else {
                        _serverList.setSelectedIndex(index);
                    }
                } else {
                    _serverList.setSelectedIndex(0);
                }
            }
        });

        _serverList.addItemListener(new ItemListener() {
            @Override
            public void itemStateChanged(final ItemEvent event) {
                int index = _serverList.getSelectedIndex();
                final String server = _serverList.getItemAt(index);
                if (StringUtils.equals(SELECT_A_SERVER, server)) {
                    _current = null;
                    _url.setText("");
                    _username.setText("");
                    _password.setText("");
                    save.setEnabled(false);
                    delete.setEnabled(false);
                } else if (_current == null || !StringUtils.equals(_current.getUrl().toString(), server)) {
                    _current = _settings.getXnatServer(server);
                    _url.setText(_current.getUrl().toString());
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
                if (StringUtils.isNotBlank(url) && !save.isEnabled()) {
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
        _container.add(usernameLabel, CONSTRAINTS_LABELS);
        _container.add(_username, CONSTRAINTS_FIELDS);
        _container.add(passwordLabel, CONSTRAINTS_LABELS);
        _container.add(_password, CONSTRAINTS_FIELDS);
        _container.add(buttonBar, CONSTRAINTS_FIELDS);

        _current = _settings.getCurrentXnatServer();
        if (_current != null) {
            _serverList.setSelectedItem(_current.getName());
        } else {
            save.setEnabled(false);
            delete.setEnabled(false);
        }
    }

    /*
     * (non-Javadoc)
     * @see org.netbeans.spi.wizard.WizardPage#validateContents(java.awt.Component, java.lang.Object)
     */
    @Override
    protected String validateContents(final Component component, final Object event) {
        return hasAllAuthValues() ? null : Messages.getMessage("authenticationpage.entercredentials");
    }

    private void populateServerList() {
        final List<String> servers = _settings.getXnatServerNames();
        if (servers.size() > 0) {
            _serverList.setEnabled(true);
            Collections.sort(servers);
            for (final String server : servers) {
                _serverList.addItem(server);
            }
        } else {
            _serverList.addItem(Messages.getMessage("authenticationpage.nosavedsites"));
            _serverList.setEnabled(false);
        }
    }

    private boolean hasAllAuthValues() {
        return StringUtils.isNotBlank(_url.getText()) && StringUtils.isNotBlank(_username.getText()) && _password.getPassword() != null && _password.getPassword().length > 0;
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

    private JComboBox<String> _serverList;
    private JTextField        _url;
    private JTextField        _username;
    private JPasswordField    _password;
}
