package org.nrg.util;

import org.nrg.upload.data.Subject;

public interface VisitModalityI {

	public abstract String getKey();

	public abstract String getLabel();

	public abstract String getModality();
		
	public abstract void setSubject(Subject subject);
	
	public abstract Subject getSubject();
	
	public abstract boolean isEnabled();
	
	public abstract String getStatus();

	public abstract String getDisplay();

}