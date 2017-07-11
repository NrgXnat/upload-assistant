/*
 * upload-assistant: org.nrg.xnat.upload.ui.PreferencesAction
 * XNAT http://www.xnat.org
 * Copyright (c) 2017, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */

package org.nrg.xnat.upload.ui;

import com.google.common.base.Function;
import org.apache.commons.lang3.StringUtils;
import org.nrg.xnat.upload.util.Messages;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.beans.PropertyChangeListener;
import java.net.*;
import java.text.NumberFormat;

import static javax.swing.GroupLayout.Alignment.BASELINE;
import static org.nrg.xnat.upload.application.UploadAssistant.getSettings;

/**
 * This class displays the preferences dialog and changes any application settings as requested by the user.
 */
public class PreferencesAction extends AbstractAction {
    public PreferencesAction(final JFrame component, final PropertyChangeListener listener) {
        super(Messages.getMessage("menu.preferences.title"));

        _parent = component;
        _listener = listener;

        putValue(Action.MNEMONIC_KEY, KeyEvent.VK_P);
        putValue(Action.ACCELERATOR_KEY, KeyStroke.getKeyStroke("control P"));
    }

    @Override
    public void actionPerformed(final ActionEvent event) {
        _log.info("Now performing the action {}", event.getActionCommand());
        PreferencesDialog.showDialog(_parent, _listener);
    }

    private static class PreferencesDialog extends AssistantDialog {
        public static void showDialog(final JFrame parent, final PropertyChangeListener listener) {
            final PreferencesDialog dialog = new PreferencesDialog(parent, listener);
            dialog.setModal(true);
            dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
            dialog.setVisible(true);
        }

        private PreferencesDialog(final JFrame parent, final PropertyChangeListener listener) {
            super(parent, Messages.getMessage("menu.preferences.title"), true);

            _hasProxySpecified = getSettings().hasProxySpecified();
            _useProxy          = new JCheckBox(Messages.getMessage("preferences.proxy.use.label"), _hasProxySpecified);
            _address           = new JTextField();
            _port              = new JFormattedTextField(PORT_FORMAT);
            _username          = new JTextField();
            _password          = new JPasswordField();

            final ImageIcon backgroundImage = new ImageIcon(getClass().getResource("/images/xnat-splash.png"));
            setSize(backgroundImage.getIconWidth(), backgroundImage.getIconHeight());

            final JTabbedPane tabs = new JTabbedPane();
            tabs.addTab(Messages.getMessage("preferences.tabs.preferences"), getPrefsPane(listener));
            tabs.addTab(Messages.getMessage("preferences.tabs.proxy"), getProxyPane());

            add(new JPanel(new BorderLayout()) {{
                add(tabs, BorderLayout.NORTH);
                add(getButtonPanel(), BorderLayout.SOUTH);
            }});
        }

        private JPanel getPrefsPane(final PropertyChangeListener listener) {
            return new JPanel(new FlowLayout(FlowLayout.LEFT)) {{
                add(new JButton(Messages.getMessage("preferences.clear.label")) {{
                    addActionListener(new ClearPreferencesAction(PreferencesDialog.this, getSettings(), listener));
                }});
            }};
        }

