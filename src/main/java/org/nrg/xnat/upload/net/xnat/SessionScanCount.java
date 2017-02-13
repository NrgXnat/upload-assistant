package org.nrg.net.xnat;

import java.util.Map;
import java.util.concurrent.Callable;

import org.apache.commons.lang.StringUtils;
import org.json.JSONException;
import org.json.JSONObject;
import org.nrg.net.RestServer;
import org.nrg.net.RestServer.JSONDecoder;
import org.nrg.net.StringResponseProcessor;
import org.nrg.net.xnat.ProjectSessionLister.ProjectSession;
import org.nrg.net.xnat.ProjectSessionLister.ProjectSessionCollection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.common.collect.Maps;

public final class SessionScanCount implements Callable<Integer> {
    private final RestServer xnat;
    private final String project;
    private final String label;

    public SessionScanCount(final RestServer xnat, String project, String label) {
        this.xnat = xnat;
        this.project=project;
        this.label=label;
    }

    public Integer call() {
        final SessionExtractor processor= new SessionExtractor();
        try {
            xnat.doGet("/REST/experiments?format=json&columns=label,xnat:experimentData/meta/status,xnat:imageSessionData/scans/scan/ID&label="+ label +"&project="+ project, processor);
            
            Map<String,Integer> counts= processor.get();
            
            if(counts.size()==0 || counts.get(label)==null){
            	return 0;
            }else{
            	return counts.get(label);
            }
        } catch (Throwable t) {
            return 0;
        }
    }
	
    private static final class SessionExtractor implements JSONDecoder {
        private final Logger logger = LoggerFactory.getLogger(SessionExtractor.class);
        Map<String,Integer> map=Maps.newHashMap();
        /*
         * (non-Javadoc)
         * @see org.nrg.net.RestOpManager.JSONDecoder#decode(org.json.JSONObject)
         */
        public void decode(final JSONObject o) throws JSONException {
        	String label=o.optString("label");
        	if(StringUtils.isEmpty(label)){
        		return;
        	}
        	
        	if(!map.containsKey(label)){
            	map.put(label, new Integer(0));
        	}

        	String scan=o.optString("xnat:imagesessiondata/scans/scan/id");
        	if(!StringUtils.isEmpty(scan)){
        		map.put(label, map.get(label) +1);
        	}
        }

        public Map<String,Integer> get() {
            return map;
        }
    }
   
    
}
