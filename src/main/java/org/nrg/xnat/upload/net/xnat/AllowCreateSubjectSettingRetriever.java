package org.nrg.xnat.upload.net.xnat;

import java.util.concurrent.Callable;

import org.apache.commons.lang3.StringUtils;
import org.nrg.xnat.upload.net.RestServer;
import org.nrg.xnat.upload.net.StringResponseProcessor;

public final class AllowCreateSubjectSettingRetriever implements Callable<Boolean> {
    private final RestServer xnat;
    private final String     projectPath;
    private final String sitePath = "/REST/config/applet/allow-create-subject?contents=true";

    public AllowCreateSubjectSettingRetriever(final RestServer xnat, final String project) {
        this.xnat = xnat;
        projectPath = "/REST/projects/" + project + "/config/applet/allow-create-subject?contents=true";
    }

    public Boolean call() {
        final StringResponseProcessor processor = new StringResponseProcessor();
        try {
            // check to see if we got back a status page instead of the setting
            // if so, there's no project specific list, so just get the site wide setting
            try {
                xnat.doGet(projectPath, processor);
            } catch (Throwable t) {
                xnat.doGet(sitePath, processor);
            }
            String setting = processor.toString();
            
            return (StringUtils.equalsIgnoreCase("true", setting) || StringUtils.equalsIgnoreCase("true\n", setting));
        } catch (Throwable t) {
        	//default to not required
            return true;
        }
    }

}