        private JPanel getProxyPane() {
            final JLabel addressLabel  = new JLabel(Messages.getLabel("preferences.proxy.address"));
            final JLabel portLabel     = new JLabel(Messages.getLabel("preferences.proxy.port"));
            final JLabel usernameLabel = new JLabel(Messages.getLabel("preferences.proxy.username"));
            final JLabel passwordLabel = new JLabel(Messages.getLabel("preferences.proxy.password"));

            addressLabel.setLabelFor(_address);
            portLabel.setLabelFor(_port);
            usernameLabel.setLabelFor(_username);
            passwordLabel.setLabelFor(_password);

            final EnableProxyControlsFunction enable = new EnableProxyControlsFunction(_address, _port, _username, _password);
            enable.apply(_hasProxySpecified);
            _useProxy.addActionListener(new UseProxyActionListener(enable));
            if (_hasProxySpecified) {
                final Proxy             proxy        = getSettings().getProxy();
                final InetSocketAddress proxyAddress = (InetSocketAddress) proxy.address();
                _address.setText(proxyAddress.getHostName());
                _port.setText(Integer.toString(proxyAddress.getPort()));
                final String proxyAuth = getSettings().getProxyAuth();
                if (StringUtils.isNotBlank(proxyAuth)) {
                    final String[] atoms = proxyAuth.split(":");
                    _username.setText(atoms[0]);
                    _password.setText(atoms[1]);
                } else {
                    _username.setText("");
                    _password.setText("");
                }
            }

            final JPanel proxy = new JPanel();
            final GroupLayout layout = new GroupLayout(proxy) {{
                setAutoCreateContainerGaps(true);
            }};
            proxy.setLayout(layout);

            final GroupLayout.SequentialGroup horizontal = layout.createSequentialGroup();
            horizontal.addGroup(layout.createParallelGroup().addComponent(_useProxy).addComponent(addressLabel).addComponent(portLabel).addComponent(usernameLabel).addComponent(passwordLabel));
            horizontal.addGroup(layout.createParallelGroup().addComponent(_useProxy).addComponent(_address).addComponent(_port).addComponent(_username).addComponent(_password));
            layout.setHorizontalGroup(horizontal);

            final GroupLayout.SequentialGroup vertical = layout.createSequentialGroup();
            vertical.addGroup(layout.createParallelGroup(BASELINE).addComponent(_useProxy));
            vertical.addGroup(layout.createParallelGroup(BASELINE).addComponent(addressLabel).addComponent(_address));
            vertical.addGroup(layout.createParallelGroup(BASELINE).addComponent(portLabel).addComponent(_port));
            vertical.addGroup(layout.createParallelGroup(BASELINE).addComponent(usernameLabel).addComponent(_username));
            vertical.addGroup(layout.createParallelGroup(BASELINE).addComponent(passwordLabel).addComponent(_password));
            layout.setVerticalGroup(vertical);

            return proxy;
        }

        private JPanel getButtonPanel() {
            final JButton save = new JButton(Messages.getMessage("button.save")) {{
                addActionListener(new ActionListener() {
                    public void actionPerformed(final ActionEvent event) {
                        if (_useProxy.isSelected()) {
                            try {
                                getSettings().setProxy(UIUtils.formatProxyUrl(_address.getText(), _port.getText(), _username.getText(), _password.getPassword()));
                            } catch (URISyntaxException e) {
                                JOptionPane.showMessageDialog(getParent(),
                                                              Messages.getDialogFormattedMessage("preferences.proxy.error.message", e.getMessage()),
                                                              Messages.getMessage("preferences.proxy.error.title"),
                                                              JOptionPane.ERROR_MESSAGE);
                                return;
                            }
                        } else {
                            getSettings().clearProxy();
                        }
                        dispose();
                    }
                });
            }};

            final JButton cancel = new JButton(Messages.getMessage("button.cancel")) {{
                addActionListener(new ActionListener() {
                    public void actionPerformed(final ActionEvent event) {
                        dispose();
                    }
                });
            }};

            return new JPanel() {{
                setLayout(new FlowLayout(FlowLayout.RIGHT));
                add(save);
                add(cancel);
            }};
        }
        private final boolean        _hasProxySpecified;
        private final JCheckBox      _useProxy;
        private final JTextField     _address;
        private final JTextField     _port;
        private final JTextField     _username;
        private final JPasswordField _password;
    }

    private static class EnableProxyControlsFunction implements Function<Boolean, Void> {
        private EnableProxyControlsFunction(final JTextField address, final JTextField port, final JTextField username, final JPasswordField password) {
            _address = address;
            _port = port;
            _username = username;
            _password = password;
        }

        @Override
        public Void apply(final Boolean enable) {
            _address.setEnabled(enable);
            _port.setEnabled(enable);
            _username.setEnabled(enable);
            _password.setEnabled(enable);
            return null;
        }

        private final JTextField     _address;
        private final JTextField     _port;
        private final JTextField     _username;
        private final JPasswordField _password;
    }

    private static class UseProxyActionListener implements ActionListener {
        private UseProxyActionListener(final Function<Boolean, Void> enable) {
            _enable = enable;
        }

        @Override
        public void actionPerformed(final ActionEvent event) {
            _enable.apply(((JCheckBox) event.getSource()).isSelected());
        }

        private final Function<Boolean, Void> _enable;
    }

    private static final Logger _log = LoggerFactory.getLogger(AboutAction.class);

    private static final NumberFormat PORT_FORMAT = NumberFormat.getIntegerInstance();

    static {
        PORT_FORMAT.setMaximumIntegerDigits(4);
        PORT_FORMAT.setGroupingUsed(false);
    }

    private final JFrame                 _parent;
    private final PropertyChangeListener _listener;
}
