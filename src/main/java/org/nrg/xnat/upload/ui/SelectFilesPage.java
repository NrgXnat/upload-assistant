/*
 * upload-assistant: org.nrg.xnat.upload.ui.SelectFilesPage
 * XNAT http://www.xnat.org
 * Copyright (c) 2016, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */
package org.nrg.xnat.upload.ui;

import org.netbeans.spi.wizard.Wizard;
import org.netbeans.spi.wizard.WizardPage;
import org.netbeans.spi.wizard.WizardPanelNavResult;
import org.nrg.xnat.upload.application.UploadAssistantSettings;

import javax.swing.*;
import java.util.Map;

public class SelectFilesPage extends WizardPage {
    public static final  String PRODUCT_NAME     = "*file-chooser*";
    private static final String STEP_DESCRIPTION = "Select files";
    private static final String LONG_DESCRIPTION = "Select the directory containing the session to be uploaded";

    private final UploadAssistantSettings _settings;
    private final JFileChooser            _chooser;

    public static String getDescription() {
        return STEP_DESCRIPTION;
    }

    public SelectFilesPage(final UploadAssistantSettings settings) {
        _settings = settings;
        _chooser = new JFileChooser();
        _chooser.setControlButtonsAreShown(false);
        _chooser.setMultiSelectionEnabled(true);
        _chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        _chooser.setAcceptAllFileFilterUsed(false);
        _chooser.setFileHidingEnabled(true);
        _chooser.setName(PRODUCT_NAME);
        if (_settings.getCurrentDirectory() != null) {
            _chooser.setCurrentDirectory(_settings.getCurrentDirectory());
        }
        setLongDescription(LONG_DESCRIPTION);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void recycle() {
        removeAll();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void renderingPage() {
        add(_chooser);
        putWizardData(PRODUCT_NAME, _chooser);
    }

    /**
     * Indicates whether the user can proceed to the next page. For this page, the current directory in the file chooser
     * is set as the current directory in preferences to be reused for future operations. There are no checks that block
     * the user's ability to proceed.
     *
     * @param stepName The name of the current step.
     * @param settings Any settings for the current step.
     * @param wizard   The current wizard.
     *
     * @return Returns <b>WizardPanelNavResult.PROCEED</b> in all cases.
     */
    @Override
    public WizardPanelNavResult allowNext(final String stepName, final Map settings, final Wizard wizard) {
        _settings.setCurrentDirectory(_chooser.getCurrentDirectory());
        return WizardPanelNavResult.PROCEED;
    }
}
