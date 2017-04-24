package org.nrg.xnat.upload.net.xnat;

import org.nrg.xnat.upload.net.StringResponseProcessor;

import java.util.concurrent.Callable;

import static org.nrg.xnat.upload.application.UploadAssistant.getRestServer;

public final class SessionMergingSetting implements Callable<String> {
    private static final String SITE_PATH = "/data/services/settings/security.fail_merge_on";

    public String call() {
        final StringResponseProcessor processor = new StringResponseProcessor();
        try {
            getRestServer().doGet(SITE_PATH, processor);
            return processor.toString();
        } catch (Throwable t) {
            return "";
        }
    }

}
