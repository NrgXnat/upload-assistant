/*
 * upload-assistant: org.nrg.xnat.upload.ui.LinkSource
 * XNAT http://www.xnat.org
 * Copyright (c) 2016, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */

package org.nrg.xnat.upload.ui;

import javax.swing.*;
import java.awt.*;
import java.net.URL;

public interface LinkSource {
    JLabel getLinkForResource(final Component component, String label, URL url);
}
