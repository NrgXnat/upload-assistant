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

import com.google.common.collect.*;
import org.nrg.dcm.edit.ScriptFunction;
import org.nrg.dicom.dicomedit.ScriptApplicator;
import org.nrg.framework.concurrency.LoggingThreadPoolExecutor;
import org.nrg.xnat.upload.dcm.IndexedSessionLabelDE4Function;
import org.nrg.xnat.upload.ecat.FormatSessionDateFunction;
import org.nrg.xnat.upload.net.HttpExceptionHandler;
import org.nrg.xnat.upload.net.RestServer;
import org.nrg.xnat.upload.net.xnat.*;
import org.nrg.xnat.upload.ui.SelectSessionPage;
import org.nrg.xnat.upload.util.PrearchiveCode;
import org.nrg.xnat.upload.util.VisitTemplateI;

import java.util.*;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;

public class Project {
    // IMPORTANT: This must stay in sync with the AUTO_ARCHIVE constant defined in org.nrg.xnat.archive.GradualDicomImporter.
    public static final String AUTO_ARCHIVE = "autoArchive";

    private final ExecutorService executor    = LoggingThreadPoolExecutor.newCachedThreadPool(new HttpExceptionHandler(404));
    private final Set<Subject>    newSubjects = Sets.newLinkedHashSet();    // locally added subjects

    private final String                                                     _projectId;
    private final RestServer                                                 _restServer;
    private final Future<Map<String, String>>                                _subjects;
    private final Future<ProjectSessionCollection>                           _sessions;
    private final Future<Iterable<org.nrg.dcm.edit.ScriptApplicator>>        _dicomEdit4ScriptApplicator;
    private final Future<Iterable<org.nrg.dicom.dicomedit.ScriptApplicator>> _dicomEdit6ScriptApplicator;
    private final Future<org.nrg.ecat.edit.ScriptApplicator>                 _ecatScriptApplicator;
    private final Future<Set<String>>                                        _petTracers;
    private final Future<Boolean>                                            _requireDate;
    private final Future<PrearchiveCode>                                     _prearchiveCode;
    private final Future<VisitTemplateI>                                     _visitTemplate;
    private final Future<String>                                             _namingConvention;
    private final Future<Boolean>                                            _allowCreateSubject;

    public Project(final String projectId, final RestServer restServer, final Map<?, ?> wizardParams) {
        _projectId = projectId;
        _restServer = restServer;
        _sessions = executor.submit(new ProjectSessionLister(restServer, projectId));
        _subjects = executor.submit(new ProjectSubjectLister(restServer, projectId));

        Future<Map<String, String>> sessionsMap = executor.submit(new ProjectSessionConverter(_sessions));
        Future<AnonScriptRetriever> anonScripts = executor.submit(new AnonScriptRetriever(restServer, projectId));
        _dicomEdit4ScriptApplicator = executor.submit(new DicomEdit4ScriptApplicatorRetriever(projectId, getDicomFunctions(sessionsMap), anonScripts));
        _dicomEdit6ScriptApplicator = executor.submit(new DicomEdit6ScriptApplicatorRetriever(projectId, anonScripts));
        _ecatScriptApplicator = executor.submit(new ECATScriptApplicatorRetriever(restServer, projectId, getEcatFunctions(sessionsMap, wizardParams)));
        _petTracers = executor.submit(new PETTracerRetriever(restServer, projectId));
        _requireDate = executor.submit(new RequireDateSettingRetriever(restServer, projectId));
        _prearchiveCode = executor.submit(new ProjectPreArcCodeRetriever(restServer, projectId));
        _namingConvention = executor.submit(new NamingConventionRetriever(restServer, projectId));
        _allowCreateSubject = executor.submit(new AllowCreateSubjectSettingRetriever(restServer, projectId));
        _visitTemplate = executor.submit(new CrProtocolVisitRetriever(restServer, this));
    }

    class ProjectSessionConverter implements Callable<Map<String, String>> {
        private final Future<ProjectSessionCollection> sessions;

        public ProjectSessionConverter(Future<ProjectSessionCollection> sessions) {
            this.sessions = sessions;
        }

        @Override
        public Map<String, String> call() throws Exception {
            return sessions.get().toMap();
        }

    }

    /**
     * Adds a (newly created) subject to the project.
     *
     * @param subject The subject to add to the project.
     */
    public void addSubject(final Subject subject) {
        newSubjects.add(subject);
    }

    private static Map<String, ScriptFunction> getDicomFunctions(final Future<Map<String, String>> sessions) {
        return Collections.singletonMap("makeSessionLabel", (ScriptFunction) new IndexedSessionLabelDE4Function(sessions));
    }

    private static Map<String, ? extends org.nrg.ecat.edit.ScriptFunction> getEcatFunctions(final Future<Map<String, String>> sessions, final Map<?, ?> wizardParams) {
        final Map<String, org.nrg.ecat.edit.ScriptFunction> m = Maps.newHashMap();
        m.put("makeSessionLabel", new org.nrg.xnat.upload.ecat.IndexedSessionLabelFunction(sessions));
        m.put("formatSessionDate", new FormatSessionDateFunction(
                new Callable<Session>() {
                    public Session call() throws Exception {
                        return (Session) wizardParams.get(SelectSessionPage.PRODUCT_NAME);
                    }
                }));
        return m;
    }

    public RestServer getRestServer() {
        return _restServer;
    }

    public Collection<Subject> getSubjects() throws ExecutionException, InterruptedException {
        final Collection<Subject> s = Sets.newLinkedHashSet();
        for (final Map.Entry<String, String> me : _subjects.get().entrySet()) {
            s.add(new Subject(me.getKey(), me.getValue()));
        }
        s.addAll(newSubjects);
        return s;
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
        return _sessions.get();
    }

    public Iterable<org.nrg.dcm.edit.ScriptApplicator> getDicomEdit4ScriptApplicators() throws InterruptedException, ExecutionException {
        return _dicomEdit4ScriptApplicator.get();
    }

    public Iterable<ScriptApplicator> getDicomEdit6ScriptApplicators() throws InterruptedException, ExecutionException {
        return _dicomEdit6ScriptApplicator.get();
    }

    public org.nrg.ecat.edit.ScriptApplicator getEcatScriptApplicator() throws InterruptedException, ExecutionException {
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

    public void dispose() {
        _sessions.cancel(true);
        _subjects.cancel(true);
        _dicomEdit4ScriptApplicator.cancel(true);
        _ecatScriptApplicator.cancel(true);
    }

    /**
     * Submits a job to this project's executor service.
     *
     * @param <T>      Return type for the callable method.
     * @param callable The callable to passed to the executor.
     */
    public <T> void submit(final Callable<T> callable) {
        executor.submit(callable);
    }

    /*
     * (non-Javadoc)
     * @see java.lang.Object#toString()
     */
    public String toString() {
        return _projectId;
    }

    public Boolean allowCreateSubject() {
        try {
            return _allowCreateSubject.get();
        } catch (Exception e) {
            return true;
        }
    }
}
