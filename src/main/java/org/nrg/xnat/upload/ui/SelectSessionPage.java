/*
 * upload-assistant: org.nrg.xnat.upload.ui.SelectSessionPage
 * XNAT http://www.xnat.org
 * Copyright (c) 2017, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */
package org.nrg.xnat.upload.ui;

import com.google.common.collect.Lists;
import org.apache.commons.lang3.StringUtils;
import org.netbeans.spi.wizard.Wizard;
import org.netbeans.spi.wizard.WizardPage;
import org.netbeans.spi.wizard.WizardPanelNavResult;
import org.nrg.framework.concurrency.LoggingThreadPoolExecutor;
import org.nrg.xnat.upload.data.Project;
import org.nrg.xnat.upload.data.Session;
import org.nrg.xnat.upload.io.MasterTrawler;
import org.nrg.xnat.upload.net.RestServer;
import org.nrg.xnat.upload.net.xnat.SeriesImportFilterApplicatorRetriever;
import org.nrg.xnat.upload.ui.SelectSessionAction.SessionSelectionListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.lang.reflect.InvocationTargetException;
import java.util.*;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;

public final class SelectSessionPage extends WizardPage implements SessionSelectionListener {
    public static final String PRODUCT_NAME = "*session*";

    public static String getDescription() {
        return STEP_DESCRIPTION;
    }

    public SelectSessionPage(final RestServer restServer, final UploadAssistantSettings settings) throws Exception {
        this(restServer, null, settings);
    }

    public SelectSessionPage(final RestServer restServer, final String project, final UploadAssistantSettings settings) throws Exception {
        setLayout(new BorderLayout());
        setLongDescription(LONG_DESCRIPTION);
        _restServer = restServer;
        if (StringUtils.isNotBlank(project)) {
            _filter = new SeriesImportFilterApplicatorRetriever(restServer, project);
        }
        _settings = settings;
    }

    /*
     * (non-Javadoc)
     * @see org.netbeans.spi.wizard.WizardPage#allowBack(java.lang.String, java.util.Map, org.netbeans.spi.wizard.Wizard)
     */
    @SuppressWarnings("rawtypes")
    @Override
    public WizardPanelNavResult allowBack(final String stepName, final Map settings, final Wizard wizard) {
        if (null != _sessionLister) {
            _sessionLister.cancel(true);
            _sessionLister = null;
        }
        removeAll();
        return super.allowBack(stepName, settings, wizard);
    }

    /**
     * Controls whether the user should be allowed to click the Next button. The primary condition for this is that the
     * user selected a specific session from a multi-session list or selected a folder containing only a single session.
     * If the user selected a folder containing no sessions or hasn't selected a session from a multi-session list, the
     * user is not allowed to proceed.
     *
     * @param stepName The name of the current wizard step.
     * @param settings Any settings for the wizard.
     * @param wizard   The wizard reference object.
     *
     * @return {@link WizardPanelNavResult#PROCEED} if the user has selected a valid session
     */
    @Override
    public WizardPanelNavResult allowNext(String stepName, Map settings, Wizard wizard) {
        return _current == null ? WizardPanelNavResult.REMAIN_ON_PAGE : WizardPanelNavResult.PROCEED;
    }

    /*
     * (non-Javadoc)
     * @see org.nrg.xnat.upload.ui.SelectSessionAction.SessionSelectionListener#isSelected(org.nrg.upload.data.Session)
     */
    @Override
    public void isSelected(final Session session) {
        setProblem(null);
        putWizardData(PRODUCT_NAME, session);
    }

    private class SessionLister implements Callable<List<Session>> {
        SessionLister(final Container container, final Collection<File> files) {
            this.container = container;
            this.files = Lists.newArrayList(files);
            logger.trace("initializing SessionLister from {}", files);
        }

        SessionLister(final Container container, final File[] files) {
            this(container, Arrays.asList(files));
        }

