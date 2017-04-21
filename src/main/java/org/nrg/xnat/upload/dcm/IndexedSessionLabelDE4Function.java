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
import org.nrg.xnat.upload.net.xnat.ProjectSessionCollection;

import java.util.Map;

public final class IndexedSessionLabelDE4Function extends AbstractIndexedLabelFunction implements ScriptFunction {
    /**
     * This sets up an indexed session label function for the submitted sessions.
     *
     * @param sessions The sessions to process.
     */
    public IndexedSessionLabelDE4Function(final ProjectSessionCollection sessions) {
        _sessions = sessions;
    }

    /**
     * This returns true in the case where the session label retrieval failed; this is
     * sort of broken but prevents an ugly infinite loop situation.
     *
     * @param label The label to test.
     *
     * @return Returns true if the label is available fo use.
     *
     * @see AbstractIndexedLabelFunction#isAvailable(String)
     */
    protected boolean isAvailable(final String label) {
        final Map<String, String> map = _sessions.toMap();
        return !map.containsKey(label) && !map.containsValue(label);
    }

    private final ProjectSessionCollection _sessions;
}
