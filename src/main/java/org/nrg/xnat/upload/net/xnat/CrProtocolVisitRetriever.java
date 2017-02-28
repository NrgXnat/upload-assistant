package org.nrg.net.xnat;

import java.util.concurrent.Callable;

import org.apache.commons.lang.StringUtils;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.nrg.net.HttpException;
import org.nrg.net.RestServer;
import org.nrg.net.StringResponseProcessor;
import org.nrg.upload.data.Project;
import org.nrg.util.VisitTemplate;
import org.nrg.util.VisitTemplateI;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CrProtocolVisitRetriever implements Callable<VisitTemplateI> {
    private final Logger logger = LoggerFactory.getLogger(CrProtocolVisitRetriever.class);
    private final RestServer xnat;
    private final String projectPath;
    private final String sitePath = "/REST/config/cr_protocol/default?contents=true";
    private final Project project;

    public CrProtocolVisitRetriever(final RestServer xnat, final Project project) {
        this.xnat = xnat;
        projectPath = "/REST/projects/" + project + "/config/cr_protocol/template?contents=true";
        this.project=project;
    }

    public VisitTemplateI call() {
        try {
        	if(xnat==null){
        		return null;
        	}
        	StringResponseProcessor processor = new StringResponseProcessor();
        	VisitTemplate defaultVisit=null;
            // check to see if we got back a status page instead of the setting
            // if so, there's no project specific list, so just get the site wide setting
            try {
            	xnat.doGet(projectPath, processor);
                JSONObject json=new JSONObject(processor.toString());
                defaultVisit=new VisitTemplate(json,project);
            	if(StringUtils.equals(defaultVisit.getKey(), "DEFAULT")){
                	logger.debug("project specific visit template is DEFAULT");
            		throw new Exception("Use the site-wide script");
            	}else if (StringUtils.isBlank(defaultVisit.getKey())){
                	logger.debug("project specific visit template is empty");
            		return null;
            	}else {
                	logger.debug("project specific visit template is "+defaultVisit.getKey());
            	}
            } catch (Throwable t) {
            	logger.debug("failed to retrieve project specific visit template, querying site-wide default");
            	processor = new StringResponseProcessor();
                xnat.doGet(sitePath, processor);
                JSONObject json=new JSONObject(processor.toString());
                defaultVisit=new VisitTemplate(json,project);
            }
            
            if(defaultVisit!=null){
            	processor = new StringResponseProcessor();
            	xnat.doGet(String.format("/data/config/cr_protocol/templates/%s?contents=true", defaultVisit.getKey()), processor);
            	JSONArray visits = new JSONArray (processor.toString());
            	defaultVisit.setVisits(visits);
            	logger.debug("project specific visit template downloaded with " + defaultVisit.getVisits().size() + " visits");
            }
            
            return defaultVisit;
        } catch (JSONException t) {
            logger.error("", t);
            return null;
        } catch (HttpException t) {
        	if(t.getResponseCode()==404){
            	logger.debug("no site-wide visit template configured",t);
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
