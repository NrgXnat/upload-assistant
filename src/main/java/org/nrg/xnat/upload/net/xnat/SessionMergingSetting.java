package org.nrg.xnat.upload.net.xnat;

import org.nrg.xnat.upload.net.RestServer;
import org.nrg.xnat.upload.net.StringResponseProcessor;

import java.util.concurrent.Callable;

public final class SessionMergingSetting implements Callable<String> {
    private final RestServer xnat;
    private final String sitePath = "/REST/services/settings/security.fail_merge_on";

    public SessionMergingSetting(final RestServer xnat) {
        this.xnat = xnat;
    }

    public String call() {
        final StringResponseProcessor processor = new StringResponseProcessor();
        try {
            xnat.doGet(sitePath, processor);
            
            return processor.toString();
        } catch (Throwable t) {
            return "";
        }
    }

}
