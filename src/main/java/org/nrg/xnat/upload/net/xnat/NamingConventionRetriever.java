package org.nrg.xnat.upload.net.xnat;

import java.util.concurrent.Callable;

import org.apache.commons.lang3.StringUtils;
import org.json.JSONException;
import org.json.JSONObject;
import org.nrg.xnat.upload.net.HttpException;
import org.nrg.xnat.upload.net.RestServer;
import org.nrg.xnat.upload.net.StringResponseProcessor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class NamingConventionRetriever implements Callable<String> {
    private static final Logger logger = LoggerFactory.getLogger(NamingConventionRetriever.class);
    private final RestServer xnat;
    private final String     projectPath;
    private final String sitePath = "/REST/config/cr_naming/template?contents=true";

    public NamingConventionRetriever(final RestServer xnat, final String project) {
        this.xnat = xnat;
        projectPath = "/REST/projects/" + project + "/config/cr_naming/template?contents=true";
    }

    public String call() {
        try {
        	if(xnat==null){
        		return null;
        	}
        	
        	StringResponseProcessor processor = new StringResponseProcessor();
            // check to see if we got back a status page instead of the setting
            // if so, there's no project specific list, so just get the site wide setting
            try {
            	xnat.doGet(projectPath, processor);
            	JSONObject json=new JSONObject(processor.toString());
            	final String temp=json.getString("pattern");
            	if(StringUtils.equals(temp, "DEFAULT")){
                	logger.debug("project specific naming convention is DEFAULT");
            		throw new Exception("Use the site-wide script");
            	}else if (StringUtils.isBlank(temp)){
                	logger.debug("project specific naming convention is empty");
            		return null;
            	}else {
                	logger.debug("project specific naming convention is "+temp);
            		return StringUtils.remove(temp, '\n');
            	}
            } catch (Throwable t) {
            	logger.debug("failed to retrieve project specific naming convention, querying site-wide default");
            	processor = new StringResponseProcessor();
                xnat.doGet(sitePath, processor);
                JSONObject json=new JSONObject(processor.toString());
            	final String temp=json.getString("pattern");
                if(StringUtils.equals(temp, "DEFAULT")){
                	logger.debug("site-wide naming convention is DEFAULT");
            		return null;
            	}else if (StringUtils.isBlank(temp)){
                	logger.debug("site-wide naming convention is empty");
            		return null;
            	}else {
                	logger.debug("site-wide naming convention is "+temp);
            		return StringUtils.remove(temp, '\n');
            	}
            }
        } catch (JSONException t) {
            logger.error("", t);
            return null;
        } catch (HttpException t) {
        	if(t.getResponseCode()==404){
            	logger.debug("no site-wide naming convention configured");
        		return null;
        	}else{
                logger.error("", t);
                return null;
        	}
        }catch (Throwable t) {
            logger.error("", t);
        	//default to not required
            return null;
        }
    }

}
