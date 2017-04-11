/*
 * upload-assistant: org.nrg.xnat.upload.net.xnat.ProjectSessionLister
 * XNAT http://www.xnat.org
 * Copyright (c) 2016, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */
package org.nrg.xnat.upload.net.xnat;

import java.io.IOException;
import java.util.concurrent.Callable;

import org.json.JSONException;
import org.json.JSONObject;
import org.nrg.xnat.upload.net.RestServer;
import org.nrg.xnat.upload.net.JSONDecoder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ProjectSessionLister implements Callable<ProjectSessionCollection> {
	private final RestServer xnat;
	private final String     path;
	
	public ProjectSessionLister(final RestServer xnat, final String project) {
		this.xnat = xnat;

		final StringBuilder sb = new StringBuilder("/REST/projects/");
		sb.append(project);
		sb.append("/experiments?columns=ID,label,xnat:experimentData/meta/status&format=json");
		path = sb.toString();
	}

	/*
	 * (non-Javadoc)
	 * @see java.util.concurrent.Callable#call()
	 */
	public ProjectSessionCollection call() throws IOException,JSONException {
		final ProjectSessionExtractor extractor = new ProjectSessionExtractor();
        xnat.doGet(path, extractor);
        return extractor.getSessions();
	}
	
    private static final class ProjectSessionExtractor implements JSONDecoder {
        private static final Logger logger = LoggerFactory.getLogger(ProjectSessionExtractor.class);
        ProjectSessionCollection sessions=new ProjectSessionCollection();

        /*
         * (non-Javadoc)
         * @see org.nrg.net.RestOpManager.JSONDecoder#decode(org.json.JSONObject)
         */
        public void decode(final JSONObject o) throws JSONException {
        	final ProjectSession ps=new ProjectSession();
        	ps.setId(o.optString("ID"));
        	ps.setLabel(o.optString("label"));
        	ps.setStatus(o.optString("xnat:experimentdata/meta/status"));
        	sessions.add(ps);
        }

        public ProjectSessionCollection getSessions() {
            return sessions;
        }
    }

}