        @Override
        public List<Session> call() {
            if (_filter == null) {
                Project project = (Project) getWizardData(SelectProjectPage.PRODUCT_NAME);
                try {
                    if (project == null) {
                        _filter = new SeriesImportFilterApplicatorRetriever(_restServer, null);
                    } else {
                        _filter = new SeriesImportFilterApplicatorRetriever(_restServer, project.toString());
                    }
                } catch (Exception exception) {
                    throw new RuntimeException("Error encountered retrieving series import filters", exception);
                }
            }

            if (getWizardData(Constants.EXPECTED_MODALITY_LABEL) != null) {
                _settings.put(Constants.EXPECTED_MODALITY_LABEL, getWizardData(Constants.EXPECTED_MODALITY_LABEL));
            }

            setBusy(true);
            final SwingProgressMonitor progress = new SwingProgressMonitor(container, "Finding data files", "searching", 0, files.size());
            final List<Session> sessions = new MasterTrawler(progress, files, _filter, _settings).call();
            try {
                SwingUtilities.invokeAndWait(new Runnable() {
                    @Override
                    public void run() {
                        final Component component;
                        final String instructions;
                        switch (sessions.size()) {
                            case 0:
                                instructions = null;
                                component = null;
                                break;
                            case 1:
                                instructions = "Please confirm the scans to be included:";
                                final Session single = sessions.iterator().next();
                                component = _current = new SessionReviewPanel(single);
                                putWizardData(PRODUCT_NAME, single);
                                break;
                            default:
                                instructions = "Multiple sessions: Select one and confirm the scans to be included:";
                                final JSplitPane main = new JSplitPane(JSplitPane.VERTICAL_SPLIT);
                                final List<SessionReviewPanel> panels = new ArrayList<>(sessions.size());
                                final JComboBox<String> comboBox = new JComboBox<>();
                                comboBox.addItem("(Select a session to upload...)");
                                _current = null;
                                for (Session session : sessions) {
                                    comboBox.addItem(session.toString());
                                    panels.add(new SessionReviewPanel(session));
                                }
                                comboBox.addActionListener(new ActionListener() {
                                    @Override
                                    public void actionPerformed(ActionEvent event) {
                                        int index;
                                        if (_current == null) {
                                            index = comboBox.getSelectedIndex() - 1;
                                            comboBox.removeItemAt(0);
                                        } else {
                                            index = comboBox.getSelectedIndex();
                                        }
                                        _current = panels.get(index);
                                        main.setBottomComponent(new JScrollPane(_current));
                                        SelectSessionPage.this.isSelected(_current.getSession());
                                    }
                                });

                                try {
                                    main.setTopComponent(comboBox);
                                    main.setBottomComponent(new JScrollPane(new JLabel() {{
                                        setFont(getFont().deriveFont(Font.ITALIC));
                                        setHorizontalAlignment(JLabel.LEFT);
                                        setVerticalAlignment(JLabel.TOP);
                                        setText("Select a session to see the details of the session and included scans.");
                                    }}));
                                } catch (Exception exception) {
                                    UIUtils.handleApplicationError(SelectSessionPage.this, exception);
                                }
                                component = main;
                                setProblem("Select a session");
                        }

                        if (null == component) {
                            setProblem("No sessions available: select a different directory.");
                        } else {
                            container.add(new JLabel(instructions), BorderLayout.PAGE_START);
                            container.add(component, BorderLayout.CENTER);
                            container.validate();
                        }
                        setBusy(false);
                    }
                });
            } catch (InterruptedException | InvocationTargetException exception) {
                UIUtils.handleApplicationError(SelectSessionPage.this, exception);
            }
            setBusy(false);
            return sessions;
        }

        private final Container        container;
        private final Collection<File> files;
    }

    /*
     * (non-Javadoc)
     * @see org.netbeans.spi.wizard.WizardPage#recycle()
     */
    @Override
    protected void recycle() {
        removeAll();
        _sessionLister = null;
    }

    /*
     * (non-Javadoc)
     * @see org.netbeans.spi.wizard.WizardPage#renderingPage()
     */
    @Override
    protected void renderingPage() {
        if (null == _sessionLister) {
            final JFileChooser fc = (JFileChooser) getWizardData(SelectFilesPage.PRODUCT_NAME);
            final File[] files, selected = fc.getSelectedFiles();
            if (0 == selected.length) {
                files = new File[]{fc.getCurrentDirectory()};
            } else {
                files = selected;
            }
            _sessionLister = _executor.submit(new SessionLister(this, files));
        }
    }

    /*
     * (non-Javadoc)
     * @see org.netbeans.spi.wizard.WizardPage#validateContents(java.awt.Component, java.lang.Object)
     */
    @Override
    protected String validateContents(final Component component, final Object event) {
        final Session session = (Session) getWizardData(PRODUCT_NAME);
        if (null == session) {
            return null != _sessionLister && _sessionLister.isDone() ? "Select a session" : "Searching for sessions...";
        } else {
            if (session.getFileCount() > 0) {
                return null;
            } else {
                return "Directory contains no DICOM files; try another directory.";
            }
        }
    }

    private static final String STEP_DESCRIPTION = "Verify selected session";
    private static final String LONG_DESCRIPTION = "Review and verify selected session information";

    private static final Logger logger = LoggerFactory.getLogger(SelectSessionPage.class);

    private final ExecutorService _executor = LoggingThreadPoolExecutor.newCachedThreadPool();

    private final UploadAssistantSettings _settings;
    private final RestServer              _restServer;

    private SessionReviewPanel _current;

    private SeriesImportFilterApplicatorRetriever _filter        = null;
    private Future<List<Session>>                 _sessionLister = null;
}
