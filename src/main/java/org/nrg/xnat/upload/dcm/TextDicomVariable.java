/*
 * upload-assistant: org.nrg.xnat.upload.dcm.TextDicomVariable
 * XNAT http://www.xnat.org
 * Copyright (c) 2016, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */
package org.nrg.xnat.upload.dcm;

import org.dcm4che2.data.DicomObject;
import org.nrg.dcm.edit.Variable;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

final class TextDicomVariable extends DicomSessionVariable implements DocumentListener {
	TextDicomVariable(final Variable variable, final DicomObject sample) {
		super(variable, sample);

		_textField = new JTextField(variable.getValue());
		_textField.getDocument().addDocumentListener(this);
	}
	
	/*
	 * (non-Javadoc)
	 * @see javax.swing.event.DocumentListener#changedUpdate(javax.swing.event.DocumentEvent)
	 */
	public void changedUpdate(final DocumentEvent e) {
		editTo(_textField.getText());
	}
	
	/*
	 * (non-Javadoc)
	 * @see org.nrg.xnat.upload.data.SessionVariable#getEditor()
	 */
	public JTextField getEditor() { return _textField; }
		
	/*
	 * (non-Javadoc)
	 * @see javax.swing.event.DocumentListener#insertUpdate(javax.swing.event.DocumentEvent)
	 */
	public void insertUpdate(final DocumentEvent e) {
		editTo(_textField.getText());
	}
	
	/*
	 * (non-Javadoc)
	 * @see javax.swing.event.DocumentListener#removeUpdate(javax.swing.event.DocumentEvent)
	 */
	public void removeUpdate(final DocumentEvent e) {
		editTo(_textField.getText());
	}
	
	public void refresh() {
		setDisplayValue(this, _textField, getValue());
	}
	
	/*
	 * (non-Javadoc)
	 * @see DicomSessionVariable#setValue(java.lang.String)
	 */
	public String setValue(final String value) throws InvalidValueException {
		final String old = super.setValue(value);
		setDisplayValue(this, _textField, value);
		return old;
	}

	private final JTextField _textField;
}
