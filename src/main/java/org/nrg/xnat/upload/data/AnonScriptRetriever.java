/*
 * upload-assistant: org.nrg.xnat.upload.data.AnonScriptRetriever
 * XNAT http://www.xnat.org
 * Copyright (c) 2017, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */

package org.nrg.xnat.upload.data;

import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.Multimap;
import org.apache.commons.lang3.StringUtils;
import org.nrg.dicom.dicomedit.VersionManager;
import org.nrg.xnat.upload.net.RestServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.Callable;

/**
 * Retrieves anonymization scripts for sites and projects.
 */
public class AnonScriptRetriever implements Callable<AnonScriptRetriever> {

    public static final String DE6_SITE_WIDE = "DE6-siteWide";
    public static final String DEFAULT_SITE_WIDE = "default-siteWide";

    public AnonScriptRetriever(final RestServer restServer, final String projectId) {
        _restServer = restServer;
        _projectId = projectId;
    }

    public static String getDE6ProjectKey(final String projectId) {
        return "DE6-" + projectId;
    }

    public static String getDefaultProjectKey(final String projectId) {
        return "default-" + projectId;
    }

    public boolean hasScriptsFor(final String identifier) {
        return _anonScripts.containsKey(identifier);
    }

    public InputStream getSiteWideScriptStream(final String identifier) {
        if (_anonScripts.size() == 0 || !_anonScripts.containsKey(identifier)) {
            return null;
        }
        final List<String> siteWide = new ArrayList<>(_anonScripts.get(identifier));
        if (siteWide.size() == 0) {
            return null;
        }
        if (siteWide.size() > 1) {
            logger.error("Found more than one site-wide anonymization script, that's weird. Only considering first.");
        }
        return new ByteArrayInputStream(siteWide.get(0).getBytes());
    }

    public Iterator<InputStream> getProjectScriptStreams(final String identifier) {
        if (_anonScripts.size() == 0 || !_anonScripts.containsKey(identifier)) {
            return null;
        }
        final Collection<String> projectScripts = _anonScripts.get(identifier);
        if (projectScripts.size() == 0) {
            return null;
        }

        logger.info("Found {} anonymization scripts for the identifier {}.", projectScripts.size(), identifier);
        return new Iterator<InputStream>() {
            @Override
            public void remove() {
                _scripts.remove();
            }

            @Override
            public boolean hasNext() {
                return _scripts.hasNext();
            }

            @Override
            public InputStream next() {
                return new ByteArrayInputStream(_scripts.next().getBytes());
            }

            private Iterator<String> _scripts = projectScripts.iterator();
        };
    }

    @Override
    public AnonScriptRetriever call() throws Exception {
        final VersionManager versionManager = VersionManager.getInstance();
        final Multimap<String, String> scripts = ArrayListMultimap.create();
        final String siteWideAnonScript = _restServer.getSiteWideAnonScript();
        if (_restServer.isSiteWideAnonScriptEnabled() && StringUtils.isNotBlank(siteWideAnonScript)) {
            // Add it under "DE6" if it's DE6-compatible, otherwise use "default"
            scripts.put(versionManager.isSupportedScript(siteWideAnonScript) ? DE6_SITE_WIDE : DEFAULT_SITE_WIDE, siteWideAnonScript);
        }

        final String baseRestPath = "/data/config/edit/projects/" + _projectId + "/image/dicom/";

        // The project scripts are sort of complicated.
        final Collection<?> statuses = _restServer.getValues(baseRestPath + "status", "edit");
        logger.trace("project {} script status: {}", _projectId, statuses);
        final String de6ProjectKey = getDE6ProjectKey(_projectId);
        final String defaultProjectKey = getDefaultProjectKey(_projectId);
        if (statuses.contains("true")) {
            final Collection<?> projectScripts = _restServer.getValues(baseRestPath + "script", "script");
            logger.trace("project {} script text: {}", _projectId, projectScripts);
            for (final Object scriptObject : projectScripts) {
                if (null == scriptObject) {
                    continue;
                }
                final String script = scriptObject.toString();
                scripts.put(versionManager.isSupportedScript(script) ? de6ProjectKey : defaultProjectKey, script);
            }
        }
        _anonScripts.putAll(scripts);
        return this;
    }

    private static final Logger logger = LoggerFactory.getLogger(AnonScriptRetriever.class);

    private final RestServer _restServer;
    private final String     _projectId;

    private final Multimap<String, String> _anonScripts = ArrayListMultimap.create();
}
