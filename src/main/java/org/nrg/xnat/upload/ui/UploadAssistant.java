/*
 * upload-assistant: org.nrg.xnat.upload.ui.UploadAssistantApplication
 * XNAT http://www.xnat.org
 * Copyright (c) 2016, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */
package org.nrg.xnat.upload.ui;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import org.apache.commons.lang3.StringUtils;
import org.apache.log4j.PropertyConfigurator;
import org.netbeans.api.wizard.WizardDisplayer;
import org.netbeans.api.wizard.WizardResultReceiver;
import org.netbeans.spi.wizard.Wizard;
import org.netbeans.spi.wizard.WizardPage;
import org.nrg.framework.net.JSESSIONIDCookie;
import org.nrg.framework.pinto.PintoApplication;
import org.nrg.framework.pinto.PintoException;
import org.nrg.xnat.upload.data.AssignedSessionVariable;
import org.nrg.xnat.upload.data.Project;
import org.nrg.xnat.upload.data.SessionVariableNames;
import org.nrg.xnat.upload.data.Subject;
import org.nrg.xnat.upload.net.RestServer;
import org.nrg.xnat.upload.util.Messages;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.prefs.BackingStoreException;

import static org.nrg.xnat.upload.data.SessionVariableNames.PREDEF_SESSION;

@PintoApplication(value = "XNAT Upload Assistant", version = "property:version", copyright = "Copyright (c) 2017, Washington University School of Medicine")
public class UploadAssistant extends JFrame implements WizardResultReceiver {

    public static void main(final String[] args) {
        if (_log.isDebugEnabled()) {
            _log.debug("I have entered the main() method for the UploadAssistant class.");
        }
        try {
            final UploadAssistant application = new UploadAssistant(args);
            application.start();
            application.setVisible(true);
        } catch (IOException e) {
            _log.error("An error occurred running the upload assistant application", e);
        } catch (PintoException e) {
            _log.error("An error occurred processing command-line arguments for the upload assistant", e);
        } catch (BackingStoreException e) {
            _log.error("An error occurred accessing the Java Preferences store for the upload assistant", e);
        }
    }

    /**
     * Default constructor.
     *
     * @param args Command-line arguments for the application.
     *
     * @throws IOException When something goes wrong reading data.
     * @throws PintoException When an error occurs processing command-line arguments.
     * @throws BackingStoreException When an error occurs accessing the Java Preferences store.
     */
    public UploadAssistant(final String[] args) throws IOException, PintoException, BackingStoreException {
        // TODO: Get the resource from a properties bundle.
        super("XNAT Upload Assistant");

        if (_log.isDebugEnabled()) {
            _log.debug("I have entered the constructor for the UploadAssistant class.");
        }

        _settings = new UploadAssistantSettings(this, args);
        if (!_settings.getShouldContinue()) {
            _log.error("There was a start-up error related to command-line parameters or arguments: {}", _settings.getHelp());
        }

        _closeHandler = new ExitAction(this, _settings.getProperty(AboutAction.APPLICATION_NAME));

        setDefaultLookAndFeelDecorated(true);

        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setIconImage(new ImageIcon(getClass().getResource("/org/nrg/xnat/upload/xnat.png")).getImage());
        setSize(900, 600);
        setResizable(false);

        // We need an alias for this to use inside the object initialization blocks below.
        setJMenuBar(new JMenuBar() {{
            add(new JMenu(Messages.getMessage("menu.info.title")) {{
                setMnemonic(KeyEvent.VK_I);
                add(new JMenuItem(Messages.getMessage("menu.about.title")) {{
                    setMnemonic(KeyEvent.VK_A);
                    addActionListener(new AboutAction(this, _settings));
                }});
                add(new JMenuItem(Messages.getMessage("menu.exit.title")) {{
                    setMnemonic(KeyEvent.VK_X);
                    addActionListener(_closeHandler);
                }});
            }});
        }});

        HttpURLConnection.setFollowRedirects(false);

        configureLookAndFeel();
        configureLogging();

        if (_log.isDebugEnabled()) {
            _log.debug("The upload assistant has been constructed and can now start up.");
        }
    }

    private void terminate(final String message) {
        if (StringUtils.isNotBlank(message)) {
            JOptionPane.showMessageDialog(this, message);
        }
        WindowEvent windowClosing = new WindowEvent(this, WindowEvent.WINDOW_CLOSING);
        dispatchEvent(windowClosing);
    }

