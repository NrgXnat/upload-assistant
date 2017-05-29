/*
 * upload-assistant: org.nrg.xnat.upload.dcm.DicomSessionVariable
 * XNAT http://www.xnat.org
 * Copyright (c) 2016, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */
package org.nrg.xnat.upload.dcm;

import org.apache.commons.lang3.StringUtils;
import org.dcm4che2.data.DicomObject;
import org.nrg.dicom.mizer.exceptions.ScriptEvaluationException;
import org.nrg.dicom.mizer.objects.DicomObjectI;
import org.nrg.dicom.mizer.values.ConstantValue;
import org.nrg.dicom.mizer.values.Value;
import org.nrg.xnat.upload.data.AbstractSessionVariable;
import org.nrg.xnat.upload.data.SessionVariable;
import org.nrg.xnat.upload.data.ValueListener;

import javax.swing.*;

public abstract class DicomSessionVariable extends AbstractSessionVariable implements ValueListener {
    public static DicomSessionVariable getSessionVariable(final String name, final DicomObject sample) {
        return new TextDicomVariable(name, sample);
    }

    DicomSessionVariable(final String name, final DicomObjectI sampleObject) {
        super(name);
        _sampleObject = sampleObject;
    }

    @Override
    public String getDescription() {
        return StringUtils.defaultIfBlank(super.getDescription(), getName());
    }

    public Value getValue() {
        return super.getValue();
    }

    public String evaluate() {
        final Value value = super.getValue();
        if (null == value) {
            final Value iv = super.getInitialValue();
            if (null == iv) {
                return null;
            } else {
                try {
                    return iv.on(_sampleObject);
                } catch (ScriptEvaluationException e) {
                    //non-ideal, but somewhat protects against HTTP issues in GetURL
                    JOptionPane.showMessageDialog(null, "An serious error was encountered while preparing the DICOM.\nPlease contact your site administrator with the following error\nmessage before uploading this data, as it could contain incorrect data.\n\n" + e.getMessage(), "DICOM Script Error", JOptionPane.ERROR_MESSAGE);
                    return null;
                }
            }
        }
        return value.asString();
    }

    public String getValueMessage() {
        return _message;
    }

    protected void editTo(final String value) {
        try {
            _message = validate(value);
            setValue(new ConstantValue(value));
            fireHasChanged();
        } catch (InvalidValueException e) {
            fireIsInvalid(getValue().asString(), e.getMessage());
        }
    }

    /* (non-Javadoc)
     * @see org.nrg.xnat.upload.data.SessionVariable#setValue(java.lang.String)
     */
    public String setValue(final String value) throws InvalidValueException {
        _message = validate(value);
        return super.setValue(value);
    }

    /*
     * (non-Javadoc)
     * @see org.nrg.xnat.upload.data.ValueListener#hasChanged(org.nrg.upload.data.SessionVariable)
     */
    public void hasChanged(final SessionVariable variable) {
        fireHasChanged();
    }

    /*
     * (non-Javadoc)
     * @see org.nrg.xnat.upload.data.ValueListener#isInvalid(org.nrg.upload.data.SessionVariable, java.lang.Object, java.lang.String)
     */
    public void isInvalid(SessionVariable variable, Object value, String message) {
    }

    /*
     * (non-Javadoc)
     * @see java.lang.Object#toString()
     */
    @Override
    public String toString() {
        return super.toString() + "/" + getName() + " = " + getValue().asString() + " [init " + (getInitialValue() == null ? "[null]" : getInitialValue()) + "]";
    }

    private final DicomObjectI _sampleObject;
    private String _message     = null;
}
