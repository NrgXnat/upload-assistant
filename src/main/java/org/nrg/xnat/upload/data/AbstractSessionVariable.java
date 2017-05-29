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
import org.nrg.dicom.mizer.values.ConstantValue;
import org.nrg.dicom.mizer.values.Value;
import org.nrg.dicom.mizer.variables.BasicVariable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Set;

/**
 * Provides the base class for transporting variables extracted from anonymization scripts and a DICOM session.
 */
public abstract class AbstractSessionVariable extends BasicVariable implements SessionVariable {
    /**
     * Creates the variable with the indicated name.
     *
     * @param name The name of the variable to create.
     */
    protected AbstractSessionVariable(final String name) {
        super(name);
    }

    /**
     * Creates the variable with the indicated name and export field.
     *
     * @param name        The name of the variable to create.
     * @param exportField The export field of the variable to create.
     */
    protected AbstractSessionVariable(final String name, final String exportField) {
        super(name);
        setExportField(exportField);
    }

    /**
     * {@inheritDoc}
     */
    public String evaluate() {
        final Value value = getValue();
        return value == null ? null : value.asString();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public abstract String getValueMessage();

    /**
     * {@inheritDoc}
     */
    @Override
    public final void addListener(final ValueListener listener) {
        if (!listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void removeListener(final ValueListener listener) {
        listeners.remove(listener);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final void addValidator(final ValueValidator validator) {
        if (!validators.contains(validator)) {
            validators.add(validator);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isMutable() {
        return isMutable;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SessionVariable fixValue() {
        isMutable = false;
        return this;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SessionVariable fixValue(final String value) throws InvalidValueException {
        setValue(new ConstantValue(value));
        return fixValue();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final String validate(final String value) throws InvalidValueException {
        StringBuilder sb = null;
        for (final ValueValidator validator : validators) {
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
        if (!shadows.contains(shadow)) {
            shadows.add(shadow);
        }
    }

    /**
     * Notify all listeners that the value of this variable has changed.
     */
    protected final void fireHasChanged() {
        final Value value = getValue();
        logger.trace("{} value has changed to {}", this, value);
        for (final ValueListener listener : listeners) {
            logger.trace("{} notifying listener {} of value change", this, listener);
            listener.hasChanged(this);
        }
        for (final SessionVariable shadow : shadows) {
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
        for (final ValueListener listener : listeners) {
            logger.trace("{} notifying listener {} of invalid value", this, listener);
            listener.isInvalid(this, value, message);
        }
    }

    private static final Logger logger = LoggerFactory.getLogger(AbstractSessionVariable.class);

    private final Set<ValueListener>   listeners  = Sets.newLinkedHashSet();
    private final Set<ValueValidator>  validators = Sets.newLinkedHashSet();
    private final Set<SessionVariable> shadows    = Sets.newLinkedHashSet();
    private       boolean              isMutable  = true;
}