    /**
     */
    private void start() {
        _log.trace("START {}", this);

        final Dimension dimension = new Dimension(300, 300);

        try {
            _log.trace("{} initializing pages", this);
            LoggingThreadPoolExecutor.setUseLoggingExecutor(_settings.isUseLoggingExecutor());

            _xnat = new RestServer(_settings);

            final List<WizardPage>    pages  = Lists.newArrayList();
            final Map<String, Object> params = buildParamsMap(_xnat);

            // First thing is to log into a server.
            pages.add(new XnatServerAuthenticationPage(_settings, _xnat));

            // TODO: Try to get rid of all these stored in the params map and just use the settings object where appropriate.
            final String  projectName    = _settings.getProject();
            final boolean hasProjectName = StringUtils.isNotBlank(projectName);
            if (hasProjectName) {
                _log.trace("Using project: {}", projectName);
                params.put(SelectProjectPage.PRODUCT_NAME, new Project(projectName, _xnat, params));
            } else {
                pages.add(new SelectProjectPage(_settings, _xnat, dimension));
                _log.trace("project");
            }

            final String subjectName = _settings.getSubject();
            if (StringUtils.isNotBlank(subjectName)) {
                if (!hasProjectName) {
                    // TODO: use a placeholder?
                    throw new UnsupportedOperationException("can't assign subject without project");
                } else {
                    final Project project = (Project) params.get(SelectProjectPage.PRODUCT_NAME);
                    for (final Subject subject : project.getSubjects()) {
                        if (subjectName.equals(subject.getLabel()) || subjectName.equals(subject.getId())) {
                            params.put(SelectSubjectPage.PRODUCT_NAME, subject);
                            _log.trace("Found subject {}", subjectName);
                            break;
                        }
                    }
                }
            }

            if (params.get(SelectSubjectPage.PRODUCT_NAME) == null) {
                pages.add(new SelectSubjectPage(_xnat, dimension));
                _log.trace("Added select subject page");
            }

            final String visitLabel = _settings.getVisit();
            //TODO: we want to verify this visit... and if there isn't a visit, we want to check the project to see if it has a protocol
            //so we can get a list of visits and let the user associate the session with a visit.
            //For now, we'll just assume the visit is a valid, existing label for a pVisitdata and pass it through to the importer.
            if (StringUtils.isNotBlank(visitLabel)) {
                _log.trace("visit: {}", visitLabel);
                params.put(SessionVariableNames.VISIT_LABEL, new AssignedSessionVariable(SessionVariableNames.VISIT_LABEL, visitLabel));
            }

            final String protocolLabel = _settings.getProtocol();
            //TODO: we want to verify this experiment's protocol is valid for this visit... and if there isn't a visit, we want to check the project to see
            //if it has a protocol so we can get a list of visits and let the user associate the session with a visit.
            //For now, we'll just assume the protocol is valid and pass it through to the importer.
            if (StringUtils.isNotBlank(protocolLabel)) {
                _log.trace("protocol: {}", protocolLabel);
                params.put(SessionVariableNames.PROTOCOL_LABEL, new AssignedSessionVariable(SessionVariableNames.PROTOCOL_LABEL, protocolLabel));
            }

            final String expectedModality = _settings.getExpectedModality();
            if (StringUtils.isNotBlank(expectedModality)) {
                _log.trace("expected modality: {}", expectedModality);
                params.put(Constants.EXPECTED_MODALITY_LABEL, expectedModality);

            }

            final String sessionLabel = _settings.getSessionLabel();
            if (StringUtils.isNotBlank(sessionLabel)) {
                _log.trace("session: {}", sessionLabel);
                params.put(PREDEF_SESSION, new AssignedSessionVariable(SessionVariableNames.SESSION_LABEL, sessionLabel));
            }

            params.put(SessionVariableNames.WARN_ON_DUPE_SESSION_LABELS, new AssignedSessionVariable(SessionVariableNames.WARN_ON_DUPE_SESSION_LABELS, Boolean.toString(_settings.isWarnOnDupeSessionLabels())));
            params.put(SessionVariableNames.ALLOW_OVERWRITE_ON_DUPE_SESSION_LABELS, new AssignedSessionVariable(SessionVariableNames.ALLOW_OVERWRITE_ON_DUPE_SESSION_LABELS, Boolean.toString(_settings.isAllowOverwriteOnDupeSessionLabels())));
            params.put(SessionVariableNames.ALLOW_APPEND_ON_DUPE_SESSION_LABELS, new AssignedSessionVariable(SessionVariableNames.ALLOW_APPEND_ON_DUPE_SESSION_LABELS, Boolean.toString(_settings.isAllowAppendOnDupeSessionLabels())));

            // Allow the system configuration to override the session date confirmation page, but default to showing it.
            final Date scanDate = _settings.getScanDate();
            if (UIUtils.getConfirmSessionDatePage()) {
                if (scanDate == null) {
                    params.put(ConfirmSessionDatePage.PRODUCT_NAME, "no_session_date");
                    pages.add(new ConfirmSessionDatePage(_xnat));
                } else if (scanDate.getTime() == 0) {
                    params.put(ConfirmSessionDatePage.PRODUCT_NAME, scanDate);
                }
            }
            pages.add(new SelectFilesPage(_settings));
            _log.trace("files");
            if (StringUtils.isBlank(projectName)) {
                pages.add(new SelectSessionPage(_xnat, _settings));
            } else {
                pages.add(new SelectSessionPage(_xnat, projectName, _settings));
            }
            _log.trace("session");
            pages.add(new AssignSessionVariablesPage(_xnat));
            _log.trace("session variables");
            _log.trace("{} creating wizard", this);
            final Wizard wizard = WizardPage.createWizard(pages.toArray(new WizardPage[pages.size()]), new UploadWizardResultProducer(Executors.newCachedThreadPool()));
            _log.trace("{} installing displayer", this);
            final WizardDisplayer displayer = WizardDisplayer.installInContainer(this, null, wizard, null, params, this);
            displayer.setCloseHandler(_closeHandler);
        } catch (Throwable t) {
            displayError(t);
        }

        _log.trace("{} ready", this);
    }

