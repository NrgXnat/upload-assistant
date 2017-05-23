/*
 * upload-assistant: org.nrg.xnat.upload.net.xnat.ProjectAnonScriptRetriever
 * XNAT http://www.xnat.org
 * Copyright (c) 2017, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */

package org.nrg.xnat.upload.net.xnat;

import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.text.StrSubstitutor;
import org.nrg.dicom.mizer.service.MizerException;
import org.nrg.dicom.mizer.service.impl.MizerContextWithScript;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Callable;

import static org.nrg.xnat.upload.application.UploadAssistant.getRestServer;

public class AnonScriptRetriever implements Callable<MizerContextWithScript> {

    public static final String PROJ_ANON_SCRIPT_ID = "id";
    public static final String PROJ_ANON_EDIT      = "edit";
    public static final String PROJ_ANON_SCRIPT    = "script";
    public static final String PROJ_ANON_STATUS    = "status";
    public static final String PROJ_ANON_VERSION   = "version";
    public static final String PROJ_ANON_CONTENTS  = "contents";

    public AnonScriptRetriever() {
        this(null);
    }

    public AnonScriptRetriever(final String project) {
        _project = project;
    }

    @Override
    public MizerContextWithScript call() throws IOException, MizerException {
        final boolean hasProject = StringUtils.isNotBlank(_project);
        if (hasProject) {
            return getProjectContext();
        }

        final Map<String, String> fetched = getRestServer().getValueMap(SITE_URL_TEMPLATE, PROJ_ANON_STATUS, PROJ_ANON_VERSION, PROJ_ANON_SCRIPT);
        final String              status  = fetched.get(PROJ_ANON_EDIT);

        if (StringUtils.equals(status, "false")) {
            _log.trace("project {} anon script is disabled", _project);
            return null;
        }

        final String script = fetched.get(PROJ_ANON_CONTENTS);
        if (StringUtils.isBlank(script)) {
            return null;
        }

        final MizerContextWithScript context = new MizerContextWithScript();
        context.setScriptId(Long.parseLong(fetched.get(PROJ_ANON_VERSION)));
        context.setScript(script);
        return context;
    }

    private MizerContextWithScript getProjectContext() throws IOException, MizerException {
        final Map<String, String> values = new HashMap<>();
        values.put("project", _project);
        values.put("resource", PROJ_ANON_STATUS);

        final Map<String, String> fetched = getRestServer().getValueMap(new StrSubstitutor(values).replace(PROJECT_URL_TEMPLATE), PROJ_ANON_SCRIPT_ID, PROJ_ANON_EDIT);
        final String              status  = fetched.get(PROJ_ANON_EDIT);

        if (StringUtils.equals(status, "false")) {
            _log.trace("project {} anon script is disabled", _project);
            return null;
        }

        final MizerContextWithScript context = new MizerContextWithScript();
        context.setScriptId(Long.parseLong(fetched.get(PROJ_ANON_SCRIPT_ID)));

        values.put("resource", PROJ_ANON_SCRIPT);
        final Collection<?> scripts = getRestServer().getValues(new StrSubstitutor(values).replace(PROJECT_URL_TEMPLATE), PROJ_ANON_SCRIPT);
        _log.trace("project {} script text: {}", _project, scripts);
        for (final Object script : scripts) {
            if (null == script) {
                continue;
            }
            context.setScript(script.toString());
            _log.trace("project {} script {} enabled and retrieved", _project, context.getScriptId(), status);
            return context;
        }
        _log.trace("project {} script {} was enabled but couldn't find a valid script", _project, context.getScriptId());
        return null;
    }

    private final static String SITE_URL_TEMPLATE    = "/data/config/anon/script?format=json";
    private final static String PROJECT_URL_TEMPLATE = "/data/config/edit/projects/${project}/image/dicom/${resource}";
    private final static Logger _log                 = LoggerFactory.getLogger(AnonScriptRetriever.class);

    private final String _project;
}
