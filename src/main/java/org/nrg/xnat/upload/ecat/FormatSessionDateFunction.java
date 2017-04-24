/*
 * upload-assistant: org.nrg.xnat.upload.ecat.FormatSessionDateFunction
 * XNAT http://www.xnat.org
 * Copyright (c) 2016, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */
package org.nrg.xnat.upload.ecat;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;

import org.nrg.dcm.edit.annotations.DicomEdit4Function;
import org.nrg.ecat.edit.ScriptEvaluationException;
import org.nrg.ecat.edit.ScriptFunction;
import org.nrg.ecat.edit.Value;
import org.nrg.xnat.upload.data.Session;

@DicomEdit4Function(name = "formatSessionDate")
public final class FormatSessionDateFunction implements ScriptFunction {
    public FormatSessionDateFunction(final Callable<Session> sessionSource) {
        this._sessionSource = sessionSource;
    }

    /* (non-Javadoc)
     * @see org.nrg.ecat.edit.ScriptFunction#apply(java.util.List)
     */
    @SuppressWarnings("unchecked")
    public Value apply(final List args)
    throws ScriptEvaluationException {
        try {
            return new DelayedSessionDateValue((Value)args.get(0));
        } catch (Exception e) {
            throw new ScriptEvaluationException("unable to extract argument for formatSessionData function", e);
        }
    }

    private final class DelayedSessionDateValue implements Value {
        private final Value fv;

        DelayedSessionDateValue(final Value format) {
            this.fv = format;
        }

        @SuppressWarnings("unchecked")
        public Set getVariables() {
            return fv.getVariables();
        }

        @SuppressWarnings("unchecked")
        public String on(Map m) throws ScriptEvaluationException {
            final String format = (String)fv.on(m);
            final Session session;
            try {
                session = _sessionSource.call();
            } catch (Exception e) {
                throw new ScriptEvaluationException("unable to retrieve session", e);
            }
            if (null == session) {
                return null;
            }
            final Date d = session.getDateTime();
            return null == d ? null : new SimpleDateFormat(format).format(d);
        }
    }

    private final Callable<Session> _sessionSource;
}
