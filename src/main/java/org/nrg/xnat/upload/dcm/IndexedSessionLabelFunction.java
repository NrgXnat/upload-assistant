/*
 * upload-assistant: org.nrg.xnat.upload.dcm.IndexedSessionLabelFunction
 * XNAT http://www.xnat.org
 * Copyright (c) 2016, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */
package org.nrg.xnat.upload.dcm;

import org.nrg.dcm.edit.AbstractIndexedLabelFunction;
import org.nrg.dcm.edit.ScriptFunction;
import org.nrg.dcm.edit.annotations.DicomEdit4Function;
import org.nrg.xnat.upload.data.Project;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ExecutionException;

@DicomEdit4Function(name = "makeSessionLabel")
public final class IndexedSessionLabelFunction extends AbstractIndexedLabelFunction implements ScriptFunction {
    /**
     * This sets up an indexed session label function for the submitted sessions.
     *
     * @param context The anonymization context.
     */
    public IndexedSessionLabelFunction(final Map<String, Object> context) {
        if (context.containsKey("sessions")) {
            //noinspection unchecked
            _sessions = (Map<String, String>) context.get("sessions");
        } else if (context.containsKey("project")) {
            final Project project = (Project) context.get("project");
            try {
                _sessions = project.getSessionLabels().toMap();
            } catch (InterruptedException | ExecutionException e) {
                _log.error("An error occurred trying to get the session labels for the project " + project.toString(), e);
                throw new RuntimeException(e);
            }
        } else {
            _log.warn("Couldn't find either a map of session IDs and labels or a current project object, setting filter to empty.");
            _sessions = Collections.emptyMap();
        }
    }

    /**
     * This returns true in the case where the session label retrieval failed; this is
     * sort of broken but prevents an ugly infinite loop situation.
     * @param label    The label to test.
     * @return Returns true if the label is available fo use.
     */
    protected boolean isAvailable(final String label) {
        return !_sessions.containsKey(label) && !_sessions.containsValue(label);
    }

    private static final Logger _log = LoggerFactory.getLogger(IndexedSessionLabelFunction.class);

    private final Map<String, String> _sessions;
}
