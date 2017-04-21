/*
 * upload-assistant: org.nrg.xnat.upload.ecat.TextEcatVariable
 * XNAT http://www.xnat.org
 * Copyright (c) 2016, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */
package org.nrg.xnat.upload.ecat;

import java.awt.Component;

import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import org.nrg.ecat.edit.Variable;

public class TextEcatVariable extends EcatSessionVariable implements DocumentListener {
	/**
	 * Creates a new instance for the indicated variable.
	 * @param variable    The variable for which an ECAT session variable should be created.
	 */
	public TextEcatVariable(final Variable variable) {
		super(variable);

		final Object value = variable.getValue();
		_textField = new JTextField(null == value ? null : value.toString());
		_textField.getDocument().addDocumentListener(this);
	}

	/* (non-Javadoc)
	 * @see org.nrg.xnat.upload.data.SessionVariable#getEditor()
	 */
	public Component getEditor() { return _textField; }

	/* (non-Javadoc)
	 * @see org.nrg.xnat.upload.data.SessionVariable#refresh()
	 */
	public void refresh() {
		// setDisplayValue(this, _textField, getValue());
	}

	/*
	 * (non-Javadoc)
	 * @see javax.swing.event.DocumentListener#changedUpdate(javax.swing.event.DocumentEvent)
	 */
	public void changedUpdate(final DocumentEvent event) {
		editTo(_textField.getText());
	}

	/*
	 * (non-Javadoc)
	 * @see javax.swing.event.DocumentListener#insertUpdate(javax.swing.event.DocumentEvent)
	 */
	public void insertUpdate(final DocumentEvent event) {
		editTo(_textField.getText());
	}
	
	/*
	 * (non-Javadoc)
	 * @see javax.swing.event.DocumentListener#removeUpdate(javax.swing.event.DocumentEvent)
	 */
	public void removeUpdate(final DocumentEvent event) {
		editTo(_textField.getText());
	}

	private final JTextField _textField;
}
