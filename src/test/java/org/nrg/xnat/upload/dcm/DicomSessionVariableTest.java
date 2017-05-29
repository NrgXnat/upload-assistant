/*
 * upload-assistant: org.nrg.xnat.upload.dcm.DicomSessionVariableTest
 * XNAT http://www.xnat.org
 * Copyright (c) 2016, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */
package org.nrg.xnat.upload.dcm;

import com.google.common.collect.ImmutableSet;
import org.dcm4che2.data.DicomObject;
import org.junit.Ignore;
import org.junit.Test;
import org.nrg.dicom.mizer.exceptions.MultipleInitializationException;
import org.nrg.dicom.mizer.exceptions.ScriptEvaluationException;
import org.nrg.dicom.mizer.objects.DicomObjectI;
import org.nrg.dicom.mizer.values.Value;
import org.nrg.dicom.mizer.variables.Variable;
import org.nrg.xnat.upload.data.SessionVariable.InvalidValueException;
import org.nrg.xnat.upload.data.ValueListener;
import org.nrg.xnat.upload.data.ValueValidator;

import java.awt.*;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class DicomSessionVariableTest {
	private DicomSessionVariable makeDicomSessionVariable(String name, DicomObjectI dicomObject) {
		return new DicomSessionVariable(name, dicomObject) {
			public void refresh() {}		
			public Component getEditor() { return null; }
		};
	}
	
	/**
	 * Test method for {@link DicomSessionVariable#getSessionVariable(String, DicomObject)}.
	 */
	@Test
	public void testGetSessionVariable() {
		final String name = "foo";
		final Variable v = mock(Variable.class);
		when(v.getName()).thenReturn(name);
		final DicomSessionVariable dsv = DicomSessionVariable.getSessionVariable(name, mock(DicomObject.class));
		assertEquals(name, dsv.getName());
	}

	/**
	 * Test method for {@link DicomSessionVariable#getValue()}.
	 */
	@Test
	public void testGetValue() throws InvalidValueException {
		final Value value = mock(Value.class);
		when(value.asString()).thenReturn("foo");
		final Variable v = mock(Variable.class);
		when(v.getValue()).thenReturn(value);
		
		final DicomSessionVariable tdv = makeDicomSessionVariable(value.asString(), mock(DicomObjectI.class));
		assertEquals(value.asString(), tdv.getValue().asString());
	}
	
	/**
	 * Test method for {@link DicomSessionVariable#getValue()}.
	 */
	@Test
	public void testGetNoValue() throws InvalidValueException {
		final Variable v = mock(Variable.class);
		when(v.getValue()).thenReturn(null);
		when(v.getInitialValue()).thenReturn(null);
		
		final DicomSessionVariable tdv = makeDicomSessionVariable("var", mock(DicomObjectI.class));
		assertNull(tdv.getValue());
	}

	/**
	 * Test method for {@link DicomSessionVariable#getValue()}.
	 * @throws ScriptEvaluationException 
	 */
	@Test
	public void testGetValueFromInitialValue() throws InvalidValueException,ScriptEvaluationException {
		final String value = "foo";
		final Variable v = mock(Variable.class);
		final Value iv = mock(Value.class);
		final DicomObjectI dobj = mock(DicomObjectI.class);
		when(v.getValue()).thenReturn(null);
		when(v.getInitialValue()).thenReturn(iv);
		when(iv.on(dobj)).thenReturn(value);
		
		final DicomSessionVariable tdv = makeDicomSessionVariable("var", dobj);
		assertEquals(value, tdv.getValue().asString());
	}

	/**
	 * Test method for {@link DicomSessionVariable#editTo(java.lang.String)}.
	 */
	@Test
	public void testEditTo() {
		final String newValue = "yak";
		final ValueListener listener = mock(ValueListener.class);
		final Variable v = mock(Variable.class);
		
		final DicomSessionVariable tdv = makeDicomSessionVariable("var", mock(DicomObjectI.class));
		tdv.addListener(listener);
		tdv.editTo(newValue);
		verify(v).setValue(newValue);
		verify(listener).hasChanged(tdv);
	}

	/**
	 * Test method for {@link DicomSessionVariable#editTo(java.lang.String)}.
	 */
	@Test
	public void testEditToInvalid() {
		final String bad = "bad";
		final ValueListener listener = mock(ValueListener.class);
		final ValueValidator validator = mock(ValueValidator.class);
		final Variable variable = mock(Variable.class);
		when(validator.isValid(bad)).thenReturn(false);
		
		final DicomSessionVariable tdv = makeDicomSessionVariable("var", mock(DicomObjectI.class));
		tdv.addValidator(validator);
		tdv.addListener(listener);
		tdv.editTo(bad);
		verify(listener).isInvalid(eq(tdv), eq(variable), anyString());
		verify(variable, never()).setValue(anyString());
	}

	/**
	 * Test method for {@link DicomSessionVariable#isHidden()}.
	 */
	@Test
	public void testIsHiddenFalse() {
		final Variable v = mock(Variable.class);
		when(v.isHidden()).thenReturn(false);
		final DicomSessionVariable tdv = makeDicomSessionVariable("var", mock(DicomObjectI.class));
		assertFalse(tdv.isHidden());
		verify(v).isHidden();
	}
	
	/**
	 * Test method for {@link DicomSessionVariable#isHidden()}.
	 */
	@Test
	public void testIsHiddenTrue() {
		final Variable v = mock(Variable.class);
		when(v.isHidden()).thenReturn(true);
		final DicomSessionVariable tdv = makeDicomSessionVariable("var", mock(DicomObjectI.class));
		assertTrue(tdv.isHidden());
		verify(v).isHidden();
	}

	/**
	 * Test method for {@link DicomSessionVariable#setIsHidden(boolean)}.
	 */
	@Test
	public void testSetIsHidden() {
		final Variable v = mock(Variable.class);
		final DicomSessionVariable tdv = makeDicomSessionVariable("var", mock(DicomObjectI.class));
		tdv.setIsHidden(true);
		verify(v).setIsHidden(true);
	}

	/**
	 * Test method for {@link DicomSessionVariable#setValue(java.lang.String)}.
	 * @throws InvalidValueException 
	 */
	@Test
	public void testSetValue() throws InvalidValueException {
		final Value oldValue = mock(Value.class);
		final String newValue = "bar";
		final Variable v = mock(Variable.class);
		when(oldValue.asString()).thenReturn("foo");
		when(v.getValue()).thenReturn(oldValue);

		final DicomSessionVariable tdv = makeDicomSessionVariable("var", mock(DicomObjectI.class));
		assertEquals(oldValue.asString(), tdv.setValue(newValue));
		verify(v).setValue(newValue);
	}

	/**
	 * Test method for {@link DicomSessionVariable#setInitialValue(String)}.
	 */
	@Test
	public void testSetInitialValue() throws MultipleInitializationException {
		final Value initial = mock(Value.class);
		final Variable v = mock(Variable.class);
		final DicomSessionVariable tdv = makeDicomSessionVariable("foo", mock(DicomObjectI.class));
		tdv.setInitialValue("initial");
		verify(v).setInitialValue(initial);
	}
	
	/**
	 * Test method for {@link DicomSessionVariable#setInitialValue(String)}.
	 * @throws MultipleInitializationException 
	 */
	@Test(expected = MultipleInitializationException.class)
	public void testSetInitialValueMultiple() throws MultipleInitializationException {
		final Value initial = mock(Value.class);
		final Value second = mock(Value.class);
		final Variable v = mock(Variable.class);
		doThrow(new MultipleInitializationException(v, initial, second)).when(v).setInitialValue("second");
		final DicomSessionVariable tdv = makeDicomSessionVariable("var", mock(DicomObjectI.class));
		tdv.setInitialValue("initial");
		tdv.setInitialValue("second");
	}


	/**
	 * Test method for
	 */
	@Test
	@Ignore
	public void testGetTagsNoInitialValue() {
		final Variable v = mock(Variable.class);
		when(v.getInitialValue()).thenReturn(null);
		final DicomSessionVariable tdv = makeDicomSessionVariable("name", mock(DicomObjectI.class));
		// assertTrue(tdv.getTags().isEmpty());
	}

	/**
	 * Test method for
	 */
	@Test
    @Ignore
	public void testGetTagsWithInitialValue() {
		final SortedSet<Long> tags = new TreeSet<>(ImmutableSet.of(1L, 2L, 3L, 4L));
		final Variable v = mock(Variable.class);
		final Value iv = mock(Value.class);
		when(v.getInitialValue()).thenReturn(iv);
		when(iv.getTags()).thenReturn(tags);
		final DicomSessionVariable tdv = makeDicomSessionVariable("var", mock(DicomObjectI.class));
		// assertEquals(tags, tdv.getTags());
	}

	/**
	 * Test method for
	 */
	@Test
    @Ignore
	public void testGetVariablesNoInitialValue() {
		final Variable v = mock(Variable.class);
		when(v.getInitialValue()).thenReturn(null);
		final DicomSessionVariable tdv = makeDicomSessionVariable("var", mock(DicomObjectI.class));
		// assertTrue(tdv.getVariables().isEmpty());
	}

	/**
	 * Test method for
	 */
	@Test
    @Ignore
	public void testGetVariablesWithInitialValue() {
		final Set variables = ImmutableSet.of("some", "arbitrary", "objects", 4);
		final Variable v = mock(Variable.class);
		final Value iv = mock(Value.class);
		when(v.getInitialValue()).thenReturn(iv);
		when(iv.getVariables()).thenReturn(variables);
		final DicomSessionVariable tdv = makeDicomSessionVariable("var", mock(DicomObjectI.class));
		// assertEquals(variables, tdv.getVariables());
	}


	/**
	 * Test method for
	 */
	@Test
	public void testHasChanged() {
		final ValueListener listener = mock(ValueListener.class);
		final Variable v = mock(Variable.class);
		final DicomSessionVariable tdv = makeDicomSessionVariable("name", mock(DicomObjectI.class));
		tdv.addListener(listener);
		tdv.hasChanged(tdv);
		verify(listener).hasChanged(tdv);
	}
}
