/*
 * upload-assistant: org.nrg.xnat.upload.dcm.TextDicomVariable
 * XNAT http://www.xnat.org
 * Copyright (c) 2016, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */
package org.nrg.xnat.upload.dcm;

import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.Document;

import org.dcm4che2.data.DicomObject;
import org.nrg.dicom.mizer.objects.DicomObjectFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class TextDicomVariable extends DicomSessionVariable implements DocumentListener {
	private final Logger logger = LoggerFactory.getLogger(TextDicomVariable.class);
	private final JTextField text;
	
	TextDicomVariable(final String name, final DicomObject sample) {
		this(name, null, sample);
	}

	TextDicomVariable(final String name, final String value, final DicomObject sample) {
		super(name, DicomObjectFactory.newInstance(sample));
		text = new JTextField(value);
		text.getDocument().addDocumentListener(this);
	}
	
	/*
	 * (non-Javadoc)
	 * @see javax.swing.event.DocumentListener#changedUpdate(javax.swing.event.DocumentEvent)
	 */
	public void changedUpdate(final DocumentEvent e) {
		editTo(text.getText());
	}
	
	/*
	 * (non-Javadoc)
	 * @see org.nrg.xnat.upload.data.SessionVariable#getEditor()
	 */
    public JTextField getEditor() {
        return text;
    }
		
	/*
	 * (non-Javadoc)
	 * @see javax.swing.event.DocumentListener#insertUpdate(javax.swing.event.DocumentEvent)
	 */
	public void insertUpdate(final DocumentEvent e) {
		editTo(text.getText());
	}
	
	/*
	 * (non-Javadoc)
	 * @see javax.swing.event.DocumentListener#removeUpdate(javax.swing.event.DocumentEvent)
	 */
	public void removeUpdate(final DocumentEvent e) {
		editTo(text.getText());
	}
	
	public void refresh() {
		setDisplayValue(evaluate());
	}
	
	private String setDisplayValue(final String value) {
		final String old = text.getText();
		final Document d = text.getDocument();
		synchronized(this) {
			d.removeDocumentListener(this);
			logger.trace("Setting text field for " + this.getName() + " = " + value);
			text.setText(value);
			d.addDocumentListener(this);
		}
		return old;
	}
	
	/*
	 * (non-Javadoc)
	 * @see DicomSessionVariable#setValue(java.lang.String)
	 */
	public String setValue(final String value) throws InvalidValueException {
		final String old = super.setValue(value);
		setDisplayValue(value);
		return old;
	}
}
