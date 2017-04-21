/*
 * upload-assistant: org.nrg.xnat.upload.net.xnat.DicomScriptApplicatorRetriever
 * XNAT http://www.xnat.org
 * Copyright (c) 2016, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */
package org.nrg.xnat.upload.net.xnat;

import com.google.common.collect.Lists;
import org.apache.commons.lang3.time.StopWatch;
import org.nrg.dcm.edit.ScriptApplicator;
import org.nrg.dcm.edit.ScriptEvaluationException;
import org.nrg.dcm.edit.ScriptFunction;
import org.nrg.dcm.edit.Variable;
import org.nrg.xnat.upload.data.AnonScriptRetriever;
import org.nrg.xnat.upload.net.xnat.BaseScriptApplicatorRetriever.ScriptApplicatorFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.Future;

public final class DicomEdit4ScriptApplicatorRetriever implements Callable<Iterable<ScriptApplicator>> {
    private static final Logger logger = LoggerFactory.getLogger(DicomEdit4ScriptApplicatorRetriever.class);

    private final String                                    _projectId;
    private final ScriptApplicatorFactory<ScriptApplicator> _factory;
    private final Map<String, ScriptFunction>               _functions;
    private final Future<AnonScriptRetriever>               _anonScriptRetriever;

    public DicomEdit4ScriptApplicatorRetriever(final String projectId, final Map<String, ScriptFunction> functions, final Future<AnonScriptRetriever> anonScriptRetriever) {
        _projectId = projectId;
        _factory = buildFactory(functions);
        _functions = functions;
        _anonScriptRetriever = anonScriptRetriever;
    }

    // site and project anon scripts are not isomorphic
    // site: /data/config/anon/script?contents=true
    // project: enabled/disabled: /data/config/edit/projects/PROJECT/image/dicom/status (key: edit)
    //          script contents:  /data/config/edit/projects/PROJECT/image/dicom/script (key: script)
    private static ScriptApplicatorFactory<ScriptApplicator> buildFactory(final Map<String, ScriptFunction> scriptFunctions) {
        return new ScriptApplicatorFactory<ScriptApplicator>() {
            public ScriptApplicator createScriptApplicator(final InputStream stream) throws IOException, ScriptEvaluationException {
                return new ScriptApplicator(stream, scriptFunctions);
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

        if (anonScripts.hasScriptsFor(AnonScriptRetriever.DEFAULT_SITE_WIDE)) {
            final ScriptApplicator siteScript = new ScriptApplicator(anonScripts.getSiteWideScriptStream(AnonScriptRetriever.DEFAULT_SITE_WIDE), _functions);
            if (!siteScript.getStatements().isEmpty()) {
                applicators.add(siteScript);
            }
        }

        final String projectIdentifier = AnonScriptRetriever.getDefaultProjectKey(_projectId);
        if (anonScripts.hasScriptsFor(projectIdentifier)) {
            final Iterator<InputStream> scripts = anonScripts.getProjectScriptStreams(projectIdentifier);
            while (scripts.hasNext()) {
                try (final InputStream stream = scripts.next()) {
                    final ScriptApplicator script = _factory.createScriptApplicator(stream);
                    if (null != script && !script.getStatements().isEmpty()) {
                        applicators.add(script);
                    }
                }
            }
        }

        // Unify similarly-named variables across scripts.
        // Variables in later scripts override earlier definitions.
        for (int i = 1; i < applicators.size(); i++) {
            final Iterable<Variable> vs = applicators.get(i).getSortedVariables();
            for (int j = 0; j < i; j++) {
                for (final Variable v : vs) {
                    applicators.get(j).unify(v);
                }
            }
        }

        return applicators;
    }
}
