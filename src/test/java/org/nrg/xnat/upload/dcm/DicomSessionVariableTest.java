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
import org.nrg.dcm.edit.MultipleInitializationException;
import org.nrg.dcm.edit.ScriptEvaluationException;
import org.nrg.dcm.edit.Value;
import org.nrg.dcm.edit.Variable;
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
	private DicomSessionVariable makeDicomSessionVariable(String name, DicomObject o) {
		return new DicomSessionVariable(name, o) {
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
		final String value = "foo";
		final Variable v = mock(Variable.class);
		when(v.getValue()).thenReturn(value);
		
		final DicomSessionVariable tdv = makeDicomSessionVariable(value, mock(DicomObject.class));
		assertEquals(value, tdv.getValue());
	}
	
	/**
	 * Test method for {@link DicomSessionVariable#getValue()}.
	 */
	@Test
	public void testGetNoValue() throws InvalidValueException {
		final Variable v = mock(Variable.class);
		when(v.getValue()).thenReturn(null);
		when(v.getInitialValue()).thenReturn(null);
		
		final DicomSessionVariable tdv = makeDicomSessionVariable("var", mock(DicomObject.class));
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
		final DicomObject dobj = mock(DicomObject.class);
		when(v.getValue()).thenReturn(null);
		when(v.getInitialValue()).thenReturn(iv);
		when(iv.on(dobj)).thenReturn(value);
		
		final DicomSessionVariable tdv = makeDicomSessionVariable("var", dobj);
		assertEquals(value, tdv.getValue());
	}

	/**
	 * Test method for {@link DicomSessionVariable#editTo(java.lang.String)}.
	 */
	@Test
	public void testEditTo() {
		final String newValue = "yak";
		final ValueListener listener = mock(ValueListener.class);
		final Variable v = mock(Variable.class);
		
		final DicomSessionVariable tdv = makeDicomSessionVariable("var", mock(DicomObject.class));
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
		
		final DicomSessionVariable tdv = makeDicomSessionVariable("var", mock(DicomObject.class));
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
		final DicomSessionVariable tdv = makeDicomSessionVariable("var", mock(DicomObject.class));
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
		final DicomSessionVariable tdv = makeDicomSessionVariable("var", mock(DicomObject.class));
		assertTrue(tdv.isHidden());
		verify(v).isHidden();
	}

	/**
	 * Test method for {@link DicomSessionVariable#setIsHidden(boolean)}.
	 */
	@Test
	public void testSetIsHidden() {
		final Variable v = mock(Variable.class);
		final DicomSessionVariable tdv = makeDicomSessionVariable("var", mock(DicomObject.class));
		tdv.setIsHidden(true);
		verify(v).setIsHidden(true);
	}

	/**
	 * Test method for {@link DicomSessionVariable#setValue(java.lang.String)}.
	 * @throws InvalidValueException 
	 */
	@Test
	public void testSetValue() throws InvalidValueException {
		final String oldValue = "foo";
		final String newValue = "bar";
		final Variable v = mock(Variable.class);
		when(v.getValue()).thenReturn(oldValue);
		
		final DicomSessionVariable tdv = makeDicomSessionVariable("var", mock(DicomObject.class));
		assertEquals(oldValue, tdv.setValue(newValue));
		verify(v).setValue(newValue);
	}

	/**
	 * Test method for {@link DicomSessionVariable#setInitialValue(String)}.
	 */
	@Test
	public void testSetInitialValue() throws MultipleInitializationException {
		final Value initial = mock(Value.class);
		final Variable v = mock(Variable.class);
		final DicomSessionVariable tdv = makeDicomSessionVariable("foo", mock(DicomObject.class));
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
		final Variable v = mock(Variable.class);
		doThrow(new MultipleInitializationException(v, initial)).when(v).setInitialValue(initial);
		final DicomSessionVariable tdv = makeDicomSessionVariable("var", mock(DicomObject.class));
		tdv.setInitialValue("initial");
	}


	/**
	 * Test method for
	 */
	@Test
	@Ignore
	public void testGetTagsNoInitialValue() {
		final Variable v = mock(Variable.class);
		when(v.getInitialValue()).thenReturn(null);
		final DicomSessionVariable tdv = makeDicomSessionVariable("name", mock(DicomObject.class));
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
		final DicomSessionVariable tdv = makeDicomSessionVariable("var", mock(DicomObject.class));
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
		final DicomSessionVariable tdv = makeDicomSessionVariable("var", mock(DicomObject.class));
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
		final DicomSessionVariable tdv = makeDicomSessionVariable("var", mock(DicomObject.class));
		// assertEquals(variables, tdv.getVariables());
	}


	/**
	 * Test method for
	 */
	@Test
	public void testHasChanged() {
		final ValueListener listener = mock(ValueListener.class);
		final Variable v = mock(Variable.class);
		final DicomSessionVariable tdv = makeDicomSessionVariable("name", mock(DicomObject.class));
		tdv.addListener(listener);
		tdv.hasChanged(tdv);
		verify(listener).hasChanged(tdv);
	}
}
