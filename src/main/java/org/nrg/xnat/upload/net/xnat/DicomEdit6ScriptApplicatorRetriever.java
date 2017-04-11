/*
 * upload-assistant: org.nrg.xnat.upload.net.xnat.DicomEdit6ScriptApplicatorRetriever
 * XNAT http://www.xnat.org
 * Copyright (c) 2017, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */
package org.nrg.xnat.upload.net.xnat;

import com.google.common.collect.Lists;
import org.apache.commons.lang3.time.StopWatch;
import org.nrg.dicom.dicomedit.ScriptApplicator;
import org.nrg.dicom.dicomedit.ScriptEvaluationException;
import org.nrg.xnat.upload.data.AnonScriptRetriever;
import org.nrg.xnat.upload.net.xnat.BaseScriptApplicatorRetriever.ScriptApplicatorFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Future;

public final class DicomEdit6ScriptApplicatorRetriever implements Callable<Iterable<ScriptApplicator>> {
    public DicomEdit6ScriptApplicatorRetriever(final String projectId, final Future<AnonScriptRetriever> anonScriptRetriever) {
        _projectId = projectId;
        _factory = buildFactory();
        _anonScriptRetriever = anonScriptRetriever;
    }

    // site and project anon scripts are not isomorphic
    // site: /data/config/anon/script?contents=true
    // project: enabled/disabled: /data/config/edit/projects/PROJECT/image/dicom/status (key: edit)
    //          script contents:  /data/config/edit/projects/PROJECT/image/dicom/script (key: script)
    private static ScriptApplicatorFactory<ScriptApplicator> buildFactory() {
        return new ScriptApplicatorFactory<ScriptApplicator>() {
            public ScriptApplicator createScriptApplicator(final InputStream stream) throws IOException, ScriptEvaluationException {
                return new ScriptApplicator(stream);
            }
        };
    }

    /*
     * (non-Javadoc)
     * @see java.util.concurrent.Callable#call()
     */
    public final Iterable<ScriptApplicator> call() throws Exception {
        final List<ScriptApplicator> applicators = Lists.newArrayList();
        final StopWatch stopWatch = new StopWatch();
        while (!_anonScriptRetriever.isDone()) {
            if (!stopWatch.isStarted()) {
                stopWatch.start();
            }
        }
        if (stopWatch.isStarted()) {
            stopWatch.stop();
            logger.info("Waited {}ms for anon script retrieval to complete.", stopWatch.getTime());
        }

        final AnonScriptRetriever anonScripts = _anonScriptRetriever.get();

        _hasSiteWideAnonScript = anonScripts.hasScriptsFor(AnonScriptRetriever.DE6_SITE_WIDE);
        if (_hasSiteWideAnonScript) {
            applicators.add(new ScriptApplicator(anonScripts.getSiteWideScriptStream(AnonScriptRetriever.DEFAULT_SITE_WIDE)));
        }

        final String projectIdentifier = AnonScriptRetriever.getDE6ProjectKey(_projectId);
        _hasProjectSpecificAnonScript = anonScripts.hasScriptsFor(projectIdentifier);
        if (_hasProjectSpecificAnonScript) {
            final Iterator<InputStream> scripts = anonScripts.getProjectScriptStreams(projectIdentifier);
            while (scripts.hasNext()) {
                try (final InputStream stream = scripts.next()) {
                    applicators.add(_factory.createScriptApplicator(stream));
                }
            }
        }

        return applicators;
    }

    public boolean hasSiteWideAnonScript() {
        return _hasSiteWideAnonScript;
    }

    public boolean hasProjectSpecificAnonScript() {
        return _hasProjectSpecificAnonScript;
    }

    private static final Logger logger = LoggerFactory.getLogger(DicomEdit6ScriptApplicatorRetriever.class);

    private final String                                    _projectId;
    private final ScriptApplicatorFactory<ScriptApplicator> _factory;
    private final Future<AnonScriptRetriever>               _anonScriptRetriever;
    private       boolean                                   _hasSiteWideAnonScript;
    private       boolean                                   _hasProjectSpecificAnonScript;
}
