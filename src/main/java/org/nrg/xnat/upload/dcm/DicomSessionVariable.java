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
import org.nrg.xnat.upload.data.AbstractSessionVariable;
import org.nrg.xnat.upload.data.SessionVariable;
import org.nrg.xnat.upload.data.ValueListener;

public abstract class DicomSessionVariable extends AbstractSessionVariable implements SessionVariable, ValueListener {
    private final DicomObject _sampleObject;
    private String _description = null;
    private String _message     = null;
    private String  _value;
    private String _initialValue;
    private String  _exportField;
    private boolean _hidden;

    public static DicomSessionVariable getSessionVariable(final String name, final DicomObject sample) {
        return new TextDicomVariable(name, sample);
    }

    DicomSessionVariable(final String name, final DicomObject sampleObject) {
        super(name);
        _sampleObject = sampleObject;
    }

    /*
     * (non-Javadoc)
     * @see org.nrg.xnat.upload.data.SessionVariable#getDescription()
     */
    public String getDescription() {
        return StringUtils.defaultIfBlank(_description, getName());
    }

    /*
     * (non-Javadoc)
     * @see org.nrg.xnat.upload.data.SessionVariable#getExportField()
     */
    public String getExportField() {
        return _exportField;
    }

    /* (non-Javadoc)
     * @see org.nrg.xnat.upload.data.SessionVariable#getValue()
     */
    public String getValue() {
        /*
        final String value = v.getValue();
        if (null == value) {
            final Value iv = v.getInitialValue();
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
        } else {
            return value;
        }
        */
        return _value;
    }

    /*
     * (non-Javadoc)
     * @see org.nrg.xnat.upload.data.SessionVariable#getValueMessage()
     */
    public String getValueMessage() {
        return _message;
    }

    protected void editTo(final String value) {
        try {
            _message = validate(value);
            _value = value;
            fireHasChanged();
        } catch (InvalidValueException e) {
            fireIsInvalid(_value, e.getMessage());
        }
    }

    /*
     * (non-Javadoc)
     * @see org.nrg.xnat.upload.data.SessionVariable#isHidden()
     */
    public boolean isHidden() {
        return _hidden;
    }

    /*
     * (non-Javadoc)
     * @see org.nrg.xnat.upload.data.AbstractSessionVariable#setDescription(java.lang.String)
     */
    @Override
    public String setDescription(final String description) {
        final String previous = _description;
        _description = description;
        return previous;
    }

    public void setIsHidden(final boolean hidden) {
        _hidden = hidden;
    }

    /* (non-Javadoc)
     * @see org.nrg.xnat.upload.data.SessionVariable#setValue(java.lang.String)
     */
    public String setValue(final String value) throws InvalidValueException {
        _message = validate(value);
        final String previous = _value;
        _value = value;
        return previous;
    }

    public void setInitialValue(final String value) {
        if (_initialValue == null) {
            _initialValue = value;
        }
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
        return super.toString() + "/" + getName() + " = " + getValue() + " [init " + (_initialValue == null ? "[null]" : _initialValue) + "]";
    }
}
