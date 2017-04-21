/*
 * upload-assistant: org.nrg.xnat.upload.services.ScriptFunctionManager
 * XNAT http://www.xnat.org
 * Copyright (c) 2017, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */

package org.nrg.xnat.upload.services;

import com.google.common.collect.Maps;
import org.nrg.dcm.edit.ScriptFunction;
import org.nrg.xnat.upload.data.Project;
import org.nrg.xnat.upload.data.Session;
import org.nrg.xnat.upload.dcm.IndexedSessionLabelDE4Function;
import org.nrg.xnat.upload.ecat.FormatSessionDateFunction;
import org.nrg.xnat.upload.ecat.IndexedSessionLabelEcatFunction;
import org.nrg.xnat.upload.ui.SelectProjectPage;
import org.nrg.xnat.upload.ui.SelectSessionPage;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.Map;
import java.util.concurrent.Callable;

@Component
public class ScriptFunctionManager {
    public ScriptFunctionManager(final Map<?, ?> params) {
        _params = params;
    }

    public Map<String, ? extends ScriptFunction> getDicomEdit4Functions() throws Exception {
        if (_params.containsKey(SelectProjectPage.PRODUCT_NAME)) {
            // @SuppressWarnings("unchecked")
            final Project project = (Project) _params.get(SelectProjectPage.PRODUCT_NAME);
            return Collections.singletonMap("makeSessionLabel", new IndexedSessionLabelDE4Function(project.getSessionLabels()));
        }

        return Collections.emptyMap();
    }

    public Map<String, ? extends org.nrg.ecat.edit.ScriptFunction> getEcatFunctions() throws Exception {
        final Map<String, org.nrg.ecat.edit.ScriptFunction> functions = Maps.newHashMap();
        if (_params.containsKey(SelectProjectPage.PRODUCT_NAME)) {
            // @SuppressWarnings("unchecked")
            final Project project = (Project) _params.get(SelectProjectPage.PRODUCT_NAME);
            functions.put("makeSessionLabel", new IndexedSessionLabelEcatFunction(project.getSessionLabels()));
        }
        if (_params.containsKey(SelectSessionPage.PRODUCT_NAME)) {
            final Session session = (Session) _params.get(SelectSessionPage.PRODUCT_NAME);
            functions.put("formatSessionDate", new FormatSessionDateFunction(new Callable<Session>() {
                public Session call() throws Exception {
                    return session;
                }
            }));
        }
        return functions;
    }

    private final Map<?, ?> _params;
}
