/*
 * upload-assistant: org.nrg.xnat.upload.ui.SelectProjectPage
 * XNAT http://www.xnat.org
 * Copyright (c) 2016, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */
package org.nrg.xnat.upload.ui;

import org.json.JSONException;
import org.netbeans.spi.wizard.WizardPage;
import org.nrg.framework.generics.GenericUtils;
import org.nrg.xnat.upload.data.Project;
import org.nrg.xnat.upload.net.RestServer;
import org.nrg.xnat.upload.util.Messages;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.*;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import java.awt.*;
import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Vector;

public final class SelectProjectPage extends WizardPage implements ListSelectionListener {
    private static final long serialVersionUID = 1L;

    public static final  String PRODUCT_NAME     = "project";
    private static final String STEP_DESCRIPTION = "Select project";
    private static final String LONG_DESCRIPTION = "Select the project to which you will upload a session";

    private static final String PROJECTS_REST_PATH = "/data/projects?permissions=edit&dataType=xnat:subjectData";

    private static final Logger logger = LoggerFactory.getLogger(SelectProjectPage.class);

    private transient final UploadAssistantSettings _settings;
    private transient final RestServer              xnat;
    private final           JList<String>           list;
    private final           Dimension               dimension;

    public static String getDescription() {
        return STEP_DESCRIPTION;
    }

    public SelectProjectPage(final UploadAssistantSettings settings, final RestServer xnat, final Dimension dimension) throws IOException, JSONException {
        super();

        _settings = settings;
        this.xnat = xnat;

        // We could just load the JList with Project objects.  Instead, we load it with
        // labels and create the Projects dynamically upon selection, because the Project
        // constructor spins off threads to retrieve the contained subjects and sessions.
        // This is smart if we're creating one Project at a time, but troublesome when
        // creating lots of Projects.
        logger.trace("initializing SelectProjectPage; querying XNAT for project labels");
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        list = new JList<>();
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.addListSelectionListener(this);
        list.addMouseListener(new DoubleClickListener(this));

        this.dimension = dimension;

        setOpaque(true);
        setLongDescription(LONG_DESCRIPTION);
        setCursor(Cursor.getDefaultCursor());
    }

    /*
     * (non-Javadoc)
     * @see org.netbeans.spi.wizard.WizardPage#recycle()
     */
    public void recycle() {
        removeAll();
    }

    /*
     * (non-Javadoc)
     * @see org.netbeans.spi.wizard.WizardPage#renderingPage()
     */
    public void renderingPage() {
        logger.trace("rendering SelectProjectPage");
        try {
            //noinspection unchecked
            final List<String> projects = GenericUtils.convertToTypedList(xnat.getValues(PROJECTS_REST_PATH, "id"), String.class);
            if (projects.size() > 0) {
                Collections.sort(projects);
                list.setListData(new Vector<>(projects));
                list.setEnabled(true);
                logger.trace("SelectProjectPage ready with projects {}", Arrays.toString(list.getComponents()));
            } else {
                list.setListData(new Vector<>(Collections.singletonList(Messages.getMessage("selectprojectpage.noprojects.message", _settings.getCurrentXnatServer().getAddress()))));
                list.setEnabled(false);
                logger.trace("SelectProjectPage has no projects for server ", _settings.getCurrentXnatServer().getAddress());
            }
        } catch (IOException e) {
            logger.error("An error occurred trying to retrieve the list of projects from the current server at " + _settings.getCurrentXnatServer().getAddress(), e);
        }
        final JScrollPane pane = new JScrollPane(list);
        if (null != dimension) {
            pane.setPreferredSize(dimension);
        }
        add(pane);
    }

    /*
     * (non-Javadoc)
     * @see org.netbeans.spi.wizard.WizardPage#validateContents(java.awt.Component, java.lang.Object)
     */
    protected String validateContents(final Component component, final Object o) {
        if (1 != list.getSelectedIndices().length) {
            return "";
        } else {
            return null;
        }
    }

    /*
     * (non-Javadoc)
     * @see javax.swing.event.ListSelectionListener#valueChanged(javax.swing.event.ListSelectionEvent)
     */
    public void valueChanged(final ListSelectionEvent e) {
        if (!e.getValueIsAdjusting()) {    // wait until selection is complete
            final Project old = (Project) getWizardData(PRODUCT_NAME);
            if (null != old) {
                old.dispose();
            }
            putWizardData(PRODUCT_NAME, new Project(list.getSelectedValue(), xnat, getWizardDataMap()));
        }
    }

    /*
     * (non-Javadoc)
     * @see java.awt.Component#toString()
     */
    public String toString() {
        final Project old = (Project) getWizardData(PRODUCT_NAME);
        return null == old ? "" : old.toString();
    }
}
