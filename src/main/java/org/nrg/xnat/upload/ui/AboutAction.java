/*
 * upload-assistant: org.nrg.xnat.upload.ui.ExitAction
 * XNAT http://www.xnat.org
 * Copyright (c) 2016, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */

package org.nrg.xnat.upload.ui;

import org.apache.commons.lang3.StringUtils;
import org.nrg.framework.ui.TraceableGridBagPanel;
import org.nrg.xnat.upload.util.Messages;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.text.DateFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;

public class AboutAction extends AbstractAction {
    public static final String APPLICATION_NAME         = "application.name";
    public static final String APPLICATION_VERSION      = "application.version";
    public static final String APPLICATION_VENDOR       = "application.vendor";
    public static final String APPLICATION_BUILD_DATE   = "application.build.date";
    public static final String APPLICATION_BUILD_NUMBER = "application.build.number";
    public static final String APPLICATION_BUILD_COMMIT = "application.build.commit";

    public AboutAction(final JFrame component, final UploadAssistantSettings settings) {
        super(Messages.getMessage("menu.about.title"));
        _component = component;
        _name = settings.getProperty(APPLICATION_NAME);
        _version = settings.getProperty(APPLICATION_VERSION);
        _vendor = settings.getProperty(APPLICATION_VENDOR);
        _buildDate = settings.getProperty(APPLICATION_BUILD_DATE);
        _buildNumber = settings.getProperty(APPLICATION_BUILD_NUMBER);
        _buildCommit = settings.getProperty(APPLICATION_BUILD_COMMIT, "Unknown");
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        _log.info("Now performing the action {}", e.getActionCommand());
        AboutDialog.showDialog(_component, _name, _version, _vendor, _buildNumber, _buildCommit, _buildDate);
    }

    private static class AboutDialog extends AssistantDialog {
        public static void showDialog(final Frame parent, final String name, final String version, final String vendor, final String buildNumber, final String buildCommit, final String buildDate) {
            final AboutDialog dialog = new AboutDialog(parent, name, version, vendor, buildNumber, buildCommit, parseBuildDate(buildDate));
            dialog.setVisible(true);
        }

        private static Date parseBuildDate(final String buildDate) {
            try {
                return FORMATTER.parse(StringUtils.removePattern(buildDate, "Z$"));
            } catch (ParseException e) {
                return new Date();
            }
        }

        private AboutDialog(final Frame parent, final String name, final String version, final String vendor, final String buildNumber, final String buildCommit, final Date buildDate) {
            super(parent, Messages.getMessage("menu.about.title", name), true);

            final Insets standardInsets = new Insets(5, 5, 5, 5);
            final JPanel panel = new TraceableGridBagPanel();

            add(panel);

            final JLabel nameAndVersionLabel = new JLabel(Messages.getMessage("menu.about.message.name", name, version));
            final JLabel vendorLabel = new JLabel(Messages.getMessage("menu.about.message.vendor", vendor));
            final JLabel buildLabel = new JLabel(Messages.getMessage("menu.about.message.build", buildNumber, buildCommit, buildDate));
            final JButton close = new JButton(Messages.getMessage("menu.about.close")) {{
                addActionListener(new ActionListener() {
                    public void actionPerformed(ActionEvent event) {
                        dispose();
                    }
                });
            }};

            panel.add(nameAndVersionLabel, new GridBagConstraints() {{
                gridx = 0;
                gridy = 0;
                ipadx = ipady = 5;
                anchor = GridBagConstraints.FIRST_LINE_START;
                insets = standardInsets;
            }});
            panel.add(vendorLabel, new GridBagConstraints() {{
                gridx = 0;
                gridy = 1;
                ipadx = ipady = 5;
                anchor = GridBagConstraints.FIRST_LINE_START;
                insets = standardInsets;
            }});
            panel.add(buildLabel, new GridBagConstraints() {{
                gridx = 0;
                gridy = 2;
                ipadx = ipady = 5;
                anchor = GridBagConstraints.FIRST_LINE_START;
                insets = standardInsets;
            }});
            panel.add(close, new GridBagConstraints() {{
                gridx = 1;
                gridy = 3;
                ipadx = ipady = 5;
                anchor = GridBagConstraints.LAST_LINE_END;
                fill = GridBagConstraints.HORIZONTAL;
                insets = standardInsets;
            }});

            setModalityType(ModalityType.APPLICATION_MODAL);
            setDefaultCloseOperation(DISPOSE_ON_CLOSE);
            setSize(600, 300);
        }

        private static final DateFormat FORMATTER = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss");

    }

    private static final Logger _log = LoggerFactory.getLogger(AboutAction.class);

    private final JFrame _component;
    private final String _name;
    private final String _version;
    private final String _vendor;
    private final String _buildDate;
    private final String _buildNumber;
    private final String _buildCommit;
}
