/*
 * upload-assistant: org.nrg.xnat.upload.io.UploadStatisticsReporter
 * XNAT http://www.xnat.org
 * Copyright (c) 2016, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */
package org.nrg.xnat.upload.io;

import org.netbeans.spi.wizard.ResultProgressHandle;
import org.nrg.xnat.upload.util.Utils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class UploadStatisticsReporter {
    private static final long SCALE = 1024;
    private static final Logger logger = LoggerFactory.getLogger(UploadStatisticsReporter.class);
    private final ResultProgressHandle progress;
    private long bytesToSend = 0, bytesSent = 0;

    public UploadStatisticsReporter(final ResultProgressHandle progress) {
        this.progress = progress;
    }

    private void update() {
        if (bytesSent > 0) {
            final long kToSend;
            if (bytesSent > bytesToSend) {
                logger.error("more bytes sent ({}) than available ({})?", bytesSent, bytesToSend);
                progress.setBusy(this.toString());
            } else if ((kToSend = bytesToSend/SCALE) > Integer.MAX_VALUE) {
                logger.debug("progress overflow: {} / {}", bytesSent/SCALE, kToSend);
                progress.setBusy(this.toString());
            } else {
                assert bytesSent > 0;
                assert bytesSent/SCALE <= kToSend;
                try {
                    progress.setProgress(this.toString(), (int)(bytesSent/SCALE), (int)kToSend);
                } catch (Throwable t) {
                    logger.error("failed to set progress indicator", t);
                }
            }
        } else {
            progress.setBusy(this.toString());
        }
    }

    public long addToSend(final long size) {
        bytesToSend += size;
        update();
        return bytesToSend;
    }

    public long addSent(final long size) {
        bytesSent += size;
        update();
        return bytesSent;
    }

    /*
     * (non-Javadoc)
     * @see java.lang.Object#toString()
     */
    @Override
    public String toString() {
        if (bytesSent > 0) {
            final StringBuilder sb = new StringBuilder();
            Utils.showNearestUnits(sb, bytesSent, "B");
            sb.append("/");
            Utils.showNearestUnits(sb, bytesToSend, "B");
            sb.append(" ");
            return sb.toString();
        } else {
            final StringBuilder sb = new StringBuilder("Preparing...");
            Utils.showNearestUnits(sb, bytesToSend, "B");
            return sb.toString();
        }
    }
}
