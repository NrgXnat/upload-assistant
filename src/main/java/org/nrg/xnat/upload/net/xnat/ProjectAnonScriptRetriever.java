/*
 * upload-assistant: org.nrg.xnat.upload.net.xnat.ProjectAnonScriptRetriever
 * XNAT http://www.xnat.org
 * Copyright (c) 2017, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */

package org.nrg.xnat.upload.net.xnat;

import org.apache.commons.lang3.text.StrSubstitutor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Callable;

import static org.nrg.xnat.upload.application.UploadAssistant.getRestServer;

public class ProjectAnonScriptRetriever implements Callable<String> {
    public ProjectAnonScriptRetriever(final String project) {
        _project = project;
    }

    @Override
    public String call() throws Exception {
        final Map<String, String> values = new HashMap<>();
        values.put("project", _project);
        values.put("resource", "status");
        final Collection<?> status = getRestServer().getValues(new StrSubstitutor(values).replace(URL_TEMPLATE), "edit");
        _log.trace("project {} script status: {}", _project, status);
        if (status.contains("true")) {
            values.put("resource", "script");
            final Collection<?> scripts = getRestServer().getValues(new StrSubstitutor(values).replace(URL_TEMPLATE), "script");
            _log.trace("project {} script text: {}", _project, scripts);
            for (final Object script : scripts) {
                if (null == script) {
                    continue;
                }
                return script.toString();
            }
        }
        return null;
    }

    private final static String URL_TEMPLATE = "/data/config/edit/projects/${project}/image/dicom/${resource}";
    private final static Logger _log         = LoggerFactory.getLogger(ProjectAnonScriptRetriever.class);

    private final String _project;
}
