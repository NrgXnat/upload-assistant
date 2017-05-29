/*
 * upload-assistant: org.nrg.xnat.upload.ecat.EcatSessionVariable
 * XNAT http://www.xnat.org
 * Copyright (c) 2016, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */
package org.nrg.xnat.upload.ecat;

import org.nrg.dicom.mizer.values.Value;
import org.nrg.dicom.mizer.variables.Variable;
import org.nrg.xnat.upload.data.AbstractSessionVariable;
import org.nrg.xnat.upload.data.SessionVariable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.Set;

import static org.nrg.dicom.mizer.values.Value.EMPTY_VARIABLES;

public abstract class EcatSessionVariable extends AbstractSessionVariable implements SessionVariable {
    private final Logger logger = LoggerFactory.getLogger(EcatSessionVariable.class);
    private final Variable _variable;
    private String _message = null;

    /**
     * @param variable The _variable to set for the ECAT session.
     */
    public EcatSessionVariable(final Variable variable) {
        super(variable.getName());
        _variable = variable;
    }

    public static SessionVariable getSessionVariable(final Variable v) {
        return new TextEcatVariable(v);
    }

    @Override
    public String evaluate() {
        logger.trace("getting value for " + this);
        final Object value = _variable.getValue();
        if (null == value) {
            final Value iv = _variable.getInitialValue();
            logger.trace("no value set; evaluating initial value " + iv);
            if (null == iv) {
                return null;
            } else {
                try {
                    final Object ivo = iv.on(Collections.<Integer, String>emptyMap());
                    logger.trace("initial value = " + ivo);
                    return null == ivo ? null : ivo.toString();
                } catch (Throwable t) {
                    logger.warn("unable to evaluate initial value " + iv, t);
                    return null;
                }
            }
        } else {
            return value.toString();
        }
    }

    /* (non-Javadoc)
     * @see org.nrg.xnat.upload.data.SessionVariable#getValueMessage()
     */
    @Override
    public String getValueMessage() {
        return _message;
    }

    public Set<Variable> getVariables() {
        final Value iv = _variable.getInitialValue();
        return null == iv ? EMPTY_VARIABLES : iv.getVariables();
    }

    protected void editTo(final String value) {
        try {
            _message = validate(value);
            _variable.setValue(value);
            fireHasChanged();
        } catch (InvalidValueException e) {
            fireIsInvalid(_variable, e.getMessage());
        }
    }

    /*
     * (non-Javadoc)
     * @see java.lang.Object#toString()
     */
    public String toString() {
        return super.toString() + " (" + _variable + ")";
    }
}
