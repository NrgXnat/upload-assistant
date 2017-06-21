/*
 * upload-assistant: org.nrg.xnat.upload.ui.SelectSubjectPage
 * XNAT http://www.xnat.org
 * Copyright (c) 2016, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */
package org.nrg.xnat.upload.ui;

import com.google.common.base.Joiner;
import org.apache.commons.lang3.StringUtils;
import org.json.JSONException;
import org.netbeans.spi.wizard.WizardPage;
import org.nrg.xnat.upload.application.UploadAssistant;
import org.nrg.xnat.upload.data.Project;
import org.nrg.xnat.upload.data.Subject;
import org.nrg.xnat.upload.net.HttpException;
import org.nrg.xnat.upload.util.Messages;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.*;
import javax.swing.event.ListSelectionEvent;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.IOException;
import java.util.Collection;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;

import static org.nrg.xnat.upload.application.UploadAssistant.getCurrentXnatServer;
import static org.nrg.xnat.upload.application.UploadAssistant.getSettings;

public class SelectSubjectPage extends WizardPage {

    private static final Logger logger = LoggerFactory.getLogger(SelectSubjectPage.class);
    private final JList<Subject> list;
    private final Dimension dimension;
    private Project _project;

    public static String getDescription() {
        return Messages.getPageTitle(SelectSubjectPage.class);
    }

    public SelectSubjectPage(final Dimension dimension) {
        list = new JList<>();
        this.dimension = dimension;
        list.setName("subject");
        list.addMouseListener(new DoubleClickListener(this));
        setLongDescription(Messages.getPageDescription(SelectSubjectPage.class));
    }

    /*
      * (non-Javadoc)
      * @see org.netbeans.spi.wizard.WizardPage#recycle()
      */
    protected void recycle() {
        logger.info("Recycling the SelectSubjectPage");
        removeAll();
        list.removeAll();
        validate();
    }

