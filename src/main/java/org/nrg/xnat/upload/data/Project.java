/*
 * org.nrg.upload.data.Project
 * XNAT http://www.xnat.org
 * Copyright (c) 2014, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 *
 * Last modified 2/11/14 4:28 PM
 */
package org.nrg.xnat.upload.data;

import com.google.common.base.Joiner;
import com.google.common.collect.Maps;
import org.json.JSONException;
import org.nrg.dicom.mizer.scripts.ScriptFunction;
import org.nrg.dicom.mizer.service.MizerContext;
import org.nrg.dicom.mizer.service.impl.MizerContextWithScript;
import org.nrg.ecat.edit.ScriptApplicator;
import org.nrg.framework.constants.PrearchiveCode;
import org.nrg.xnat.upload.ecat.FormatSessionDateFunction;
import org.nrg.xnat.upload.ecat.IndexedSessionLabelFunction;
import org.nrg.xnat.upload.net.HttpException;
import org.nrg.xnat.upload.net.xnat.*;
import org.nrg.xnat.upload.util.VisitTemplateI;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.*;

import static org.nrg.xnat.upload.application.UploadAssistant.*;
import static org.nrg.xnat.upload.data.SessionVariableNames.SESSIONS;

public class Project {
    private final ExecutorService _executor;

    public Project(final String name) {
        _name = name;
        _forkJoinPool = getForkJoinPool();
        _executor = getExecutorService();

        _sessionListTask = new ProjectSessionLister(name);
        _subjects = _executor.submit(new ProjectSubjectLister(name));
        CompletableFuture<Map<String, String>> completableFuture = CompletableFuture.supplyAsync(() -> {
            try {
                return getAliases(name);
            } catch (IOException e) {
                e.printStackTrace();
                return null;
            }
        }, _executor);
        completableFuture.thenApplyAsync()
        _anonScript = _executor.submit(new AnonScriptRetriever(this));

        final Future<Map<String, String>> sessionsMap = _executor.submit(new ProjectSessionConverter(_sessionListTask));

        _ecatScriptApplicator = _executor.submit(new ECATScriptApplicatorRetriever(name, getEcatFunctions(sessionsMap)));
        _petTracers = _executor.submit(new PETTracerRetriever(name));
        _requireDate = _executor.submit(new RequireDateSettingRetriever(name));
        _prearchiveCode = _executor.submit(new ProjectPreArcCodeRetriever(name));
        _namingConvention = _executor.submit(new NamingConventionRetriever(name));
        _allowCreateSubject = _executor.submit(new AllowCreateSubjectSettingRetriever(name));
        _visitTemplate = _executor.submit(new CrProtocolVisitRetriever(this));
        _sessionMergingSetting = _executor.submit(new SessionMergingSetting());
    }

    class ProjectSessionConverter implements Callable<Map<String, String>> {
        private final Future<ProjectSessionCollection> _sessions;

        public ProjectSessionConverter(Future<ProjectSessionCollection> sessions) {
            _sessions = sessions;
        }

        @Override
        public Map<String, String> call() throws Exception {
            return _sessions.get().toMap();
        }
    }

    public Map<String, String> getAliases(final String name) throws IOException, JSONException {
        final String uri = String.format(URL_TEMPLATE, name);
        try {
            return getRestServer().getAliases(uri);
        } catch (HttpException e) {
            if (e.getResponseCode() == 404) {
                _log.warn("Got a 404 calling {}. This may mean there are no subjects, but it may also mean something went wrong on the server.", uri);
            } else {
                throw e;
            }
        }
        return Collections.emptyMap();
    }

    private static final String URL_TEMPLATE = "/data/projects/%s/subjects?format=json";

    /**
     * Adds a (newly created) subject to the project.
     *
     * @param subject The subject to add to the project.
     */
    public void addSubject(final Subject subject) {
        _newSubjects.put(subject.getLabel(), subject);
    }

