/*
 * upload-assistant: org.nrg.xnat.upload.ui.XnatServerComboBoxModel
 * XNAT http://www.xnat.org
 * Copyright (c) 2017, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */

package org.nrg.xnat.upload.ui;

import com.google.common.collect.Lists;
import org.nrg.xnat.upload.net.XnatServer;

import java.util.*;
import javax.swing.*;

public class XnatServerComboBoxModel extends DefaultComboBoxModel<XnatServer> {
    public XnatServerComboBoxModel(final List<XnatServer> servers) {
        for (final XnatServer server : servers) {
            addElement(server);
        }
    }

    @Override
    public void addElement(final XnatServer server) {
        insertElementAt(server, 0);
    }

    @Override
    public void insertElementAt(final XnatServer element, int index) {
        int size = getSize();

        //  Determine where to insert element to keep model in sorted order
        for (index = 0; index < size; index++) {
            final XnatServer server = getElementAt(index);
            if (COMPARATOR.compare(server, element) > 0) {
                break;
            }
        }

        super.insertElementAt(element, index);

        //  Select an element when it is added to the beginning of the model
        if (index == 0 && element != null) {
            setSelectedItem(element);
        }
    }

    public List<String> getServerNames() {
        final List<String> serverNames = Lists.newArrayList();
        for (int index = 0; index < getSize(); index++) {
            serverNames.add(getElementAt(index).getName());
        }
        return serverNames;
    }

    private static final Comparator<XnatServer> COMPARATOR = new Comparator<XnatServer>() {
        @Override
        public int compare(final XnatServer first, final XnatServer second) {
            if (first == null && second == null) {
                return 0;
            }
            if (first == null) {
                return -1;
            }
            if (second == null) {
                return 1;
            }
            return first.getName().compareTo(second.getName());
        }
    };
}
