/*
 * org.nrg.net.xnat.ProjectSessionLister
 * XNAT http://www.xnat.org
 * Copyright (c) 2014, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 *
 * Last modified 1/23/14 12:46 PM
 */
package org.nrg.net.xnat;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;

import org.apache.commons.lang.StringUtils;
import org.json.JSONException;
import org.json.JSONObject;
import org.nrg.net.RestServer;
import org.nrg.net.RestServer.JSONDecoder;
import org.nrg.net.xnat.ProjectSessionLister.ProjectSessionCollection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;

public final class ProjectSessionLister implements Callable<ProjectSessionCollection> {
	private final RestServer xnat;
	private final String path;
	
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
        private final Logger logger = LoggerFactory.getLogger(ProjectSessionExtractor.class);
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
	
	public static class ProjectSession{
		String id;
		String label;
		String status;
		
		public ProjectSession(){}

		public String getId() {
			return id;
		}

		public void setId(String id) {
			this.id = id;
		}

		public String getLabel() {
			return label;
		}

		public void setLabel(String label) {
			this.label = label;
		}

		public String getStatus() {
			return status;
		}

		public void setStatus(String status) {
			this.status = status;
		}
	}
	
	public static class ProjectSessionCollection{
		final List<ProjectSession> sessions=Lists.newArrayList();
		Map<String,String> map=null;
		
		public void add(ProjectSession ps){
			sessions.add(ps);
		}
		
		public List<ProjectSession> getSessions(){
			return sessions;
		}
		
		public Map<String,String> toMap(){
			if(map==null){
				map=Maps.newHashMap();
				for(ProjectSession ps: sessions){
					map.put((StringUtils.isEmpty(ps.getLabel()))?ps.getId():ps.getLabel(), ps.getId());
				}
			}
			
			return map;
		}
	}
}
