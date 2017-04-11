/*
 * upload-assistant: org.nrg.xnat.upload.dcm.IndexedSessionLabelDE6Function
 * XNAT http://www.xnat.org
 * Copyright (c) 2017, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */
package org.nrg.xnat.upload.dcm;

import org.nrg.dicom.dicomedit.Value;
import org.nrg.dicom.dicomedit.annotation.DicomEditFunction;
import org.nrg.dicom.dicomedit.functions.AbstractIndexedLabelFunction;

import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;

@DicomEditFunction(name = "makeSessionLabel", namespace = "uploadAssistant")
public final class IndexedSessionLabelDE6Function extends AbstractIndexedLabelFunction {
    /**
     * {@inheritDoc}
     */
    public IndexedSessionLabelDE6Function(final String name, final String nameSpace, final String usage, final String description) {
        super(name, nameSpace, usage, description);
    }

    /**
     * {@inheritDoc}
     */
    public IndexedSessionLabelDE6Function(final Properties properties) {
        super(properties);
    }

    /**
     * This returns true in the case where the session label retrieval failed; this is
     * sort of broken but prevents an ugly infinite loop situation.
     * @param label    The label to test.
     * @return Returns true if the label is available fo use.
     * @see AbstractIndexedLabelFunction#isAvailable(String, List)
     */
    protected boolean isAvailable(final String label, final List<Value> sessions) {
        try {
            final Map<String, String> m = _sessions.get();
            return !m.containsKey(label) && !m.containsValue(label);
        } catch (InterruptedException | ExecutionException e) {
            return true;
        }
    }

    private Future<Map<String, String>> _sessions;
}
