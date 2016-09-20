/*
 * upload-assistant: org.nrg.xnat.upload.ui.AppletLinkSource
 * XNAT http://www.xnat.org
 * Copyright (c) 2016, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */

package org.nrg.xnat.upload.ui;

import org.nrg.xnat.upload.awt.MouseClickTriggeredCallable;
import org.nrg.xnat.upload.js.JSEval;
import org.nrg.xnat.upload.util.Messages;

import javax.swing.*;
import java.awt.*;
import java.net.URL;

public class AppletLinkSource implements LinkSource {
    @Override
    public JLabel getLinkForResource(final Component component, final String label, final URL url) {
        final JLabel link = new JLabel(Messages.getMessage(Messages.UPLOADRESULTPANEL_DEST_LINK, url, label));
        link.setCursor(Constants.LINK_CURSOR);
        final Object context = Constants.getContext();
        if (null != context) {
            final JSEval eval = new JSEval(context, String.format("this.open(\"%s\",'%s');", url, Constants.getWindowName()));
            link.addMouseListener(new MouseClickTriggeredCallable(eval));
        } else {
            UIUtils.handleUrlClick(component, url.toString());
        }
        return link;
    }
}
