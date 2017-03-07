/*
 * upload-assistant: org.nrg.xnat.upload.ui.UIUtils
 * XNAT http://www.xnat.org
 * Copyright (c) 2016, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */
package org.nrg.xnat.upload.ui;

import org.apache.commons.lang3.StringUtils;
import org.nrg.xnat.upload.util.Messages;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.*;
import java.awt.*;
import java.net.MalformedURLException;
import java.net.URL;
import java.text.DateFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;

public class UIUtils {
    private UIUtils() {
    }

    public static final String DEFAULT_DATE_FORMAT = "d MMM yyyy";

    public static Frame findParentFrame(final Component component) {
        for (Component c = component; null != c; c = c.getParent()) {
            if (c instanceof Frame) {
                return (Frame) c;
            }
        }
        return null;
    }

    /**
     * Returns a URL trimmed of trailing slashes.
     *
     * @param url The URL to create.
     *
     * @return A URL with no trailing slash.
     */
    public static URL getCleanUrl(final String url) {
        try {
            return getUrlExtrapolateProtocol(url.endsWith("/") ? StringUtils.removeEnd(url, "/") : url);
        } catch (MalformedURLException e) {
            throw new RuntimeException(e);    // can't imagine how this would happen
        }
    }

    /**
     * Returns a URL trimmed of trailing slashes.
     *
     * @param url The URL to create.
     *
     * @return A URL with no trailing slash.
     */
    public static URL getCleanUrl(final URL url) {
        if (url.toString().endsWith("/")) {
            return getCleanUrl(url.toString());
        }
        return url;
    }

    public static URL getUrlExtrapolateProtocol(final String url) throws MalformedURLException {
        try {
            return new URL(url);
        } catch (MalformedURLException e) {
            if (!url.matches("^http[s]?://")) {
                return new URL("https://" + url);
            }
            throw e;
        }
    }

    /**
     * Handles application errors in a consistent way.
     *
     * @param component The component from which the error was dispatched.
     * @param throwable A <b>Throwable</b> error object.
     */
    public static void handleApplicationError(Component component, Throwable throwable) {
        String message = throwable.getMessage();
        String formattedMessage = StringUtils.isBlank(message) ? "" : message + "\n";
        handleApplicationError(component, "Found exception of type: " + throwable.getClass().getName() + "\n" + formattedMessage + formatStackTrace(throwable.getStackTrace()));
    }

    /**
     * Handles application errors in a consistent way.
     *
     * @param component The component from which the error was dispatched.
     * @param message   A message indicating the error.
     */
    public static void handleApplicationError(Component component, String message) {
        handleApplicationError(component, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    /**
     * Handles application errors in a consistent way.
     *
     * @param component   The component from which the error was dispatched.
     * @param message     A message indicating the error.
     * @param title       The title for the error message.
     * @param messageType The type of error display.
     */
    public static void handleApplicationError(Component component, String message, String title, int messageType) {
        Logger log;
        if (component != null) {
            if (StringUtils.isBlank(title)) {
                title = "Error";
            }
            JOptionPane.showMessageDialog(component, message, title, messageType);
            log = LoggerFactory.getLogger(component.getClass());
        } else {
            log = _log;
        }
        log.error(message);
    }

    /**
     * Displays a modal input box with the indicated message, title, and message type, which should be taken from the
     * <b>{@link JOptionPane}</b> class. The default value is set to the indicated value. Returns the input user value.
     *
     * @param component    The component from which the input request was dispatched.
     * @param defaultValue The default value to be populated.
     *
     * @return The value entered by the user.
     */
    public static String handleUrlClick(Component component, String defaultValue) {
        return (String) JOptionPane.showInputDialog(component,
                                                    Messages.getMessage(Messages.ERROR_MSG_NOURLSUPPORT),
                                                    Messages.getMessage(Messages.ERROR_TITLE_NOURLSUPPORT),
                                                    JOptionPane.ERROR_MESSAGE, null, null, defaultValue);
    }

    public static String formatStackTrace(StackTraceElement[] elements) {
        if (elements == null || elements.length == 0) {
            return "";
        }
        StringBuilder buffer = new StringBuilder();
        for (StackTraceElement element : elements) {
            buffer.append(element.toString()).append("\n");
        }
        return buffer.toString();
    }

    public static boolean getConfirmSessionDatePage() {
        return Boolean.parseBoolean(System.getProperty("verification.date.display", "true"));
    }

    public static Date parseDate(final String scanDate) {
        if (StringUtils.isBlank(scanDate)) {
            return null;
        }
        try {
            return PARSER_CAL.parse(scanDate);
        } catch (ParseException e) {
            try {
                return PARSER_SQL.parse(scanDate);
            } catch (ParseException e1) {
                return null;
            }
        }
    }
    private static final DateFormat PARSER_SQL = new SimpleDateFormat("yyyy-MM-dd");
    private static final DateFormat PARSER_CAL = new SimpleDateFormat("MM/dd/yyyy HH:mm");

    private static final Logger     _log       = LoggerFactory.getLogger(UIUtils.class);
}