    public Collection<Subject> getSubjects() throws ExecutionException, InterruptedException {
        if (_subjects == null) {
            _subjects = _subjects.join();
            _log.info("Got {} subjects for project {}", _subjects.size(), _name);
        }
        if (_log.isInfoEnabled()) {
            if (_newSubjects.size() > 0) {
                _log.info("Adding new subjects {}", Joiner.on(", ").join(_newSubjects.keySet()));
            }
        }
        _subjects.putAll(_newSubjects);
        return _subjects.values();
    }

    public boolean hasSubject(final String name) throws ExecutionException, InterruptedException {
        for (final Subject subject : getSubjects()) {
            if (name.equals(subject.getLabel())) {
                return true;
            }
        }
        return false;
    }

    public ProjectSessionCollection getSessionLabels() throws InterruptedException, ExecutionException {
        return _sessionListTask.get();
    }

    public MizerContext getProjectAnonScript() {
        try {
            final MizerContextWithScript context = _anonScript.get();
            // Null context indicates the script is empty or disabled.
            if (context == null) {
                return null;
            }
            context.setElement(SESSIONS, getSessionLabels().toMap());
            return context;
        } catch (InterruptedException | ExecutionException e) {
            _log.error("An error occurred trying to retrieve the anonymization script for the project " + _name, e);
        }
        return null;
    }

    public ScriptApplicator getEcatScriptApplicator() throws InterruptedException, ExecutionException {
        return _ecatScriptApplicator.get();
    }

    public Set<String> getPETTracers() throws InterruptedException, ExecutionException {
        return _petTracers.get();
    }

    public Boolean getRequireDateSetting() throws InterruptedException, ExecutionException {
        return _requireDate.get();
    }

    public VisitTemplateI getVisitTemplate() throws InterruptedException, ExecutionException {
        return _visitTemplate.get();
    }

    public String getSessionNamingConvention() throws InterruptedException, ExecutionException {
        return _namingConvention.get();
    }

    public PrearchiveCode getPrearchiveCode() throws InterruptedException, ExecutionException {
        return _prearchiveCode.get();
    }

    public Boolean allowCreateSubject() {
        try {
            return _allowCreateSubject.get();
        } catch (Exception e) {
            return true;
        }
    }

    public List<String> getSessionMergingSettings() throws ExecutionException, InterruptedException {
        return _sessionMergingSetting.get();
    }

    public void dispose() {
        _sessionListTask.cancel(true);
        _subjects.cancel(true);
        _ecatScriptApplicator.cancel(true);
    }

    /**
     * Submits a job to this project's executor service.
     *
     * @param <T>      Return type for the callable method.
     * @param callable The callable to passed to the executor.
     */
    public <T> void submit(final Callable<T> callable) {
        _executor.submit(callable);
    }

    /*
     * (non-Javadoc)
     * @see java.lang.Object#toString()
     */
    public String toString() {
        return _name;
    }

    private static Map<String, ? extends ScriptFunction> getEcatFunctions(final Future<Map<String, String>> sessions) {
        final Map<String, ScriptFunction> ecatFunctionMap = Maps.newHashMap();
        ecatFunctionMap.put("makeSessionLabel", new IndexedSessionLabelFunction(sessions));
        ecatFunctionMap.put("formatSessionDate", new FormatSessionDateFunction(new Callable<Session>() {
            public Session call() throws Exception {
                return getSettings().getCurrentSession();
            }
        }));
        return ecatFunctionMap;
    }

    private static final Logger _log = LoggerFactory.getLogger(Project.class);

    private final ForkJoinPool _forkJoinPool;

    private final Map<String, Subject> _newSubjects = Maps.newHashMap();

    private final String                                 _name;
    private final Future<Map<String, String>>            _subjects;
    private final ForkJoinTask<ProjectSessionCollection> _sessionListTask;
    private final Future<MizerContextWithScript>         _anonScript;
    private final Future<ScriptApplicator>               _ecatScriptApplicator;
    private final Future<Set<String>>                    _petTracers;
    private final Future<Boolean>                        _requireDate;
    private final Future<PrearchiveCode>                 _prearchiveCode;
    private final Future<VisitTemplateI>                 _visitTemplate;
    private final Future<String>                         _namingConvention;
    private final Future<Boolean>                        _allowCreateSubject;
    private final Future<List<String>>                   _sessionMergingSetting;
}
