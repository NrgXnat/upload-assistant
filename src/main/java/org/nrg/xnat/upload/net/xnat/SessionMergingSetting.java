package org.nrg.net.xnat;

import java.util.concurrent.Callable;

import org.nrg.net.RestServer;
import org.nrg.net.StringResponseProcessor;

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
