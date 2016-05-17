/*
 * Entity
 * XNAT http://www.xnat.org
 * Copyright (c) 2014, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 *
 * Last modified 7/10/13 12:40 PM
 */
package org.nrg.xnat.upload.dcm;

import java.util.Collection;
import java.util.Map;

public interface Entity {
	Collection<Study> getStudies();
	Collection<Series> getSeries();
	Map<Attribute,Object> getAttributes();
	Object get(Attribute a);
}
