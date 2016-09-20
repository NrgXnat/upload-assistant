/*
 * upload-assistant: org.nrg.xnat.upload.ecat.SessionVariableValue
 * XNAT http://www.xnat.org
 * Copyright (c) 2016, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */
package org.nrg.xnat.upload.ecat;

import java.util.Collections;
import java.util.Map;
import java.util.Set;

import org.nrg.ecat.edit.Value;
import org.nrg.xnat.upload.data.SessionVariable;

public final class SessionVariableValue implements Value {
    private final Set<?> variables;
    private final SessionVariable v;

    public SessionVariableValue(final SessionVariable source) {
        this.v = source;
        if (source instanceof EcatSessionVariable) {
            final EcatSessionVariable esv = (EcatSessionVariable)source;
            variables = Collections.unmodifiableSet(esv.getVariables());
        } else {
            variables = Collections.emptySet();
        }
    }

    /* (non-Javadoc)
     * @see org.nrg.ecat.edit.Value#getVariables()
     */
    public Set<?> getVariables() { return variables; }

    /* (non-Javadoc)
     * @see org.nrg.ecat.edit.Value#on(java.util.Map)
     */
    @SuppressWarnings("unchecked")
    public Object on(final Map m) {
        return v.getValue();
    }
}