    /*
      * (non-Javadoc)
      * @see org.netbeans.spi.wizard.WizardPage#renderingPage()
      */
    protected void renderingPage() {
        setBusy(true);
        _project = getCurrentXnatServer().getCurrentProject();
        final JScrollPane subjectList = new JScrollPane(list);
        if (null != dimension) {
            subjectList.setPreferredSize(dimension);
        }
        add(subjectList);
        refreshSubjectList();
        if (_project != null && _project.allowCreateSubject()) {
            final JButton newSubject = new JButton("Create new subject");

            final JDialog newSubjectDialog = new NewSubjectDialog(this, _project);
            newSubject.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    newSubjectDialog.setVisible(true);
                }
            });
            newSubject.setEnabled(true);
            add(newSubject);
        }
        setBusy(false);
    }

    /*
      * (non-Javadoc)
      * @see org.netbeans.spi.wizard.WizardPage#validateContents(java.awt.Component, java.lang.Object)
      */
    protected String validateContents(final Component component, final Object event) {
        if (event instanceof ListSelectionEvent) {
            getSettings().setCurrentSubject(list.isSelectionEmpty() ? null : list.getSelectedValue());
        }
        return getSettings().getCurrentSubject() == null ? "Select a subject to proceed" : null;
    }

    /**
     * Refreshes the list of subjects in the current project.
     *
     * @param selection item in the subjects list to be selected after refresh
     */
    void refreshSubjectList(final Subject selection) {
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        getSettings().setCurrentSubject(null);
        final Callable<Subject> doRefresh = new Callable<Subject>() {
            public Subject call() throws IOException, JSONException {
                for (; ; ) {
                    list.removeAll();
                    try {
                        final Collection<Subject> found = _project.getSubjects();
                        if (logger.isDebugEnabled()) {
                            logger.debug("Found {} subjects for the project {}: ", found.size(), _project.toString(), Joiner.on(", ").join(found));
                        } else {
                            logger.info("Found {} subjects for the project {}", found.size(), _project.toString());
                        }

                        final SortedSet<Subject> subjects = new TreeSet<>(new Subject.SubjectComparator());
                        subjects.addAll(found);

                        if (selection == null) {
                            logger.info("There's no selected subject (null) so the list of subjects doesn't contain that.");
                        } else if (subjects.contains(selection)) {
                            logger.info("Found the selected subject {}" + selection.toString());
                        } else {
                            logger.info("The list of subjects doesn't contain the selected subject.");
                        }
                        list.setListData(subjects.toArray(new Subject[subjects.size()]));
                        break;
                    } catch (InterruptedException retry) {
                        logger.info("subject retrieval interrupted, retrying", retry);
                    } catch (ExecutionException e) {
                        final Throwable cause = e.getCause();
                        if (cause instanceof HttpException) {
                            final HttpException httpException = (HttpException) cause;
                            final String message;
                            if (StringUtils.isBlank(httpException.getEntity()) || StringUtils.equals("{}", httpException.getEntity())) {
                                message = Messages.getFormattedMessage("selectsubjectpage.httperrorwithoutmessage.message", httpException.getResponseCode(), httpException.getOperation());
                            } else {
                                message = Messages.getFormattedMessage("selectsubjectpage.httperrorwithmessage.message", httpException.getResponseCode(), httpException.getOperation(), httpException.getEntity());
                            }
                            final Object[] options = {"Retry", "Cancel"};
                            final int n = JOptionPane.showOptionDialog(SelectSubjectPage.this,
                                                                       message,
                                                                       Messages.getMessage("selectsubjectpage.httperror.title"),
                                                                       JOptionPane.YES_NO_OPTION,
                                                                       JOptionPane.ERROR_MESSAGE,
                                                                       null,
                                                                       options,
                                                                       options[0]);
                            if (JOptionPane.NO_OPTION == n) {
                                logger.error("error getting subject list; cancelling at user request", cause.getMessage());
                                break;
                            } else {
                                logger.error("error getting subject list; retrying at user request", cause.getMessage());
                            }
                        } else if (cause instanceof IOException) {
                            final Object[] options = {"Retry", "Cancel"};
                            final int n = JOptionPane.showOptionDialog(SelectSubjectPage.this,
                                                                       Messages.getFormattedMessage("selectsubjectpage.networkerror.message", getCurrentXnatServer().getAddress(), cause.getMessage()),
                                                                       Messages.getMessage("selectsubjectpage.networkerror.title"),
                                                                       JOptionPane.YES_NO_OPTION,
                                                                       JOptionPane.ERROR_MESSAGE,
                                                                       null,
                                                                       options,
                                                                       options[0]);
                            if (JOptionPane.NO_OPTION == n) {
                                throw new IOException(cause);
                            } else {
                                logger.error("error getting subject list; retrying at user request", cause);
                            }
                        } else if (cause instanceof JSONException) {
                            final Object[] options = {"Retry", "Cancel"};
                            final int n = JOptionPane.showOptionDialog(SelectSubjectPage.this,
                                                                       Messages.getFormattedMessage("selectsubjectpage.servererror.message", getCurrentXnatServer().getAddress()),
                                                                       Messages.getMessage("selectsubjectpage.servererror.title"),
                                                                       JOptionPane.YES_NO_OPTION,
                                                                       JOptionPane.ERROR_MESSAGE,
                                                                       null,
                                                                       options,
                                                                       options[0]);
                            if (JOptionPane.NO_OPTION == n) {
                                throw new IOException(cause);
                            } else {
                                logger.error("error getting subject list; retrying at user request", cause);
                            }
                        } else {
                            logger.error("error getting subject list for " + _project, cause);
                            logger.info("will retry in 1000 ms");
                            try {
                                Thread.sleep(1000);
                            } catch (InterruptedException ignore) {
                                JOptionPane.showMessageDialog(UploadAssistant.getInstance(),
                                                              Messages.getFormattedMessage("error.generic.message", ignore.getMessage()),
                                                              Messages.getMessage("error.generic.title"),
                                                              JOptionPane.ERROR_MESSAGE);
                            }
                        }
                    }
                }

                SwingUtilities.invokeLater(new Runnable() {
                    public void run() {
                        selectSubject(selection);
                    }
                });
                return selection;
            }
        };
        _project.submit(doRefresh);
        setCursor(Cursor.getDefaultCursor());
    }

    /**
     * Refreshes the list of subjects in the current project, re-selecting
     * the current selection after refresh is complete.
     */
    void refreshSubjectList() {
        refreshSubjectList(getSettings().getCurrentSubject());
    }

    private static boolean contains(final JList<Subject> list, final Subject subject) {
        final ListModel<Subject> model = list.getModel();
        final int size = model.getSize();
        for (int index = 0; index < size; index++) {
            final Subject next = model.getElementAt(index);
            if (next.equals(subject)) {
                return true;
            }
        }
        return false;
    }

    private void selectSubject(final Subject selection) {
        if (contains(list, selection)) {
            list.setSelectedValue(selection, true);
        }
        list.invalidate();
    }
}
