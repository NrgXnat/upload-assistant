/*
 * upload-assistant: org.nrg.xnat.upload.data.AbstractSessionVariable
 * XNAT http://www.xnat.org
 * Copyright (c) 2016, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */
package org.nrg.xnat.upload.data;

import com.google.common.collect.Sets;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.*;
import javax.swing.event.DocumentListener;
import javax.swing.text.Document;
import java.util.Set;

public abstract class AbstractSessionVariable implements SessionVariable {
    protected AbstractSessionVariable(final String name, final String exportField) {
        _name = name;
        _exportField = exportField;
    }

    protected AbstractSessionVariable(final String name) {
        this(name, null);
    }

    /*
     * (non-Javadoc)
     * @see org.nrg.xnat.upload.data.SessionVariable#addListener(org.nrg.upload.data.ValueListener)
     */
    @Override
    public final void addListener(final ValueListener listener) {
        if (!_listeners.contains(listener)) {
            _listeners.add(listener);
        }
    }

    /*
     * (non-Javadoc)
     * @see org.nrg.xnat.upload.data.SessionVariable#removeListener(org.nrg.upload.data.ValueListener)
     */
    @Override
    public void removeListener(final ValueListener listener) {
        _listeners.remove(listener);
    }

    /*
     * (non-Javadoc)
     * @see org.nrg.xnat.upload.data.SessionVariable#addValidator(org.nrg.upload.data.ValueValidator)
     */
    @Override
    public final void addValidator(final ValueValidator validator) {
        if (!_validators.contains(validator)) {
            _validators.add(validator);
        }
    }

    /*
     * (non-Javadoc)
     * @see org.nrg.xnat.upload.data.SessionVariable#getDescription()
     */
    @Override
    public String getDescription() {
        return StringUtils.defaultIfBlank(_description, _name);
    }

    /*
     * (non-Javadoc)
     * @see org.nrg.xnat.upload.data.SessionVariable#setDescription(java.lang.String)
     */
    @Override
    public String setDescription(final String description) {
        final String old = _description;
        _description = description;
        return old;
    }

    /*
     * (non-Javadoc)
     * @see org.nrg.xnat.upload.data.SessionVariable#getDescription()
     */
    @Override
    public String getMessage() {
        return StringUtils.defaultIfBlank(_message, null);
    }

    public void setMessage(final String message) {
        _message = message;
    }

    /*
     * (non-Javadoc)
     * @see org.nrg.xnat.upload.data.SessionVariable#getExportField()
     */
    @Override
    public String getExportField() {
        return _exportField;
    }

    /*
     * (non-Javadoc)
     * @see org.nrg.xnat.upload.data.SessionVariable#getName()
     */
    @Override
    public final String getName() {
        return _name;
    }

    /*
     * (non-Javadoc)
     * @see org.nrg.xnat.upload.data.SessionVariable#isEditable()
     */
    @Override
    public boolean isMutable() {
        return _mutable;
    }

    /*
     * (non-Javadoc)
     * @see org.nrg.xnat.upload.data.SessionVariable#fixValue()
     */
    @Override
    public SessionVariable fixValue() {
        _mutable = false;
        return this;
    }

    /*
     * (non-Javadoc)
     * @see org.nrg.xnat.upload.data.SessionVariable#setEditable(boolean)
     */
    @Override
    public SessionVariable fixValue(final String value) throws InvalidValueException {
        setValue(value);
        return fixValue();
    }

    /*
     * (non-Javadoc)
     * @see org.nrg.xnat.upload.data.SessionVariable#validate(java.lang.String)
     */
    @Override
    public final String validate(final String value) throws InvalidValueException {
        StringBuilder sb = null;
        for (final ValueValidator validator : _validators) {
            if (validator.isValid(value)) {
                final String message = validator.getMessage(value);
                if (null != message) {
                    if (null == sb) {
                        sb = new StringBuilder(message);
                    } else {
                        sb.append("; ").append(message);
                    }
                }
            } else {
                throw new InvalidValueException(validator.getMessage(value));
            }
        }
        return null == sb ? null : sb.toString();
    }

    /**
     * Adds a "shadow" variable to this session variable.
     *
     * @param shadow The shadow to add.
     */
    public final void addShadow(final SessionVariable shadow) {
        if (!_variables.contains(shadow)) {
            _variables.add(shadow);
        }
    }

    protected VariableWrapper getVariableWrapper() {
        return _variable;
    }

    protected void setVariable(final org.nrg.dcm.edit.Variable variable) {
        _variable = new VariableWrapper(variable);
    }

    protected void setVariable(final org.nrg.dicom.dicomedit.Variable variable) {
        _variable = new VariableWrapper(variable);
    }

    protected void setDisplayValue(final DocumentListener listener, final JTextField textField, final String value) {
        final Document d = textField.getDocument();
        synchronized (this) {
            d.removeDocumentListener(listener);
            logger.trace("Setting text field for " + getName() + " = " + value);
            textField.setText(value);
            d.addDocumentListener(listener);
        }
    }

    protected void editTo(final String value) {
        try {
            setMessage(validate(value));
            getVariableWrapper().setValue(value);
            fireHasChanged();
        } catch (InvalidValueException e) {
            fireIsInvalid(getVariableWrapper().getWrappedObject(), e.getMessage());
        }
    }

    /**
     * Notify all listeners that the value of this variable has changed.
     */
    protected final void fireHasChanged() {
        final String value = getValue();
        logger.trace("{} value has changed to {}", this, value);
        for (final ValueListener listener : _listeners) {
            logger.trace("{} notifying listener {} of value change", this, listener);
            listener.hasChanged(this);
        }
        for (final SessionVariable shadow : _variables) {
            try {
                shadow.setValue(value);
            } catch (InvalidValueException e) {
                logger.error(this + "unable to set shadow value", e);
            }
        }
    }

    /**
     * Notify all listeners that the user attempted to set this variable
     * to an invalid value
     *
     * @param value   the attempted invalid value
     * @param message explanation of what went wrong
     */
    protected final void fireIsInvalid(final Object value, final String message) {
        logger.trace("attempted to set {} to invalid value {}", this, value);
        for (final ValueListener listener : _listeners) {
            logger.trace("{} notifying listener {} of invalid value", this, listener);
            listener.isInvalid(this, value, message);
        }
    }

    private static final Logger logger = LoggerFactory.getLogger(AbstractSessionVariable.class);

    private final Set<ValueListener>   _listeners  = Sets.newLinkedHashSet();
    private final Set<ValueValidator>  _validators = Sets.newLinkedHashSet();
    private final Set<SessionVariable> _variables  = Sets.newLinkedHashSet();

    private boolean _mutable = true;

    private final String          _name;
    private final String          _exportField;
    private       String          _description;
    private       String          _message;
    private       VariableWrapper _variable;
}