    /**
     * Tests all the various scenarios where the user may have specified enough information to interact with an XNAT
     * server without requiring them to enter authentication information. This would include:
     *
     * <ul>
     * <li>
     * A server address through the {@link UploadAssistantSettings#getAddress()} parameter, along with a
     * username and password or JSESSIONID token
     * </li>
     * <li>
     * A server definition stored in the preferences service through the {@link UploadAssistantSettings#getServer()}
     * parameter, along with a username and password (or just password if the username is included in the server
     * definition) or JSESSIONID token
     * </li>
     * </ul>
     *
     * If these conditions aren't met, the user will need to authenticate, although a specified address, server
     * definition, or other attributes may still be used to populate the authentication information.
     *
     * If these conditions are met, this method tests the validity of the specified options by attempting a basic query
     * to the specified server. If a username and password were specified, this method will return the resulting
     * JSESSIONID token in an instance of the {@link JSESSIONIDCookie} class.
     *
     * In any case where authentication can't be achieved, whether the conditions aren't met or the credentials are
     * invalid or expired, this method returns null.
     *
     * @return Returns a valid JSESSIONID token if sufficient information exists to attempt to authenticate and the
     * authentication information is valid, null otherwise.
     */
    private JSESSIONIDCookie hasValidAuthentication() {
        // TODO: Implement checking the various attributes for authentication. This below is obviously silly.
        if (StringUtils.isNotBlank(_settings.getAddress()) &&
            StringUtils.isNotBlank(_settings.getUsername()) &&
            StringUtils.isNotBlank(_settings.getPassword())) {
            return new JSESSIONIDCookie("XXXXXXXXXXXX");
        }
        return null;
    }

    /**
     * Implementation of the {@link WizardResultReceiver#cancelled(Map)} method.
     *
     * @see WizardResultReceiver#cancelled(Map)
     */
    @Override
    public void cancelled(@SuppressWarnings("rawtypes") Map args) {
        _log.info("The user requested to cancel.");
        _closeHandler.actionPerformed(new ActionEvent(this, ActionEvent.ACTION_PERFORMED, "Exit"));
    }

    /**
     * Implementation of the {@link WizardResultReceiver#finished(Object)} method.
     *
     * @see WizardResultReceiver#finished(Object)
     */
    @Override
    public void finished(Object args) {
        _log.info("The wizard is finished.");
    }

    private void displayError(final Throwable t) {
        _log.error("Application startup failed", t);
        final StringWriter sw     = new StringWriter();
        final PrintWriter  writer = new PrintWriter(sw);
        writer.println("Application startup failed; please contact your XNAT administrator for help.");
        writer.println("Error details: " + t.getMessage());
        t.printStackTrace(writer);
        final JTextArea text = new JTextArea(sw.toString());
        text.setEditable(false);
        add(text);
        validate();
    }

    /**
     * Load the UIManager system look and feel.
     */
    private void configureLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Loads logging resources, including loading logging properties from custom URLs specified by the {@link
     * UploadAssistantSettings#getLog4jUrl()} parameter.
     */
    private void configureLogging() {
        final String log4jProps = _settings.getLog4jUrl();
        if (StringUtils.isNotBlank(log4jProps)) {
            try {
                PropertyConfigurator.configure(new URL(log4jProps));
            } catch (MalformedURLException e) {
                _log.error("Unable to read remote log4j configuration file " + log4jProps, e);
            }
        }
    }

    /**
     * Builds a map of the incoming parameters for managing the wizard.
     *
     * @param xnat The XNAT REST server.
     *
     * @return The map of parameters for the wizard.
     */
    private Map<String, Object> buildParamsMap(final RestServer xnat) {
        final Map<String, Object> params = Maps.newLinkedHashMap();
        params.put(Constants.UPLOAD_APP_SETTINGS_WIZ_PARAM, _settings);
        params.put(Constants.XNAT_REST_API_WIZ_PARAM, xnat);
        return params;
    }

    /**
     * Creates a listener to handle application closing. This allows for a clean exit.
     */
    private transient final ActionListener _closeHandler;

    private static final Logger _log = LoggerFactory.getLogger(UploadAssistant.class);

    private       RestServer               _xnat;
    private final UploadAssistantSettings  _settings;
}
