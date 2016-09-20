/*
 * upload-assistant: org.nrg.xnat.upload.dcm.IndexedSessionLabelFunction
 * XNAT http://www.xnat.org
 * Copyright (c) 2016, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */
package org.nrg.xnat.upload.dcm;

import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;

import org.nrg.dcm.edit.AbstractIndexedLabelFunction;
import org.nrg.dcm.edit.ScriptFunction;

public final class IndexedSessionLabelFunction
        extends AbstractIndexedLabelFunction implements ScriptFunction {
    private final Future<Map<String, String>> sessions;

    /**
     * This sets up an indexed session label function for the submitted sessions.
     *
     * @param sessions The sessions to process.
     */
    public IndexedSessionLabelFunction(final Future<Map<String, String>> sessions) {
        this.sessions = sessions;
    }

    /**
     * This returns true in the case where the session label retrieval failed; this is
     * sort of broken but prevents an ugly infinite loop situation.
     * @param label    The label to test.
     * @return Returns true if the label is available fo use.
     * @see org.nrg.dcm.edit.AbstractIndexedLabelFunction#isAvailable(java.lang.String)
     */
    @SuppressWarnings("Duplicates")
    protected boolean isAvailable(final String label) {
        try {
            final Map<String, String> m = sessions.get();
            return !m.containsKey(label) && !m.containsValue(label);
        } catch (InterruptedException e) {
            return true;
        } catch (ExecutionException e) {
            return true;
        }
    }
}
