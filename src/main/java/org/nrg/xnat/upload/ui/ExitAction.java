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
import java.awt.event.WindowEvent;

public class ExitAction extends AbstractAction {
    public ExitAction(final Component component, final String applicationName) {
        super(Messages.getMessage("menu.info.title"));
        _component = component;
        _applicationName = applicationName;
    }

    @Override
    public void actionPerformed(final ActionEvent event) {
        _log.info("Now performing the action {}", event.getActionCommand());

        //  Find the active window before creating and dispatching the event
        final Window window = KeyboardFocusManager.getCurrentKeyboardFocusManager().getActiveWindow();

        if (window != null) {
            final int confirm = JOptionPane.showOptionDialog(_component,
                                                             Messages.getMessage("dialog.exit.message", _applicationName),
                                                             Messages.getMessage("dialog.exit.title"), JOptionPane.YES_NO_OPTION,
                                                             JOptionPane.QUESTION_MESSAGE, null, null, null);
            if (confirm == JOptionPane.YES_OPTION) {
                WindowEvent windowClosing = new WindowEvent(window, WindowEvent.WINDOW_CLOSING);
                window.dispatchEvent(windowClosing);
            }
        }
    }

    private static final Logger _log = LoggerFactory.getLogger(ExitAction.class);

    private final Component _component;
    private final String    _applicationName;
}
