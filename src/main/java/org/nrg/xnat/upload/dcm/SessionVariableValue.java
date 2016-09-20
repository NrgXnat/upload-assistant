/*
 * upload-assistant: org.nrg.xnat.upload.dcm.SessionVariableValue
 * XNAT http://www.xnat.org
 * Copyright (c) 2016, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */
package org.nrg.xnat.upload.dcm;

import java.util.*;

import org.dcm4che2.data.DicomObject;
import org.nrg.dcm.edit.Value;
import org.nrg.dcm.edit.Variable;
import org.nrg.xnat.upload.data.SessionVariable;

public final class SessionVariableValue implements Value {
    private final Set<?> tags;
    private final Set<?> variables;
    private SessionVariable variable;

    /**
     * Creates a variable value object from the submitted session variable.
     * @param source    The variable to create a variable value for.
     */
    public SessionVariableValue(final SessionVariable source) {
        if (source instanceof DicomSessionVariable) {
            final DicomSessionVariable dsv = (DicomSessionVariable)source;
            tags = Collections.unmodifiableSet(dsv.getTags());
            variables = Collections.unmodifiableSet(dsv.getVariables());
        } else {
            tags = Collections.emptySet();
            variables = Collections.emptySet();
        }
        variable = source;
    }


    /* (non-Javadoc)
     * @see org.nrg.dcm.edit.Value#getTags()
     */
    @SuppressWarnings("unchecked")
    public SortedSet getTags() {
        return new TreeSet<>(tags);
    }

    /* (non-Javadoc)
     * @see org.nrg.dcm.edit.Value#getVariables()
     */
    @SuppressWarnings("unchecked")
    public Set getVariables() { return variables; }

    /* (non-Javadoc)
     * @see org.nrg.dcm.edit.Value#on(org.dcm4che2.data.DicomObject)
     */
    public String on(DicomObject o) {
        return variable.getValue();
    }

    /* (non-Javadoc)
     * @see org.nrg.dcm.edit.Value#on(java.util.Map)
     */
    @SuppressWarnings("unchecked")
    public String on(Map m) {
        return variable.getValue();
    }

    /*
     * (non-Javadoc)
     * @see org.nrg.dcm.edit.Value#replaceVariable(org.nrg.dcm.edit.Variable)
     */
    public void replace(final Variable variable) {}
    
    public String toString() {
        return super.toString() + "[" + variable + "]";
    }
}
