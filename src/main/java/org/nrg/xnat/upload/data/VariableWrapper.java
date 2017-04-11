/*
 * upload-assistant: org.nrg.xnat.upload.data.VariableWrapper
 * XNAT http://www.xnat.org
 * Copyright (c) 2017, Washington University School of Medicine
 * All Rights Reserved
 *  
 * Released under the Simplified BSD.
 */

package org.nrg.xnat.upload.data;

/**
 * Provides a bridge between DicomEdit 4 & 6 variable objects.
 */
public class VariableWrapper {
    public VariableWrapper(final org.nrg.dcm.edit.Variable variable) {
        _de4Variable = variable;
        _de6Variable = null;
    }

    public VariableWrapper(final org.nrg.dicom.dicomedit.Variable variable) {
        _de4Variable = null;
        _de6Variable = variable;
    }

    public Object getWrappedObject() {
        if (_de4Variable != null) {
            return _de4Variable;
        }
        return _de6Variable;
    }

    /**
     * Gets the human-readable description of this variable.
     *
     * @return description, or null if not set
     */
    public String getDescription() {
        if (_de4Variable != null) {
            return _de4Variable.getDescription();
        }
        assert _de6Variable != null;
        return _de6Variable.getDescription();
    }

    /**
     * Gets the label that will be used for exporting this variable.
     *
     * @return export field label, or null if not set
     */
    public String getExportField() {
        if (_de4Variable != null) {
            return _de4Variable.getExportField();
        }
        assert _de6Variable != null;
        return _de6Variable.getExportField();
    }

    /**
     * Gets the (brief) name of this variable.
     *
     * @return The variable name.
     */
    public String getName() {
        if (_de4Variable != null) {
            return _de4Variable.getName();
        }
        assert _de6Variable != null;
        return _de6Variable.getName();
    }

    /**
     * Gets the initial Value assigned to this variable. Note that this differs from the {@link
     * org.nrg.dcm.edit.Variable#getInitialValue()} and {@link org.nrg.dicom.dicomedit.Variable#getInitialValue()}
     * methods, since the value objects returned are basically incompatible.
     *
     * @return initialization Value, or null if not set
     */
    public Object getInitialValue() {
        if (_de4Variable != null) {
            return _de4Variable.getInitialValue();
        }
        assert _de6Variable != null;
        return _de6Variable.getInitialValue();
    }

    /**
     * Gets the concrete value for this variable.
     *
     * @return value
     */
    public String getValue() {
        if (_de4Variable != null) {
            return _de4Variable.getValue();
        }
        assert _de6Variable != null;
        return _de6Variable.getValue().asString();
    }

    /**
     * Should this variable be hidden in a user interface?
     *
     * @return true if this variable should be hidden from users
     */
    public boolean isHidden() {
        if (_de4Variable != null) {
            return _de4Variable.isHidden();
        }
        assert _de6Variable != null;
        return _de6Variable.isHidden();
    }

    /**
     * Sets the human-readable description of this variable.
     *
     * @param description The variable description.
     */
    public void setDescription(String description) {
        if (_de4Variable != null) {
            _de4Variable.setDescription(description);
        } else {
            assert _de6Variable != null;
            _de6Variable.setDescription(description);
        }
    }

    /**
     * Sets the label to be used for exporting this variable.
     *
     * @param field The export label.
     */
    public void setExportField(String field) {
        if (_de4Variable != null) {
            _de4Variable.setExportField(field);
        } else {
            assert _de6Variable != null;
            _de6Variable.setExportField(field);
        }
    }

    /**
     * Sets an initialization Value for this variable Note that this differs from the {@link
     * org.nrg.dcm.edit.Variable#getInitialValue()} and {@link org.nrg.dicom.dicomedit.Variable#getInitialValue()}
     * methods, since the value objects returned are basically incompatible.
     *
     * @param value The value to set.
     *
     * @throws org.nrg.dcm.edit.MultipleInitializationException if an initial value has already been assigned
     * @throws org.nrg.dicom.dicomedit.MultipleInitializationException if an initial value has already been assigned
     */
    void setInitialValue(final Object value) throws org.nrg.dcm.edit.MultipleInitializationException, org.nrg.dicom.dicomedit.MultipleInitializationException {
        if (_de4Variable != null) {
            _de4Variable.setInitialValue((org.nrg.dcm.edit.Value) value);
        } else {
            assert _de6Variable != null;
            _de6Variable.setInitialValue((org.nrg.dicom.dicomedit.Value) value);
        }
    }

    /**
     * Specifies whether this variable should be hidden in a user interface.
     *
     * @param isHidden Whether the variable is hidden.
     */
    public void setIsHidden(boolean isHidden) {
        if (_de4Variable != null) {
            _de4Variable.setIsHidden(isHidden);
        } else {
            assert _de6Variable != null;
            _de6Variable.setIsHidden(isHidden);
        }
    }

    /**
     * Sets the concrete value of this variable.
     *
     * @param value The value to set.
     */
    public void setValue(String value) {
        if (_de4Variable != null) {
            _de4Variable.setValue(value);
        } else {
            assert _de6Variable != null;
            _de6Variable.setValue(new org.nrg.dicom.dicomedit.Value(value));
        }
    }

    private final org.nrg.dcm.edit.Variable        _de4Variable;
    private final org.nrg.dicom.dicomedit.Variable _de6Variable;
}
