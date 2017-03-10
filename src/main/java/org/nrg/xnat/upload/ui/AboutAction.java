/*
 * upload-assistant: org.nrg.xnat.upload.ui.ExitAction
 * XNAT http://www.xnat.org
 * Copyright (c) 2016, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */

package org.nrg.xnat.upload.ui;

import org.nrg.xnat.upload.util.Messages;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;

public class AboutAction extends AbstractAction {
    public static final String APPLICATION_NAME         = "application.name";
    public static final String APPLICATION_VERSION      = "application.version";
    public static final String APPLICATION_VENDOR       = "application.vendor";
    public static final String APPLICATION_BUILD_DATE   = "application.build.date";
    public static final String APPLICATION_BUILD_NUMBER = "application.build.number";
    public static final String APPLICATION_BUILD_COMMIT = "application.build.commit";

    public AboutAction(final Component component, final UploadAssistantSettings settings) {
        super(Messages.getMessage("menu.about.title"));
        _component = component;
        _settings = settings;
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        _log.info("Now performing the action {}", e.getActionCommand());
        final String name = _settings.getProperty(APPLICATION_NAME);
        final String version = _settings.getProperty(APPLICATION_VERSION);
        JOptionPane.showMessageDialog(_component, Messages.getMessage("menu.about.message", name, version));
    }

    private static final Logger _log = LoggerFactory.getLogger(AboutAction.class);

    private final Component               _component;
    private final UploadAssistantSettings _settings;
}
